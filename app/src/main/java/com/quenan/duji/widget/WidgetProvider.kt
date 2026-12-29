package com.quenan.duji.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.annotation.StringRes
import com.quenan.duji.DujiApplication
import com.quenan.duji.R
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.ui.showToast
import com.quenan.duji.ui.theme.UiSpacing
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class WidgetPreview(
    @StringRes val title: Int,
    @StringRes val description: Int,
    val columns: Int,
    val rows: Int,
    val page: HomePage,
    val provider: Class<out WidgetProvider>,
) {
    Calendar(R.string.widget_calendar, R.string.widget_calendar_description, 2, 2,
        HomePage.THOSE_DAYS, CalendarWidget::class.java),
    MiniCalendar(R.string.widget_mini_calendar, R.string.widget_mini_calendar_description, 1, 1,
        HomePage.THOSE_DAYS, MiniCalendarWidget::class.java),
    DayList(R.string.widget_day_list, R.string.widget_day_list_description, 4, 2,
        HomePage.THOSE_DAYS, DayListWidget::class.java),
    CheckIn(R.string.widget_check_in, R.string.widget_check_in_description, 2, 2,
        HomePage.CHECK_IN, CheckInWidget::class.java),
    CheckInDetail(R.string.widget_check_in, R.string.widget_check_in_detail_description, 4, 2,
        HomePage.CHECK_IN, CheckInDetailWidget::class.java),
    Pomodoro(R.string.pomodoro, R.string.widget_pomodoro_description, 4, 2,
        HomePage.POMODORO, PomodoroWidget::class.java),
    Profile(R.string.people, R.string.widget_profile_description, 2, 1,
        HomePage.PEOPLE, ProfileWidget::class.java);

    val dimensions = "$columns × $rows"
    val width = span(columns)
    val height = span(rows)
    val corner = if (rows == 1) UiSpacing.widgetSmallCorner else UiSpacing.widgetCorner
    val limit get() = if (this == DayList) 3 else 1
    val daily get() = page == HomePage.THOSE_DAYS || page == HomePage.CHECK_IN
    fun component(context: Context) = ComponentName(context, provider)

    private fun span(cells: Int) = UiSpacing.widgetCell * cells + UiSpacing.widgetCellGap * (cells - 1)

    fun requestPin(context: Context, ids: List<Long> = emptyList()): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        // 桌面直接固定时会跳过配置页，只有回调才能拿到分配给这次选择的实例 ID。
        val callback = if (this == Pomodoro) null else PendingIntent.getBroadcast(
            context, 0,
            Intent(context, WidgetReceiver::class.java).setAction(PIN)
                .setIdentifier(UUID.randomUUID().toString())
                .putExtra(STYLE, name).putExtra(ITEMS, ids.toLongArray()),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT,
        )
        val requested = try {
            manager.requestPinAppWidget(component(context), null, callback)
        } catch (_: IllegalStateException) {
            false
        } catch (_: SecurityException) {
            false
        }
        if (!requested) callback?.cancel()
        return requested
    }
}

class CalendarWidget : WidgetProvider()
class MiniCalendarWidget : WidgetProvider()
class DayListWidget : WidgetProvider()
class CheckInWidget : WidgetProvider()
class CheckInDetailWidget : WidgetProvider()
class PomodoroWidget : WidgetProvider()
class ProfileWidget : WidgetProvider()

abstract class WidgetProvider : AppWidgetProvider() {
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        onUpdate(context, manager, intArrayOf(appWidgetId))
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val style = WidgetPreview.entries.first { it.provider == javaClass }
        receive(context) { update(style, appWidgetIds) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        receive(context) { delete(appWidgetIds) }
    }

    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        context.widgets.restore(oldWidgetIds, newWidgetIds)
    }
}

private const val PIN = "com.quenan.duji.widget.PIN"
private const val STYLE = "style"
private const val ITEMS = "items"
internal const val MIDNIGHT = "com.quenan.duji.widget.MIDNIGHT"
internal const val CHECK_IN = "com.quenan.duji.widget.CHECK_IN"
internal const val ITEM_ID = "widget_item_id"

class WidgetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        receive(context) {
            when (intent.action) {
                Intent.ACTION_MY_PACKAGE_REPLACED -> packageReplaced()
                PIN -> {
                    val style = WidgetPreview.entries.firstOrNull { it.name == intent.getStringExtra(STYLE) }
                    val ids = intent.getLongArrayExtra(ITEMS)?.toList()
                    if (style != null && ids != null) configure(widgetId, style, ids)
                }
                CHECK_IN -> {
                    val id = intent.getLongExtra(ITEM_ID, 0)
                    val message = checkIn(widgetId, id)
                    withContext(Dispatchers.Main) { context.showToast(context.getString(message)) }
                }
                else -> refreshDaily(force = intent.action != MIDNIGHT && intent.action != Intent.ACTION_DATE_CHANGED)
            }
        }
    }
}

private val Context.widgets get() = (applicationContext as DujiApplication).container.widgets

private fun BroadcastReceiver.receive(context: Context, block: suspend DujiWidgets.() -> Unit) {
    val result = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            context.widgets.block()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("DujiWidgets", "Widget broadcast failed", error)
        } finally {
            result.finish()
        }
    }
}
