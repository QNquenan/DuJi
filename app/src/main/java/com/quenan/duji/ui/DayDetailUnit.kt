package com.quenan.duji.ui

import androidx.annotation.StringRes
import com.quenan.duji.R
import java.math.BigDecimal
import java.math.RoundingMode

internal enum class DayDetailUnit(
    @StringRes val title: Int,
    @StringRes val label: Int,
    private val daysPerUnit: Long,
) {
    YEARS(R.string.day_detail_view_years, R.string.day_detail_unit_years, 365),
    MONTHS(R.string.day_detail_view_months, R.string.day_detail_unit_months, 30),
    WEEKS(R.string.day_detail_view_weeks, R.string.day_detail_unit_weeks, 7),
    DAYS(R.string.day_detail_view_days, R.string.day_detail_unit_days, 1);

    fun parts(days: Long): List<DayDetailNumberPart> {
        if (days == 0L || this == DAYS) return listOf(DayDetailNumberPart(days.toString(), this))
        if (days < daysPerUnit) {
            val number = BigDecimal.valueOf(days)
                .divide(BigDecimal.valueOf(daysPerUnit), 3, RoundingMode.DOWN).toPlainString()
            return listOf(DayDetailNumberPart(number, this))
        }
        val units = when (this) {
            YEARS -> listOf(YEARS, MONTHS, DAYS)
            MONTHS -> listOf(MONTHS, DAYS)
            WEEKS -> listOf(WEEKS, DAYS)
            DAYS -> listOf(DAYS)
        }
        return buildList {
            var remaining = days
            units.forEach { unit ->
                val count = remaining / unit.daysPerUnit
                remaining %= unit.daysPerUnit
                if (count > 0) add(DayDetailNumberPart(count.toString(), unit))
            }
        }
    }
}

internal data class DayDetailNumberPart(val number: String, val unit: DayDetailUnit)
