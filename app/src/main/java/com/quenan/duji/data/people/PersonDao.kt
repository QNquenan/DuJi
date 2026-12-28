package com.quenan.duji.data.people

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PersonDao {
    @Query("SELECT * FROM people ORDER BY name COLLATE LOCALIZED ASC, id DESC")
    fun observeAll(): Flow<List<Person>>

    @Query("SELECT * FROM people WHERE id = :id")
    fun observe(id: Long): Flow<Person?>

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun get(id: Long): Person?

    @Insert
    suspend fun insert(person: Person): Long

    @Update
    suspend fun update(person: Person): Int

    @Query("UPDATE people SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean): Int

    @Query("DELETE FROM people WHERE id = :id")
    suspend fun delete(id: Long): Int
}
