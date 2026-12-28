package com.quenan.duji.data

import android.content.Context
import com.quenan.duji.data.checkin.CheckInRepository
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.day.DayTimeSource
import com.quenan.duji.data.files.PrivateFileStore
import com.quenan.duji.data.files.DayBackgroundStore
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.data.settings.SettingsRepository
import com.quenan.duji.data.people.PersonRepository
import com.quenan.duji.data.pomodoro.PomodoroStatsRepository
import com.quenan.duji.notification.CheckInReminders

internal class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy { DujiDatabase.create(appContext) }
    val days by lazy { DayRepository(database.dayDao()) }
    val people by lazy { PersonRepository(database, days, personAvatars) }
    val checkIns by lazy { CheckInRepository(database.checkInDao()) }
    val dayTime by lazy { DayTimeSource(appContext) }
    val settings by lazy { SettingsRepository(appContext) }
    val reminders by lazy { CheckInReminders(appContext, this) }
    val pomodoroStats by lazy { PomodoroStatsRepository(appContext) }
    val files by lazy { PrivateFileStore(appContext) }
    val dayBackgrounds by lazy { DayBackgroundStore(appContext, files) }
    val personAvatars by lazy { PersonAvatarStore(appContext, files) }
}
