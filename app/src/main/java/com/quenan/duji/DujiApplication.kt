package com.quenan.duji

import android.app.Application
import com.quenan.duji.data.AppContainer
import com.quenan.duji.ui.PomodoroController

class DujiApplication : Application() {
    internal val container by lazy { AppContainer(this) }
    internal val pomodoro by lazy { PomodoroController(this, container.settings, container.pomodoroStats) }
}
