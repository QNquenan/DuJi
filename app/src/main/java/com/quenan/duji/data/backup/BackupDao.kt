package com.quenan.duji.data.backup

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.data.checkin.CheckInRecord
import com.quenan.duji.data.day.DayEvent
import com.quenan.duji.data.people.Person
import kotlinx.coroutines.flow.Flow

internal data class RecordCounts(
    val days: Int,
    val people: Int,
    val items: Int,
    val records: Int,
    val images: Int,
)

internal data class BackupSummary(val counts: RecordCounts, val focusDays: Int) {
    val empty get() = counts.days == 0 && counts.people == 0 && counts.items == 0 && focusDays == 0
}

internal data class BackupIdentity(val id: Long, val createdAt: Long, val name: String)

@Dao
internal interface BackupDao {
    @Query("""
        SELECT (SELECT COUNT(*) FROM day_events) AS days,
               (SELECT COUNT(*) FROM people) AS people,
               (SELECT COUNT(*) FROM duji_check_in_items) AS items,
               (SELECT COUNT(*) FROM duji_check_in_days) AS records,
               (SELECT COUNT(backgroundPath) FROM day_events) + (SELECT COUNT(avatarPath) FROM people) AS images
    """)
    fun observeCounts(): Flow<RecordCounts>

    @Query("SELECT * FROM day_events ORDER BY id")
    suspend fun days(): List<DayEvent>

    @Query("SELECT * FROM people ORDER BY id")
    suspend fun people(): List<Person>

    @Query("SELECT * FROM duji_check_in_items ORDER BY id")
    suspend fun items(): List<CheckInItem>

    @Query("SELECT * FROM duji_check_in_days ORDER BY itemId, epochDay")
    suspend fun records(): List<CheckInRecord>

    @Query("SELECT id, createdAt, name FROM day_events ORDER BY id")
    suspend fun dayIdentities(): List<BackupIdentity>

    @Query("SELECT id, createdAt, name FROM people ORDER BY id")
    suspend fun personIdentities(): List<BackupIdentity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRecords(records: List<CheckInRecord>): List<Long>
}
