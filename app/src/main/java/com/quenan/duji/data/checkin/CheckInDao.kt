package com.quenan.duji.data.checkin

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "duji_check_in_items")
internal data class CheckInItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sortOrder: Int? = null,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
)

internal data class CheckInPosition(val id: Long, val sortOrder: Int)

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

@Dao
internal interface CheckInDao {
    @Query("SELECT * FROM duji_check_in_items ORDER BY pinned DESC, sortOrder IS NULL, sortOrder, id")
    fun observeItems(): Flow<List<CheckInItem>>

    @Query("SELECT * FROM duji_check_in_items WHERE id = :id")
    suspend fun get(id: Long): CheckInItem?

    @Query("""
        SELECT COUNT(*) FROM duji_check_in_items AS item
        WHERE NOT EXISTS (
            SELECT 1 FROM duji_check_in_days WHERE itemId = item.id AND epochDay = :epochDay
        )
    """)
    suspend fun pendingCount(epochDay: Long): Int

    @Query("UPDATE duji_check_in_items SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean): Int

    @Update(entity = CheckInItem::class)
    suspend fun updateOrder(positions: List<CheckInPosition>)

    @Query("SELECT epochDay FROM duji_check_in_days WHERE itemId = :itemId ORDER BY epochDay")
    fun observeDays(itemId: Long): Flow<List<Long>>

    @Insert
    suspend fun insert(item: CheckInItem): Long

    @Query("UPDATE duji_check_in_items SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String): Int

    @Query("DELETE FROM duji_check_in_items WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun record(record: CheckInRecord): Long
}
