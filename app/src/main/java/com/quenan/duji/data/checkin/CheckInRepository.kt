package com.quenan.duji.data.checkin

import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.map

internal data class CheckInMonth(val days: Set<Long> = emptySet(), val totalDays: Int = 0)

internal class CheckInRepository(private val dao: CheckInDao) {
    fun observeItems() = dao.observeItems()

    fun observeMonth(id: Long, month: YearMonth) =
        dao.observeMonth(id, month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay()).map { rows ->
            CheckInMonth(rows.mapNotNullTo(mutableSetOf()) { it.epochDay }, rows.first().totalDays)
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
