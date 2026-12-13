package com.quenan.duji.calendar

import android.icu.util.Calendar
import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap

internal data class LunarDay(val year: Int, val month: Int, val leap: Boolean, val day: Int)

internal data class LunarMonth(
    val month: Int,
    val leap: Boolean,
    val start: LocalDate,
    val dayCount: Int,
) {
    val firstSelectableDay: Int
        get() = (DayCalendar.minimum.toEpochDay() - start.toEpochDay() + 1).toInt().coerceAtLeast(1)
    val lastSelectableDay: Int
        get() = (DayCalendar.maximum.toEpochDay() - start.toEpochDay() + 1).toInt().coerceAtMost(dayCount)

    fun date(day: Int): LocalDate = start.plusDays(day.coerceIn(firstSelectableDay, lastSelectableDay) - 1L)
}

internal object DayCalendar {
    val minimum: LocalDate = LocalDate.of(1901, 1, 1)
    val maximum: LocalDate = LocalDate.of(2100, 12, 31)
    private val zone = ZoneOffset.ofHours(8)
    private val monthCache = ConcurrentHashMap<Int, List<LunarMonth>>()

    fun clamp(date: LocalDate): LocalDate = date.coerceIn(minimum, maximum)

    fun monthlyAnchor(day: Int, today: LocalDate): LocalDate {
        val month = if (day <= today.lengthOfMonth()) today else today.minusMonths(1)
        return month.withDayOfMonth(day)
    }

    fun lunar(date: LocalDate): LunarDay {
        val calendar = newCalendar()
        calendar.timeInMillis = date.atTime(12, 0).toInstant(zone).toEpochMilli()
        return LunarDay(
            calendar.get(Calendar.EXTENDED_YEAR) - yearOffset,
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.IS_LEAP_MONTH) == 1,
            calendar.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun months(year: Int): List<LunarMonth> = monthsOfYear(year).filter {
        it.start <= maximum && it.start.plusDays(it.dayCount - 1L) >= minimum
    }

    fun monthsOfYear(year: Int): List<LunarMonth> = monthCache.getOrPut(year) {
        val calendar = newCalendar().apply {
            clear()
            set(Calendar.EXTENDED_YEAR, year + yearOffset)
            set(Calendar.MONTH, 0)
            set(Calendar.IS_LEAP_MONTH, 0)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        buildList {
            while (calendar.get(Calendar.EXTENDED_YEAR) - yearOffset == year) {
                val start = Instant.ofEpochMilli(calendar.timeInMillis).atOffset(zone).toLocalDate()
                val count = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                add(LunarMonth(
                    month = calendar.get(Calendar.MONTH) + 1,
                    leap = calendar.get(Calendar.IS_LEAP_MONTH) == 1,
                    start = start,
                    dayCount = count,
                ))
                calendar.add(Calendar.MONTH, 1)
            }
        }
    }

    private fun newCalendar() = ChineseCalendar(TimeZone.getTimeZone("GMT+08:00"))

    // Android 各版本 ICU 的农历纪元不同，用固定农历年内的日期确定偏移。
    private val yearOffset by lazy {
        newCalendar().apply {
            timeInMillis = LocalDate.of(2000, 7, 1).atTime(12, 0).toInstant(zone).toEpochMilli()
        }.get(Calendar.EXTENDED_YEAR) - 2000
    }
}
