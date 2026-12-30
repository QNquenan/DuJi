package com.quenan.duji.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.quenan.duji.DujiApplication
import com.quenan.duji.data.AppContainer
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val REMIND = "com.quenan.duji.CHECK_IN_REMINDER"
private const val DAY = "day"
private const val MINUTES = "minutes"

internal class CheckInReminders(private val context: Context, private val container: AppContainer) {
    private val alarms = context.getSystemService(AlarmManager::class.java)!!
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    fun refresh(intent: Intent? = null, onFinished: () -> Unit = {}) {
        scope.launch {
            try {
                mutex.withLock { reconcile(intent) }
            } finally {
                onFinished()
            }
        }
    }

    private suspend fun reconcile(intent: Intent?) {
        val app = container.settings.settings.first()
        val settings = app.notifications
        val manager = NotificationManagerCompat.from(context)
        if (!app.onboardingCompleted || !settings.enabled) manager.cancel(TEST_ID)
        val alarm = Intent(context, CheckInReminderReceiver::class.java).setAction(REMIND)
        if (!app.onboardingCompleted || !settings.remindCheckIn) {
            val flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            for (slot in 0..1) {
                PendingIntent.getBroadcast(context, slot, alarm, flags)?.let { alarms.cancel(it) }
            }
            manager.cancel(CHECK_IN_ID)
            return
        }

        val now = ZonedDateTime.now()
        val today = now.toLocalDate()
        val minutes = settings.checkInMinutes
        val time = LocalTime.of(minutes / 60, minutes % 60)
        val due = today.atTime(time).atZone(now.zone)
        val next = if (due.isAfter(now)) due else today.plusDays(1).atTime(time).atZone(now.zone)
        val day = next.toLocalDate().toEpochDay()
        alarm.putExtra(DAY, day).putExtra(MINUTES, minutes)
        // 普通闹钟可能延迟送达。重新打开应用安排明天的提醒时，保留今天仍待送达的闹钟。
        val slot = Math.floorMod(day, 2)
        val operation = PendingIntent.getBroadcast(
            context, slot, alarm, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        schedule(next.toInstant().toEpochMilli(), operation)

        if (intent?.action != REMIND || intent.getLongExtra(DAY, -1) != today.toEpochDay() ||
            intent.getIntExtra(MINUTES, -1) != minutes || due.isAfter(now)
        ) return
        if (!context.notificationsAllowed() || !manager.channelEnabled(CHECK_IN_CHANNEL)) return
        val count = container.checkIns.pendingCount(today)
        val timeout = Duration.between(ZonedDateTime.now(), today.plusDays(1).atStartOfDay(now.zone)).toMillis()
        if (count > 0 && timeout > 0) context.sendCheckInNotification(count, timeout)
    }

    private fun schedule(trigger: Long, operation: PendingIntent) {
        try {
            if (alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
                return
            }
        } catch (_: SecurityException) {
            // 权限可能在检查和提交闹钟之间被撤回。
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
    }
}

class CheckInReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminders = (context.applicationContext as DujiApplication).container.reminders
        val pending = goAsync()
        reminders.refresh(intent, pending::finish)
    }
}
