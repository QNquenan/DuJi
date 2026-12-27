package com.quenan.duji.data.checkin

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "duji_check_in_items")
internal data class CheckInItem(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(
    tableName = "duji_check_in_days",
    primaryKeys = ["itemId", "epochDay"],
    foreignKeys = [ForeignKey(
        entity = CheckInItem::class,
        parentColumns = ["id"],
        childColumns = ["itemId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
internal data class CheckInRecord(val itemId: Long, val epochDay: Long)

internal data class CheckInMonthRow(val totalDays: Int, val epochDay: Long?)

@Dao
internal interface CheckInDao {
    @Query("SELECT * FROM duji_check_in_items ORDER BY id")
    fun observeItems(): Flow<List<CheckInItem>>

    @Query("""
        SELECT totals.totalDays, days.epochDay
        FROM (SELECT COUNT(*) AS totalDays FROM duji_check_in_days WHERE itemId = :itemId) AS totals
        LEFT JOIN duji_check_in_days AS days
            ON days.itemId = :itemId AND days.epochDay BETWEEN :firstDay AND :lastDay
    """)
    fun observeMonth(itemId: Long, firstDay: Long, lastDay: Long): Flow<List<CheckInMonthRow>>

    @Insert
    suspend fun insert(item: CheckInItem): Long

    @Query("UPDATE duji_check_in_items SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String): Int

    @Query("DELETE FROM duji_check_in_items WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun record(record: CheckInRecord): Long
}
