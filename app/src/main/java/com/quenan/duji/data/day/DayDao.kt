package com.quenan.duji.data.day

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
internal interface DayDao {
    @Query("""
        SELECT id, name, nextOccurrenceEpochDay, isLunar, hideYear, pinned,
               emoji, includeStartDay, preciseTime, color
        FROM day_events
        WHERE :query = '' OR instr(lower(name), lower(:query)) > 0
        ORDER BY pinned DESC, nextOccurrenceEpochDay ASC, id DESC
    """)
    fun pagingSource(query: String): PagingSource<Int, DayListItem>

    @Query("SELECT * FROM day_events WHERE id = :id")
    suspend fun get(id: Long): DayEvent?

    @Insert
    suspend fun insert(event: DayEvent): Long

    @Update
    suspend fun update(event: DayEvent): Int

    @Query("DELETE FROM day_events WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("""
        SELECT * FROM day_events
        WHERE repeatRule != 'NONE' AND nextOccurrenceEpochDay < :today
        ORDER BY nextOccurrenceEpochDay, id LIMIT :limit
    """)
    suspend fun expired(today: Long, limit: Int): List<DayEvent>

    @Query("""
        SELECT * FROM day_events
        WHERE repeatRule != 'NONE' AND calculatedForEpochDay > :today
        ORDER BY calculatedForEpochDay, id LIMIT :limit
    """)
    suspend fun afterClockRollback(today: Long, limit: Int): List<DayEvent>

    @Update(entity = DayEvent::class)
    suspend fun updateSchedules(updates: List<DayScheduleUpdate>)
}
