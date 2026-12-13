package com.quenan.duji.data.day

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.quenan.duji.calendar.LunarDay
import java.time.LocalDate

internal enum class DayRepeat {
    NONE, WEEKLY, MONTHLY, YEARLY, BIRTHDAY, CUSTOM,
}

internal data class DayDraft(
    val name: String,
    val targetEpochDay: Long,
    val isLunar: Boolean,
    val repeatRule: DayRepeat,
    val customCycleDays: Int?,
    val pinned: Boolean,
    val hideYear: Boolean,
    val emoji: String?,
    val includeStartDay: Boolean,
    val reminderLeadDays: Int,
    val reminderMinutes: Int,
    val preciseTime: Boolean,
    val color: Int?,
)

@Entity(
    tableName = "day_events",
    indices = [
        Index(
            value = ["pinned", "nextOccurrenceEpochDay", "id"],
            orders = [Index.Order.DESC, Index.Order.ASC, Index.Order.DESC],
        ),
        Index(value = ["nextOccurrenceEpochDay"]),
        Index(value = ["calculatedForEpochDay"]),
    ],
)
internal data class DayEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @Embedded val draft: DayDraft,
    @Embedded(prefix = "lunar_") val lunarDate: LunarDay?,
    val nextOccurrenceEpochDay: Long,
    val calculatedForEpochDay: Long,
    val createdAt: Long,
    val updatedAt: Long,
)

internal data class DayScheduleUpdate(
    val id: Long,
    val nextOccurrenceEpochDay: Long,
    val calculatedForEpochDay: Long,
)

internal data class DayListItem(
    val id: Long,
    val name: String,
    val nextOccurrenceEpochDay: Long,
    val isLunar: Boolean,
    val hideYear: Boolean,
    val pinned: Boolean,
    val emoji: String?,
    val includeStartDay: Boolean,
    val preciseTime: Boolean,
    val color: Int?,
)

internal data class DaySummary(
    val event: DayListItem,
    val date: LocalDate,
    val lunarDate: LunarDay?,
)
