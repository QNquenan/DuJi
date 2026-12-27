package com.quenan.duji.data.checkin

import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.map

internal data class CheckInHistory(
    val days: Set<Long> = emptySet(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
) {
    fun countIn(month: YearMonth): Int =
        (month.atDay(1).toEpochDay()..month.atEndOfMonth().toEpochDay()).count { it in days }
}

internal class CheckInRepository(private val dao: CheckInDao) {
    fun observeItems() = dao.observeItems()

    fun observeHistory(id: Long, today: LocalDate) = dao.observeDays(id).map { days ->
        val todayEpoch = today.toEpochDay()
        var previous = Long.MIN_VALUE
        var streak = 0
        var current = 0
        var longest = 0
        for (day in days) {
            streak = if (day == previous + 1) streak + 1 else 1
            if (day == todayEpoch || day == todayEpoch - 1) current = streak
            longest = maxOf(longest, streak)
            previous = day
        }
        CheckInHistory(days.toSet(), current, longest)
    }

    suspend fun create(name: String): Long {
        require(name.isNotBlank())
        return dao.insert(CheckInItem(name = name.trim()))
    }

    suspend fun rename(id: Long, name: String) {
        require(name.isNotBlank())
        check(dao.rename(id, name.trim()) == 1)
    }

    suspend fun delete(id: Long) {
        check(dao.delete(id) == 1)
    }

    suspend fun checkIn(id: Long): Boolean =
        dao.record(CheckInRecord(id, LocalDate.now().toEpochDay())) != -1L
}
