package com.quenan.duji.data

import android.content.Context
import androidx.room.Database
import androidx.room.AutoMigration
import androidx.room.DeleteColumn
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase
import com.quenan.duji.data.backup.BackupDao
import com.quenan.duji.data.checkin.CheckInDao
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.data.checkin.CheckInRecord
import com.quenan.duji.data.day.DayDao
import com.quenan.duji.data.day.DayEvent
import com.quenan.duji.data.people.Person
import com.quenan.duji.data.people.PersonDao

@Database(
    entities = [DayEvent::class, Person::class, CheckInItem::class, CheckInRecord::class],
    version = 20, exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 5, to = 6), AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9, spec = DujiDatabase.RemoveCardOpacity::class),
        AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11, spec = DujiDatabase.SplitCardTint::class),
        AutoMigration(from = 11, to = 12),
        AutoMigration(from = 16, to = 17),
        AutoMigration(from = 17, to = 18),
        AutoMigration(from = 18, to = 19),
        AutoMigration(from = 19, to = 20),
    ],
)
internal abstract class DujiDatabase : RoomDatabase() {
    abstract fun dayDao(): DayDao
    abstract fun personDao(): PersonDao
    abstract fun checkInDao(): CheckInDao
    abstract fun backupDao(): BackupDao

    @DeleteColumn(tableName = "day_events", columnName = "appearance_opacity")
    class RemoveCardOpacity : AutoMigrationSpec

    @DeleteColumn(tableName = "day_events", columnName = "appearance_tint")
    class SplitCardTint : AutoMigrationSpec

    companion object {
        private val migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `day_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nextOccurrenceEpochDay` INTEGER NOT NULL,
                        `calculatedForEpochDay` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `targetEpochDay` INTEGER NOT NULL,
                        `isLunar` INTEGER NOT NULL,
                        `repeatRule` TEXT NOT NULL,
                        `customCycleDays` INTEGER,
                        `pinned` INTEGER NOT NULL,
                        `hideYear` INTEGER NOT NULL,
                        `emoji` TEXT,
                        `includeStartDay` INTEGER NOT NULL,
                        `reminderLeadDays` INTEGER NOT NULL,
                        `reminderMinutes` INTEGER NOT NULL,
                        `preciseTime` INTEGER NOT NULL,
                        `color` INTEGER,
                        `lunar_year` INTEGER,
                        `lunar_month` INTEGER,
                        `lunar_leap` INTEGER,
                        `lunar_day` INTEGER
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS `index_day_events_pinned_nextOccurrenceEpochDay_id`
                    ON `day_events` (`pinned` DESC, `nextOccurrenceEpochDay` ASC, `id` DESC)
                """.trimIndent())
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS `index_day_events_nextOccurrenceEpochDay`
                    ON `day_events` (`nextOccurrenceEpochDay`)
                """.trimIndent())
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS `index_day_events_calculatedForEpochDay`
                    ON `day_events` (`calculatedForEpochDay`)
                """.trimIndent())
            }
        }

        private val migration2To3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_events ADD COLUMN backgroundPath TEXT")
                db.execSQL("ALTER TABLE day_events ADD COLUMN backgroundScale REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE day_events ADD COLUMN backgroundOffsetX REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE day_events ADD COLUMN backgroundOffsetY REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val migration3To4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_events ADD COLUMN backgroundBrightness REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE day_events ADD COLUMN backgroundBlur INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val migration4To5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_events ADD COLUMN appearance_theme INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE day_events ADD COLUMN appearance_tint REAL NOT NULL DEFAULT 0.12")
                db.execSQL("ALTER TABLE day_events ADD COLUMN appearance_opacity REAL NOT NULL DEFAULT 0.34")
                db.execSQL("ALTER TABLE day_events ADD COLUMN appearance_blur REAL NOT NULL DEFAULT 12.0")
                db.execSQL("ALTER TABLE day_events ADD COLUMN appearance_refraction INTEGER NOT NULL DEFAULT 2")
                db.execSQL("ALTER TABLE day_events ADD COLUMN appearance_edge INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE day_events ADD COLUMN appearance_rim INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val migration6To7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_events RENAME COLUMN appearance_cardTheme TO appearance_cardTextColor")
                db.execSQL("""
                    UPDATE day_events SET appearance_tint = 0.0,
                        appearance_cardTextColor = CASE appearance_cardTextColor
                            WHEN 1 THEN 2 WHEN 2 THEN 1 ELSE 0 END
                """.trimIndent())
            }
        }

        private val migration12To13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `people` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `gender` INTEGER NOT NULL,
                        `phone` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `appellation` TEXT NOT NULL,
                        `website` TEXT NOT NULL,
                        `birthdayEpochDay` INTEGER,
                        `birthdayLunar` INTEGER NOT NULL,
                        `birthdayHideYear` INTEGER NOT NULL,
                        `relationship` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `favoriteFoods` TEXT NOT NULL,
                        `dietaryRestrictions` TEXT NOT NULL,
                        `hobbies` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_people_name` ON `people` (`name`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_people_createdAt` ON `people` (`createdAt`)")
            }
        }

        private val migration13To14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE people ADD COLUMN linkedBirthdayId INTEGER")
            }
        }

        private val migration14To15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE people ADD COLUMN color INTEGER")
            }
        }

        private val migration15To16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE people ADD COLUMN avatarPath TEXT")
            }
        }

        fun create(context: Context): DujiDatabase =
            Room.databaseBuilder(context.applicationContext, DujiDatabase::class.java, "duji.db")
                .addMigrations(
                    migration1To2, migration2To3, migration3To4, migration4To5, migration6To7,
                    migration12To13, migration13To14, migration14To15, migration15To16,
                )
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .build()
    }
}
