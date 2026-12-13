package com.quenan.duji.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.quenan.duji.data.day.DayDao
import com.quenan.duji.data.day.DayEvent

@Database(entities = [DayEvent::class], version = 1, exportSchema = true)
internal abstract class DujiDatabase : RoomDatabase() {
    abstract fun dayDao(): DayDao

    companion object {
        fun create(context: Context): DujiDatabase =
            Room.databaseBuilder(context.applicationContext, DujiDatabase::class.java, "duji.db")
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .build()
    }
}
