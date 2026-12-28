package com.quenan.duji.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import com.quenan.duji.R
import com.quenan.duji.data.AppContainer
import com.quenan.duji.data.settings.HomePage
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class DujiWidgets(private val context: Context, private val container: AppContainer) {
    private val manager = AppWidgetManager.getInstance(context)
    private val preferences = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    fun styleFor(widgetId: Int): WidgetPreview? {
        val component = manager.getAppWidgetInfo(widgetId)?.provider ?: return null
        return WidgetPreview.entries.firstOrNull { it.component(context) == component }
    }

    fun selection(widgetId: Int): List<Long> = preferences.getString("items_$widgetId", null)
        ?.split(',')?.mapNotNull(String::toLongOrNull).orEmpty()

    suspend fun configure(widgetId: Int, style: WidgetPreview, ids: List<Long>): Boolean =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (styleFor(widgetId) != style || style == WidgetPreview.Pomodoro ||
                    ids.size !in 1..style.limit || ids.any { it <= 0 } || ids.distinct() != ids
                ) return@withLock false
                if (!render(style, widgetId, ids, configuring = true)) return@withLock false
                preferences.edit { putString("items_$widgetId", ids.joinToString(",")) }
                if (style.daily) scheduleMidnight()
                true
            }
        }

    fun restore(oldIds: IntArray, newIds: IntArray) {
        preferences.edit {
            oldIds.forEach { remove("items_$it") }
            oldIds.zip(newIds).forEach { (old, new) ->
                putString("items_$new", preferences.getString("items_$old", null))
            }
        }
    }

    suspend fun delete(ids: IntArray) = mutex.withLock {
        preferences.edit { ids.forEach { remove("items_$it") } }
        scheduleMidnight()
    }

    suspend fun update(style: WidgetPreview, widgetIds: IntArray) = mutex.withLock {
        if (style.daily) scheduleMidnight()
        widgetIds.forEach { render(style, it, selection(it)) }
    }

    suspend fun dayChanged(id: Long) = refresh(HomePage.THOSE_DAYS, id)

    suspend fun personChanged(id: Long, birthdayId: Long?) {
        refresh(HomePage.PEOPLE, id)
        if (birthdayId != null) dayChanged(birthdayId)
    }

    suspend fun checkInChanged(id: Long) = refresh(HomePage.CHECK_IN, id)

    suspend fun pomodoroChanged() = refresh(HomePage.POMODORO, null)

    private suspend fun refresh(page: HomePage, itemId: Long?) = withContext(NonCancellable + Dispatchers.IO) {
        mutex.withLock {
            for (style in WidgetPreview.entries) {
                if (style.page != page) continue
                for (widgetId in installedIds(style)) {
                    val ids = selection(widgetId)
                    if (itemId == null || itemId in ids) render(style, widgetId, ids)
                }
            }
        }
    }

    suspend fun checkIn(widgetId: Int, id: Long): Int {
        if (styleFor(widgetId)?.page != HomePage.CHECK_IN || selection(widgetId).singleOrNull() != id) {
            return R.string.check_in_failed
        }
        return try {
            if (container.checkIns.checkIn(id)) R.string.check_in_success
            else {
                checkInChanged(id)
                R.string.check_in_done
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            checkInChanged(id)
            R.string.check_in_failed
        }
    }

    private suspend fun render(
        style: WidgetPreview,
        widgetId: Int,
        ids: List<Long>,
        configuring: Boolean = false,
    ): Boolean {
        return try {
            val content = container.widgetContent(style, ids, LocalDate.now())
            if (configuring && (content == null || content is WidgetContent.Days && content.items.size != ids.size)) {
                return false
            }
            manager.updateAppWidget(widgetId, context.widgetViews(container, style, widgetId, content))
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("DujiWidgets", "Could not update $style", error)
            false
        }
    }

    suspend fun refreshDaily(force: Boolean = false) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val today = LocalDate.now().toEpochDay()
            val widgets = dailyWidgets()
            scheduleMidnight(widgets)
            if (widgets.isEmpty() || !force && preferences.getLong(LAST_DAY, -1) == today) return@withLock
            var success = true
            widgets.forEach { (style, id) ->
                if (!render(style, id, selection(id))) success = false
            }
            if (success) preferences.edit { putLong(LAST_DAY, today) }
        }
    }

    private fun installedIds(style: WidgetPreview): IntArray = try {
        manager.getAppWidgetIds(style.component(context))
    } catch (error: RuntimeException) {
        Log.w("DujiWidgets", "Could not read widget IDs", error)
        intArrayOf()
    }

    private fun dailyWidgets() = WidgetPreview.entries.filter { it.daily }.flatMap { style ->
        installedIds(style).map { style to it }
    }

    private fun scheduleMidnight(widgets: List<Pair<WidgetPreview, Int>> = dailyWidgets()) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val alarm = Intent(context, WidgetReceiver::class.java).setAction(MIDNIGHT)
        fun cancel(slot: Int) {
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
            PendingIntent.getBroadcast(context, slot, alarm, flags)?.let { alarms.cancel(it) }
        }
        if (widgets.isEmpty()) {
            cancel(0)
            cancel(1)
            preferences.edit { remove(LAST_DAY) }
            return
        }
        val now = ZonedDateTime.now()
        val trigger = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant().toEpochMilli()
        val operation = PendingIntent.getBroadcast(context, 0, alarm, PendingIntent.FLAG_IMMUTABLE)
        try {
            if (alarms.canScheduleExactAlarms()) {
                // 撤销精确闹钟权限会清除已排定的精确闹钟，保留一个不唤醒设备的后备闹钟。
                val backup = PendingIntent.getBroadcast(context, 1, alarm, PendingIntent.FLAG_IMMUTABLE)
                alarms.set(AlarmManager.RTC, trigger + 60_000L, backup)
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
                return
            }
        } catch (_: SecurityException) {
            // 检查后权限仍可能被撤回。
        }
        cancel(1)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
    }

    private companion object {
        const val LAST_DAY = "last_refresh_day"
    }
}
