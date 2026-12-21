package com.quenan.duji.data.people

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PersonDao {
    @Query("SELECT * FROM people ORDER BY name COLLATE LOCALIZED ASC, id DESC")
    fun observeAll(): Flow<List<Person>>

    @Query("SELECT * FROM people WHERE id = :id")
    fun observe(id: Long): Flow<Person?>

    @Insert
    suspend fun insert(person: Person): Long
}
