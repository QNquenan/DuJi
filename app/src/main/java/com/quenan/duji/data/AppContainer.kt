package com.quenan.duji.data

import android.content.Context
import com.quenan.duji.data.backup.BackupRepository
import com.quenan.duji.data.checkin.CheckInRepository
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.day.DayTimeSource
import com.quenan.duji.data.files.PrivateFileStore
import com.quenan.duji.data.files.DayBackgroundStore
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.data.settings.SettingsRepository
import com.quenan.duji.data.update.UpdateRepository
import com.quenan.duji.data.people.PersonRepository
import com.quenan.duji.data.pomodoro.PomodoroStatsRepository
import com.quenan.duji.notification.CheckInReminders
import com.quenan.duji.widget.DujiWidgets

internal class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy { DujiDatabase.create(appContext) }
    val widgets: DujiWidgets by lazy { DujiWidgets(appContext, this) }
    val days by lazy { DayRepository(database.dayDao(), widgets::dayChanged) }
    val people by lazy { PersonRepository(database, days, personAvatars, widgets::personChanged) }
    val checkIns by lazy { CheckInRepository(database.checkInDao(), widgets::checkInChanged) }
    val dayTime by lazy { DayTimeSource(appContext) }
    val settings by lazy { SettingsRepository(appContext, widgets::pomodoroChanged) }
    val updates by lazy { UpdateRepository(appContext) }
    val reminders by lazy { CheckInReminders(appContext, this) }
    val pomodoroStats by lazy { PomodoroStatsRepository(appContext) }
    val files by lazy { PrivateFileStore(appContext) }
    val dayBackgrounds by lazy { DayBackgroundStore(appContext, files) }
    val personAvatars by lazy { PersonAvatarStore(appContext, files) }
    val backups by lazy { BackupRepository(appContext, database, days, files, pomodoroStats, widgets::dataImported) }
}
