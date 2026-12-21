package com.quenan.duji.data.people

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PersonDao {
    @Query("SELECT * FROM people ORDER BY name COLLATE LOCALIZED ASC, id DESC")
    fun observeAll(): Flow<List<Person>>

    @Insert
    suspend fun insert(person: Person): Long
}
