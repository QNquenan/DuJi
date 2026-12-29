package com.quenan.duji.widget

import com.quenan.duji.data.AppContainer
import com.quenan.duji.data.day.DayOccurrences
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.data.settings.PomodoroSettings
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlinx.coroutines.flow.first

internal data class WidgetDay(
    val id: Long,
    val name: String,
    val days: Long,
    val month: Int,
    val day: Int,
    val elapsed: Boolean = false,
    val titleColor: Int? = null,
)

internal fun widgetTitleColor(color: Int?): Int? = color?.takeIf { it ushr 24 != 0 }

internal sealed interface WidgetContent {
    data class Days(val items: List<WidgetDay>) : WidgetContent
    data class Profile(
        val id: Long, val name: String, val relationship: String, val avatar: String?, val titleColor: Int? = null,
    ) : WidgetContent
    data class CheckIn(
        val id: Long,
        val name: String,
        val done: Boolean,
        val streak: Int,
        val month: Int,
        val total: Int,
    ) : WidgetContent
    data class Pomodoro(val settings: PomodoroSettings) : WidgetContent
}

internal suspend fun AppContainer.widgetContent(
    style: WidgetPreview,
    ids: List<Long>,
    today: LocalDate,
): WidgetContent? {
    val id = ids.firstOrNull()
    return when (style.page) {
        HomePage.THOSE_DAYS -> {
            val items = ids.take(style.limit).mapNotNull { itemId ->
                val event = days.get(itemId) ?: return@mapNotNull null
                val date = DayOccurrences.next(event.draft, event.lunarDate, today)
                val delta = date.toEpochDay() - today.toEpochDay()
                WidgetDay(
                    itemId, event.draft.name, abs(delta) + if (event.draft.includeStartDay) 1 else 0,
                    date.monthValue, date.dayOfMonth, delta < 0, widgetTitleColor(event.draft.color),
                )
            }
            if (items.isEmpty()) null else WidgetContent.Days(items)
        }
        HomePage.PEOPLE -> {
            val person = people.get(id ?: return null) ?: return null
            WidgetContent.Profile(
                person.id, person.name, person.relationship.ifBlank { person.appellation },
                person.avatarPath, widgetTitleColor(person.color),
            )
        }
        HomePage.CHECK_IN -> {
            val item = checkIns.get(id ?: return null) ?: return null
            val history = checkIns.observeHistory(item.id, today).first()
            WidgetContent.CheckIn(
                item.id, item.name, today.toEpochDay() in history.days, history.currentStreak,
                history.countIn(YearMonth.from(today)), history.days.size,
            )
        }
        HomePage.POMODORO -> WidgetContent.Pomodoro(settings.settings.first().pomodoro)
    }
}
