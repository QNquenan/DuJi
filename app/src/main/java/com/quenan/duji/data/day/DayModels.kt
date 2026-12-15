package com.quenan.duji.data.day

import androidx.room.Embedded
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.quenan.duji.calendar.LunarDay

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
    val nameBackgroundColor: Int? = null,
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
    @Embedded(prefix = "appearance_") val appearance: DayAppearanceEffects = DayAppearanceEffects(),
    val backgroundPath: String? = null,
    @ColumnInfo(defaultValue = "1.0") val backgroundScale: Float = 1f,
    @ColumnInfo(defaultValue = "0.0") val backgroundOffsetX: Float = 0f,
    @ColumnInfo(defaultValue = "0.0") val backgroundOffsetY: Float = 0f,
    @ColumnInfo(defaultValue = "0.0") val backgroundBrightness: Float = 0f,
    @ColumnInfo(defaultValue = "0") val backgroundBlur: Boolean = false,
    @ColumnInfo(defaultValue = "24.0") val backgroundBlurRadius: Float = 24f,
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
    val nameBackgroundColor: Int?,
    @Embedded(prefix = "appearance_") val appearance: DayAppearanceEffects = DayAppearanceEffects(),
)

internal data class DayAppearanceEffects(
    @ColumnInfo(defaultValue = "0") val theme: Int = 0,
    @ColumnInfo(defaultValue = "0") val cardTextColor: Int = 0,
    @ColumnInfo(defaultValue = "1") val glass: Boolean = true,
    @ColumnInfo(defaultValue = "0.0") val cardTint: Float = DEFAULT_CARD_TINT,
    @ColumnInfo(defaultValue = "0.24") val glassTint: Float = DEFAULT_GLASS_TINT,
    @ColumnInfo(defaultValue = "12.0") val blur: Float = 12f,
    @ColumnInfo(defaultValue = "2") val refraction: Int = 2,
    @ColumnInfo(defaultValue = "1") val edge: Int = 1,
    @ColumnInfo(defaultValue = "1") val rim: Boolean = true,
) {
    fun validate() {
        require(theme in 0..3 && cardTextColor in 0..2 && refraction in 0..4 && edge in 0..3)
        require(cardTint.isFinite() && cardTint in 0f..1f)
        require(glassTint.isFinite() && glassTint in 0f..1f)
        require(blur.isFinite() && blur in 0f..80f)
    }

    companion object {
        const val DEFAULT_CARD_TINT = 0f
        const val DEFAULT_GLASS_TINT = 0.24f
    }
}
