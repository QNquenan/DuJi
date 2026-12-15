package com.quenan.duji.data.day

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
internal interface DayDao {
    @RawQuery(observedEntities = [DayEvent::class])
    fun pagingSource(query: RoomRawQuery): PagingSource<Int, DayListItem>

    @Query("SELECT * FROM day_events WHERE id = :id")
    suspend fun get(id: Long): DayEvent?

    @Query("SELECT * FROM day_events WHERE id = :id")
    fun observe(id: Long): Flow<DayEvent?>

    @Query("""
        UPDATE day_events SET color = :color, backgroundPath = :path,
            backgroundScale = :scale, backgroundOffsetX = :offsetX, backgroundOffsetY = :offsetY,
            backgroundBrightness = :brightness, backgroundBlur = :blur,
            updatedAt = :updatedAt WHERE id = :id
    """)
    suspend fun updateAppearance(
        id: Long, color: Int?, path: String?, scale: Float, offsetX: Float, offsetY: Float,
        brightness: Float, blur: Boolean, updatedAt: Long,
    ): Int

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
