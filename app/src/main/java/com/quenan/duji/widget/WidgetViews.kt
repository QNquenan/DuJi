package com.quenan.duji.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.text.SpannableString
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.TypefaceSpan
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import com.quenan.duji.MainActivity
import com.quenan.duji.R
import com.quenan.duji.WidgetConfigureActivity
import com.quenan.duji.data.AppContainer
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.ui.personMonogram
import com.quenan.duji.ui.theme.StatusColors
import java.io.IOException
import kotlin.math.roundToInt

private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
private val rows = intArrayOf(R.id.widget_row_0, R.id.widget_row_1, R.id.widget_row_2)
private val titles = intArrayOf(R.id.widget_name_0, R.id.widget_name_1, R.id.widget_name_2)
private val dates = intArrayOf(R.id.widget_date_0, R.id.widget_date_1, R.id.widget_date_2)
private val counts = intArrayOf(R.id.widget_count_0, R.id.widget_count_1, R.id.widget_count_2)
private val units = intArrayOf(R.id.widget_unit_0, R.id.widget_unit_1, R.id.widget_unit_2)

internal suspend fun Context.widgetViews(
    container: AppContainer,
    style: WidgetPreview,
    widgetId: Int,
    content: WidgetContent?,
    colors: WidgetPalette,
    needsSetup: Boolean,
): RemoteViews {
    fun open(itemId: Long = 0): PendingIntent {
        val action = when (style.page) {
            HomePage.THOSE_DAYS -> MainActivity.OPEN_DAY
            HomePage.PEOPLE -> MainActivity.OPEN_PERSON
            HomePage.CHECK_IN -> MainActivity.OPEN_CHECK_IN
            HomePage.POMODORO -> MainActivity.OPEN_POMODORO
        }
        val intent = Intent(this, MainActivity::class.java).setAction(action)
            .setIdentifier(itemId.toString()).putExtra(ITEM_ID, itemId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(this, widgetId, intent, FLAGS)
    }

    val layout = when (style) {
        WidgetPreview.Calendar -> R.layout.widget_calendar
        WidgetPreview.MiniCalendar -> R.layout.widget_mini_calendar
        WidgetPreview.DayList -> R.layout.widget_day_list
        WidgetPreview.Profile -> R.layout.widget_profile
        WidgetPreview.CheckIn -> R.layout.widget_check_in
        WidgetPreview.CheckInDetail -> R.layout.widget_check_in_detail
        WidgetPreview.Pomodoro -> R.layout.widget_pomodoro
    }
    if (content == null) {
        val intent = Intent(this, WidgetConfigureActivity::class.java)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        return RemoteViews(packageName, R.layout.widget_empty).apply {
            setInt(R.id.widget_root, "setBackgroundResource", 0)
            setTextColor(R.id.widget_name, colors.accent)
            setTextViewText(R.id.widget_name, getString(if (needsSetup) R.string.onboarding_required else R.string.widget_choose_again))
            if (needsSetup) {
                setOnClickPendingIntent(R.id.widget_root, open())
            } else {
                setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(this@widgetViews, widgetId, intent, FLAGS))
            }
        }
    }
    return RemoteViews(packageName, layout).apply {
        setInt(R.id.widget_root, "setBackgroundResource", 0)
        fun tint(id: Int) = setColorStateList(id, "setImageTintList", ColorStateList.valueOf(colors.accent))
        when (content) {
            is WidgetContent.Days -> {
                val list = style == WidgetPreview.DayList
                val mini = style == WidgetPreview.MiniCalendar
                setOnClickPendingIntent(R.id.widget_root, open(if (list) 0 else content.items.first().id))
                if (list) rows.forEachIndexed { index, row ->
                    setViewVisibility(row, if (index < content.items.size) View.VISIBLE else View.GONE)
                }
                content.items.forEachIndexed { index, day ->
                    val accent = day.accent ?: colors.accent
                    val label = if (day.elapsed) R.string.day_detail_elapsed else R.string.day_detail_remaining
                    val name = if (mini || list && !day.elapsed) day.name else getString(label, day.name)
                    val title = if (list) titles[index] else R.id.widget_name
                    val number = if (mini && day.elapsed) getString(R.string.widget_elapsed, day.days) else day.days.toString()
                    val unit = resources.getQuantityString(R.plurals.widget_day_unit, day.days.toInt())
                    val countId = if (list) counts[index] else R.id.widget_count
                    val countColor = if (list) accent else colors.ink
                    setTextViewText(title, name)
                    setTextColor(title, if (list) colors.ink else accent)
                    setTextViewText(countId, if (mini) miniCalendarCount(number, unit) else number)
                    setTextColor(countId, countColor)
                    if (mini) return@forEachIndexed

                    val unitId = if (list) units[index] else R.id.widget_unit
                    setTextViewText(unitId, unit)
                    setTextColor(unitId, countColor)
                    val date = getString(R.string.solar_month_day, day.month, day.day)
                    val dateId = if (list) dates[index] else R.id.widget_date
                    setTextViewText(dateId, date)
                    setTextColor(dateId, colors.caption)
                    if (list) {
                        setOnClickPendingIntent(rows[index], open(day.id))
                    } else {
                        setInt(R.id.widget_icon, "setBackgroundResource", 0)
                        setImageViewBitmap(R.id.widget_icon, widgetCalendarIcon(accent))
                    }
                }
            }
            is WidgetContent.Profile -> {
                setOnClickPendingIntent(R.id.widget_root, open(content.id))
                setTextViewText(R.id.widget_name, content.name)
                setTextColor(R.id.widget_name, content.titleColor ?: colors.ink)
                setTextViewText(R.id.widget_relationship, content.relationship)
                setTextColor(R.id.widget_relationship, colors.caption)
                setViewVisibility(R.id.widget_relationship, if (content.relationship.isBlank()) View.GONE else View.VISIBLE)
                val photo = content.avatar?.let { widgetAvatar(container, it) }
                setViewVisibility(R.id.widget_avatar, if (photo == null) View.GONE else View.VISIBLE)
                setViewVisibility(R.id.widget_monogram, if (photo == null) View.VISIBLE else View.GONE)
                if (photo != null) setImageViewBitmap(R.id.widget_avatar, photo)
                else {
                    setTextViewText(R.id.widget_monogram, personMonogram(content.name))
                    setTextColor(R.id.widget_monogram, colors.onAccent)
                    setColorStateList(R.id.widget_monogram, "setBackgroundTintList", ColorStateList.valueOf(colors.accent))
                }
            }
            is WidgetContent.CheckIn -> {
                setOnClickPendingIntent(R.id.widget_root, open(content.id))
                val action = Intent(this@widgetViews, WidgetReceiver::class.java).setAction(CHECK_IN)
                    .setIdentifier(content.id.toString()).putExtra(ITEM_ID, content.id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                setOnClickPendingIntent(R.id.widget_action, PendingIntent.getBroadcast(this@widgetViews, widgetId, action, FLAGS))
                setContentDescription(R.id.widget_action, getString(if (content.done) R.string.check_in_done else R.string.check_in_today))
                val mark = WidgetCheckMark(content.done, Color(colors.accent))
                val markTint = ColorStateList.valueOf(mark.tint.toArgb())
                setImageViewResource(R.id.widget_action, mark.icon)
                setColorStateList(R.id.widget_action, "setImageTintList", markTint)
                setColorStateList(R.id.widget_action, "setBackgroundTintList", markTint)
                setTextViewText(R.id.widget_name, content.name)
                setTextColor(R.id.widget_name, colors.ink)
                if (style == WidgetPreview.CheckIn) {
                    tint(R.id.widget_icon)
                    setTextViewText(R.id.widget_streak, getString(R.string.widget_streak, content.streak))
                    setTextColor(R.id.widget_streak, colors.ink)
                } else {
                    fun metric(id: Int, label: Int, count: Int) {
                        setTextViewText(id, resources.getQuantityString(R.plurals.check_in_days, count, count))
                        setTextColor(id, colors.ink)
                        setTextColor(label, colors.caption)
                    }
                    setTextViewText(R.id.widget_status, getString(if (content.done) R.string.check_in_done else R.string.widget_check_in_pending))
                    setTextColor(R.id.widget_status, if (content.done) colors.accent else StatusColors.widgetPending(Color(colors.ink)).toArgb())
                    metric(R.id.widget_streak, R.id.widget_streak_label, content.streak)
                    metric(R.id.widget_this_month, R.id.widget_month_label, content.month)
                    metric(R.id.widget_total, R.id.widget_total_label, content.total)
                }
            }
            is WidgetContent.Pomodoro -> {
                val settings = content.settings
                val rounds = settings.focusRounds
                setOnClickPendingIntent(R.id.widget_root, open())
                tint(R.id.widget_ring)
                setTextColor(R.id.widget_duration, colors.ink)
                setTextColor(R.id.widget_focus, colors.caption)
                setTextColor(R.id.widget_rounds, colors.ink)
                setTextColor(R.id.widget_short, colors.caption)
                setTextColor(R.id.widget_long, colors.caption)
                setTextViewText(R.id.widget_duration, getString(R.string.widget_minutes, settings.focusMinutes))
                setTextViewText(R.id.widget_rounds, resources.getQuantityString(R.plurals.pomodoro_rounds, rounds, rounds))
                fun pause(title: Int, minutes: Int) = getString(R.string.widget_break, getString(title), minutes)
                setTextViewText(R.id.widget_short, pause(R.string.pomodoro_short_break, settings.shortBreakMinutes))
                setTextViewText(R.id.widget_long, pause(R.string.pomodoro_long_break, settings.longBreakMinutes))
            }
        }
    }
}

private fun miniCalendarCount(number: String, unit: String) =
    SpannableString("$number\u00A0$unit").apply {
        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        setSpan(AbsoluteSizeSpan(10, true), number.length, length, flags)
        setSpan(TypefaceSpan("sans-serif-medium"), number.length, length, flags)
    }

private suspend fun Context.widgetAvatar(container: AppContainer, path: String): Bitmap? {
    val file = container.files.resolve(path) ?: return null
    val pixels = (resources.displayMetrics.density * 44).roundToInt().coerceIn(1, 192)
    return try {
        val image = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, _, _ ->
            decoder.setTargetSize(pixels, pixels)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val rounded = RoundedBitmapDrawableFactory.create(resources, image)
        rounded.isCircular = true
        rounded.setBounds(0, 0, pixels, pixels)
        createBitmap(pixels, pixels).also { rounded.draw(Canvas(it)) }
    } catch (_: IOException) {
        null
    }
}
