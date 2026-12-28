package com.quenan.duji

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quenan.duji.ui.DujiApp

class MainActivity : ComponentActivity() {
    private var openPomodoro by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openPomodoro = savedInstanceState?.getBoolean(OPEN_POMODORO) ?: (intent.action == OPEN_POMODORO)
        enableEdgeToEdge()
        setContent {
            DujiApp(
                container = (application as DujiApplication).container,
                openPomodoro = openPomodoro,
                onPomodoroOpened = { openPomodoro = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == OPEN_POMODORO) openPomodoro = true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(OPEN_POMODORO, openPomodoro)
        super.onSaveInstanceState(outState)
    }

    internal companion object {
        const val OPEN_POMODORO = "com.quenan.duji.OPEN_POMODORO"
    }
}
