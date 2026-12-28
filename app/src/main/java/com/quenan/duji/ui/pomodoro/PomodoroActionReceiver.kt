package com.quenan.duji.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.quenan.duji.DujiApplication
import com.quenan.duji.R

internal enum class PomodoroCommand(val label: Int) {
    PAUSE(R.string.pomodoro_pause),
    RESUME(R.string.pomodoro_resume),
    STOP(R.string.pomodoro_stop);

    val action get() = "com.quenan.duji.pomodoro.$name"
}

class PomodoroActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val command = PomodoroCommand.entries.firstOrNull { it.action == intent.action } ?: return
        val identifier = intent.identifier?.takeIf { it.isNotEmpty() } ?: return
        val controller = (context.applicationContext as DujiApplication).pomodoro
        val result = goAsync()
        controller.handle(command, identifier, result::finish)
    }
}
