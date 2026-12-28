package com.quenan.duji.data.checkin

import androidx.collection.LongSet
import androidx.collection.MutableLongSet
import androidx.collection.emptyLongSet
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.map

internal data class CheckInHistory(
    val days: LongSet = emptyLongSet(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val pastYearCount: Int = 0,
) {
    fun countIn(month: YearMonth): Int =
        (month.atDay(1).toEpochDay()..month.atEndOfMonth().toEpochDay()).count { it in days }
}

internal fun checkInYearStart(today: LocalDate): LocalDate = today.minusYears(1).plusDays(1)

internal class CheckInRepository(private val dao: CheckInDao, private val onChanged: suspend (Long) -> Unit) {
    fun observeItems() = dao.observeItems()

    suspend fun get(id: Long) = dao.get(id)

    suspend fun pendingCount(today: LocalDate) = dao.pendingCount(today.toEpochDay())

    fun observeHistory(id: Long, today: LocalDate) = dao.observeDays(id).map { days ->
        val todayEpoch = today.toEpochDay()
        val yearStart = checkInYearStart(today).toEpochDay()
        val recorded = MutableLongSet(days.size)
        var previous = Long.MIN_VALUE
        var streak = 0
        var current = 0
        var longest = 0
        var pastYearCount = 0
        for (day in days) {
            recorded.add(day)
            if (day in yearStart..todayEpoch) pastYearCount++
            streak = if (day == previous + 1) streak + 1 else 1
            if (day == todayEpoch || day == todayEpoch - 1) current = streak
            longest = maxOf(longest, streak)
            previous = day
        }
        CheckInHistory(recorded, current, longest, pastYearCount)
    }

    suspend fun create(name: String): Long {
        require(name.isNotBlank())
        return dao.insert(CheckInItem(name = name.trim()))
    }

    suspend fun rename(id: Long, name: String) {
        require(name.isNotBlank())
        check(dao.rename(id, name.trim()) == 1)
        onChanged(id)
    }

    suspend fun setPinned(id: Long, pinned: Boolean): Boolean = dao.setPinned(id, pinned) == 1

    suspend fun reorder(items: List<CheckInItem>) {
        dao.updateOrder(items.mapIndexedNotNull { index, item ->
            if (item.sortOrder == index) null else CheckInPosition(item.id, index)
        })
    }

    suspend fun delete(id: Long) {
        check(dao.delete(id) == 1)
        onChanged(id)
    }

    suspend fun checkIn(id: Long): Boolean =
        (dao.record(CheckInRecord(id, LocalDate.now().toEpochDay())) != -1L)
            .also { if (it) onChanged(id) }
}
