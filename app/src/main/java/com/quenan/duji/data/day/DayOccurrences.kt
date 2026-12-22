package com.quenan.duji.data.day

import com.quenan.duji.calendar.DayCalendar
import com.quenan.duji.calendar.LunarDay
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

internal object DayOccurrences {
    fun next(draft: DayDraft, lunar: LunarDay?, today: LocalDate): LocalDate {
        val target = LocalDate.ofEpochDay(draft.targetEpochDay)
        if (draft.repeatRule == DayRepeat.NONE) return target
        val notBefore = maxOf(target, today)
        return when (draft.repeatRule) {
            DayRepeat.NONE -> target
            DayRepeat.WEEKLY -> everyDays(target, notBefore, 7)
            DayRepeat.CUSTOM -> everyDays(target, notBefore, requireNotNull(draft.customCycleDays))
            DayRepeat.MONTHLY -> if (lunar != null) {
                lunarMonth(lunar, notBefore)
            } else {
                val months = ChronoUnit.MONTHS.between(YearMonth.from(target), YearMonth.from(notBefore))
                val candidate = target.plusMonths(months)
                if (candidate < notBefore) target.plusMonths(months + 1) else candidate
            }
            DayRepeat.YEARLY, DayRepeat.BIRTHDAY -> nextYearly(target, lunar, today)
        }
    }

    fun nextYearly(target: LocalDate, lunar: LunarDay?, today: LocalDate): LocalDate {
        val notBefore = maxOf(target, today)
        if (lunar != null) return lunarYear(lunar, notBefore)
        val candidate = target.withYear(notBefore.year)
        return if (candidate < notBefore) target.withYear(notBefore.year + 1) else candidate
    }

    private fun everyDays(target: LocalDate, notBefore: LocalDate, period: Int): LocalDate {
        val days = ChronoUnit.DAYS.between(target, notBefore)
        val interval = period.toLong()
        return target.plusDays(((days + interval - 1) / interval) * interval)
    }

    private fun lunarMonth(lunar: LunarDay, notBefore: LocalDate): LocalDate {
        val year = DayCalendar.lunar(notBefore).year
        return (year..year + 1).asSequence()
            .flatMap { DayCalendar.monthsOfYear(it).asSequence() }
            .map { it.start.plusDays(minOf(lunar.day, it.dayCount) - 1L) }
            .first { it >= notBefore }
    }

    private fun lunarYear(lunar: LunarDay, notBefore: LocalDate): LocalDate {
        val year = DayCalendar.lunar(notBefore).year
        return (year..year + 1).asSequence().map { candidateYear ->
            val months = DayCalendar.monthsOfYear(candidateYear)
            val month = months.firstOrNull { it.month == lunar.month && it.leap == lunar.leap }
                ?: months.first { it.month == lunar.month && !it.leap }
            month.start.plusDays(minOf(lunar.day, month.dayCount) - 1L)
        }.first { it >= notBefore }
    }
}
