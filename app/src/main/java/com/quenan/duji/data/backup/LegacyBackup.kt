package com.quenan.duji.data.backup

import android.util.JsonReader
import android.util.JsonToken
import com.quenan.duji.calendar.DayCalendar
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.data.checkin.CheckInRecord
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayEvent
import com.quenan.duji.data.day.DayRepeat
import com.quenan.duji.data.day.DayRepository
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

internal data class LegacyBackupInfo(
    val version: Int,
    val skippedItems: Int,
    val skippedDates: Int,
    val hasNotes: Boolean,
    val changedReminders: Boolean,
    val expandedDates: Boolean,
)

internal class NoLegacyRecords : IOException()

internal fun JsonReader.readLegacyBackup(
    repository: DayRepository,
    version: Int,
    today: LocalDate,
): BackupManifest {
    var skippedItems = 0
    var skippedDates = 0
    val days = mutableListOf<DayEvent>()
    var items = emptyList<CheckInItem>()
    var records = emptyList<CheckInRecord>()
    var hasNotes = false
    var changedReminders = false
    var expandedDates = false
    val sections = mutableSetOf<String>()
    while (hasNext()) {
        val key = nextName()
        require(sections.add(key))
        when (key) {
            "items" -> {
                beginArray()
                while (hasNext()) {
                    if (++skippedItems > MaxItems) throw BackupTooLarge()
                    require(peek() == JsonToken.BEGIN_OBJECT)
                    skipValue()
                }
                endArray()
            }
            "days" -> {
                beginArray()
                while (hasNext()) {
                    val entry = Fields(this, legacy = true)
                    val target = LocalDate.parse(entry.text("targetDate").trim())
                    if (target !in DayCalendar.minimum..DayCalendar.maximum) {
                        skippedDates++
                        continue
                    }
                    val targets = entry.legacyTargets(target)
                    if (days.size + targets.size > MaxItems) throw BackupTooLarge()
                    if (targets.size > 1) expandedDates = true
                    if (entry.textOr("note", "").isNotBlank()) hasNotes = true
                    val reminder = entry.flagOrFalse("reminderEnabled")
                    val lead = if (reminder) entry.longOr("reminderDaysBefore", 3) else 0
                    val representable = lead == 0L || lead == 1L || lead == 7L
                    if (!representable || (lead > 0 && entry.flagOrFalse("remindOnDay"))) changedReminders = true
                    val hour = entry.longOr("reminderHour", 8).coerceIn(0, 23)
                    val minute = entry.longOr("reminderMinute", 0).coerceIn(0, 59)
                    val created = entry.longOr("createdAt", 0).takeIf { it > 0 } ?: entry.longOr("id", 0)
                    for ((date, repeat) in targets) {
                        val draft = DayDraft(
                            name = entry.text("name"),
                            targetEpochDay = date.toEpochDay(),
                            isLunar = repeat != DayRepeat.WEEKLY && repeat != DayRepeat.MONTHLY &&
                                entry.flagOrFalse("isLunar"),
                            repeatRule = repeat,
                            customCycleDays = null,
                            pinned = entry.flagOrFalse("isPinned"),
                            hideYear = repeat == DayRepeat.MONTHLY,
                            emoji = entry.textOr("emoji", "📅"),
                            includeStartDay = false,
                            reminderLeadDays = if (representable) lead.toInt() else 0,
                            reminderMinutes = (hour * 60 + minute).toInt(),
                            preciseTime = false,
                            color = null,
                        )
                        days += repository.event(draft, today, created).copy(id = days.size + 1L)
                    }
                }
                endArray()
            }
            "checkInItems" -> items = rows(MaxItems) {
                val item = Fields(this)
                CheckInItem(id = item.long("id"), name = item.text("name").trim().also { require(it.isNotEmpty()) })
            }
            "checkInRecords" -> records = rows(MaxRecords) {
                val record = Fields(this)
                CheckInRecord(record.long("itemId"), LocalDate.parse(record.text("date").trim()).toEpochDay())
            }
            else -> skipValue()
        }
    }
    endObject()
    require(peek() == JsonToken.END_DOCUMENT)
    require("items" in sections && "days" in sections)
    require(version == 1 || ("checkInItems" in sections && "checkInRecords" in sections))
    if (days.isEmpty() && items.isEmpty() && records.isEmpty()) throw NoLegacyRecords()
    return BackupManifest(
        createdAt = null, days = days, people = emptyList(), items = items, records = records, focus = emptyList(),
        legacy = LegacyBackupInfo(version, skippedItems, skippedDates, hasNotes, changedReminders, expandedDates),
    )
}

private fun Fields.legacyTargets(date: LocalDate): List<Pair<LocalDate, DayRepeat>> {
    val repeat = when (textOr("type", "DAYS")) {
        "BIRTHDAY" -> DayRepeat.BIRTHDAY
        "ANNIVERSARY" -> DayRepeat.YEARLY
        "DAYS" -> when (textOr("repeatCycle", "NONE")) {
            "NONE" -> DayRepeat.NONE
            "WEEKLY" -> DayRepeat.WEEKLY
            "MONTHLY" -> DayRepeat.MONTHLY
            "YEARLY" -> DayRepeat.YEARLY
            else -> error("Invalid repeat cycle")
        }
        else -> error("Invalid day type")
    }
    val targets = when (repeat) {
        DayRepeat.WEEKLY -> numbers("weekDays").distinct().sorted().map { index ->
            require(index in 0..6)
            val weekday = DayOfWeek.of(index + 1)
            date.with(TemporalAdjusters.previousOrSame(weekday)).takeIf { it >= DayCalendar.minimum }
                ?: date.with(TemporalAdjusters.nextOrSame(weekday))
        }
        DayRepeat.MONTHLY -> numbers("monthDays").distinct().sorted().map { day ->
            require(day in 1..31)
            DayCalendar.monthlyAnchor(day, date)
        }
        else -> emptyList()
    }
    return targets.ifEmpty { listOf(date) }.map { it to repeat }
}
