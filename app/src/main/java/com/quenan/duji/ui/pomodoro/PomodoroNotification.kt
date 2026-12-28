package com.quenan.duji.ui

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.quenan.duji.MainActivity
import com.quenan.duji.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.HomeButton
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.VariableSymbolPainter

private const val CHANNEL_ID = "pomodoro_timer"
private const val RUNNING_ID = 1
private const val PAUSED_ID = 2
private const val MODE = "pomodoro.mode"
private const val COMPLETED = "pomodoro.completed"
private const val DEADLINE = "pomodoro.deadline"
private const val PAUSED = "pomodoro.paused"
private const val REVISION = "pomodoro.revision"
private val notificationDispatcher = Dispatchers.IO.limitedParallelism(1)

internal class PomodoroNotification(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)
    private val icon by lazy { notificationIcon(context, MiuixIcons.Symbol.Timer) }
    private val pause by lazy { notificationIcon(context, MiuixIcons.Symbol.Pause) }
    private val resume by lazy { notificationIcon(context, MiuixIcons.Symbol.Play) }
    private val stop by lazy { notificationIcon(context, MiuixIcons.Symbol.HomeButton) }

    fun hasPermission() =
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun channelEnabled() = manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    fun openSettings(activity: Context) {
        val actions = buildList {
            if (Build.VERSION.SDK_INT >= 36 && channelEnabled()) add(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
            add(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        }
        for (action in actions) {
            try {
                activity.startActivity(Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                return
            } catch (_: ActivityNotFoundException) {
                continue
            }
        }
    }

    private fun current() = manager.activeNotifications.firstOrNull {
        (it.id == RUNNING_ID || it.id == PAUSED_ID) && it.notification.channelId == CHANNEL_ID
    }?.notification

    suspend fun restore(): PomodoroTimer? = withContext(notificationDispatcher) {
        if (!hasPermission()) return@withContext null
        val extras = current()?.extras ?: return@withContext null
        val mode = PomodoroMode.entries.firstOrNull { it.name == extras.getString(MODE) } ?: return@withContext null
        val deadline = extras.getLong(DEADLINE)
        val paused = extras.getLong(PAUSED)
        if (paused <= 0L && deadline <= SystemClock.elapsedRealtime()) return@withContext null
        PomodoroTimer(mode, extras.getInt(COMPLETED), deadline, paused)
    }

    suspend fun cancel() = withContext(notificationDispatcher) {
        manager.cancel(RUNNING_ID)
        manager.cancel(PAUSED_ID)
    }

    suspend fun show(
        timer: PomodoroTimer,
        rounds: Int,
        revision: String,
        updateOnly: Boolean,
    ) = withContext(notificationDispatcher) {
        if (!hasPermission() || !channelEnabled()) return@withContext false
        if (timer.running && timer.deadline <= SystemClock.elapsedRealtime()) {
            cancel()
            return@withContext false
        }
        val promoted = timer.running && manager.canPostPromotedNotifications()
        val roundLabel = if (timer.paused) R.string.pomodoro_paused else R.string.pomodoro_round
        val text = context.getString(
            R.string.pomodoro_notification,
            context.getString(timer.mode.title),
            context.getString(roundLabel, timer.round, rounds),
        )
        if (updateOnly) {
            // 用户划掉的通知在本次倒计时内不再发布。
            val existing = current() ?: return@withContext true
            if (existing.extras.getString(REVISION) == revision &&
                text.contentEquals(existing.extras.getCharSequence(NotificationCompat.EXTRA_TEXT)) &&
                NotificationCompat.isRequestPromotedOngoing(existing) == promoted
            ) return@withContext true
        }
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.pomodoro), NotificationManager.IMPORTANCE_LOW,
        ).apply { setShowBadge(false) }
        manager.createNotificationChannel(channel)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentIntent(openTimerIntent())
            .setContentTitle(title(timer))
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setRequestPromotedOngoing(promoted)
            .setShowWhen(timer.running)
            .addAction(action(if (timer.running) PomodoroCommand.PAUSE else PomodoroCommand.RESUME, revision))
            .addAction(action(PomodoroCommand.STOP, revision))
            .addExtras(Bundle().apply {
                putString(MODE, timer.mode.name)
                putInt(COMPLETED, timer.completed)
                putLong(DEADLINE, timer.deadline)
                putLong(PAUSED, timer.pausedMillis)
                putString(REVISION, revision)
            })
        if (timer.running) {
            // 系统通知的 when 需要 Unix 时间戳，表盘的截止时间使用开机时钟。
            val remaining = timer.deadline - SystemClock.elapsedRealtime()
            if (remaining <= 0L) {
                cancel()
                return@withContext false
            }
            builder.setWhen(System.currentTimeMillis() + remaining)
                .setTimeoutAfter(remaining)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        }
        try {
            // 部分系统会按通知 ID 执行旧倒计时的超时撤销，暂停状态须单独使用一个 ID。
            manager.cancel(if (timer.running) PAUSED_ID else RUNNING_ID)
            manager.notify(if (timer.running) RUNNING_ID else PAUSED_ID, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun title(timer: PomodoroTimer): String {
        val name = context.getString(R.string.pomodoro)
        if (!timer.paused) return name
        val seconds = (timer.pausedMillis + 999) / 1_000
        return context.getString(R.string.pomodoro_paused_title, name, seconds / 60, seconds % 60)
    }

    private fun action(command: PomodoroCommand, revision: String): NotificationCompat.Action {
        val intent = Intent(context, PomodoroActionReceiver::class.java).apply {
            action = command.action
            identifier = revision
        }
        val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val symbol = when (command) {
            PomodoroCommand.PAUSE -> pause
            PomodoroCommand.RESUME -> resume
            PomodoroCommand.STOP -> stop
        }
        return NotificationCompat.Action.Builder(symbol, context.getString(command.label), pending)
            .setShowsUserInterface(false)
            .build()
    }

    private fun openTimerIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.OPEN_POMODORO
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}

private fun notificationIcon(context: Context, symbol: VariableSymbol): IconCompat {
    val density = Density(context)
    val pixels = (24 * density.density).toInt()
    val bitmap = ImageBitmap(pixels, pixels)
    val size = Size(pixels.toFloat(), pixels.toFloat())
    val painter = VariableSymbolPainter(symbol, size.width)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), size) {
        with(painter) { draw(size, colorFilter = ColorFilter.tint(Color.White)) }
    }
    return IconCompat.createWithBitmap(bitmap.asAndroidBitmap())
}
