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

    fun format(days: Long): String = if (days % daysPerUnit == 0L) {
        (days / daysPerUnit).toString()
    } else {
        BigDecimal.valueOf(days).divide(BigDecimal.valueOf(daysPerUnit), 3, RoundingMode.DOWN).toPlainString()
    }
}
