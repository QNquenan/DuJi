package com.quenan.duji.ui

import android.os.SystemClock
import androidx.compose.runtime.saveable.listSaver
import com.quenan.duji.R
import com.quenan.duji.data.settings.PomodoroSettings

internal enum class PomodoroMode(val title: Int, val start: Int) {
    FOCUS(R.string.pomodoro_focus, R.string.pomodoro_start_focus),
    SHORT_BREAK(R.string.pomodoro_short_break, R.string.pomodoro_start_short_break),
    LONG_BREAK(R.string.pomodoro_long_break, R.string.pomodoro_start_long_break);

    fun minutes(settings: PomodoroSettings) = when (this) {
        FOCUS -> settings.focusMinutes
        SHORT_BREAK -> settings.shortBreakMinutes
        LONG_BREAK -> settings.longBreakMinutes
    }

    fun withMinutes(settings: PomodoroSettings, minutes: Int) = when (this) {
        FOCUS -> settings.copy(focusMinutes = minutes)
        SHORT_BREAK -> settings.copy(shortBreakMinutes = minutes)
        LONG_BREAK -> settings.copy(longBreakMinutes = minutes)
    }
}

internal data class PomodoroTimer(
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val completed: Int = 0,
    val deadline: Long = 0,
    val pausedMillis: Long = 0,
) {
    val running get() = deadline > 0
    val paused get() = pausedMillis > 0
    val active get() = running || paused
    val round get() = if (mode == PomodoroMode.FOCUS) completed + 1 else completed.coerceAtLeast(1)

    fun remainingMillis(duration: Long): Long = when {
        running -> (deadline - SystemClock.elapsedRealtime()).coerceIn(0L, duration)
        paused -> pausedMillis
        else -> duration
    }

    fun toggle(duration: Long): PomodoroTimer {
        if (running) {
            val left = remainingMillis(duration)
            return if (left == 0L) this else copy(deadline = 0, pausedMillis = left)
        }
        return copy(deadline = SystemClock.elapsedRealtime() + remainingMillis(duration), pausedMillis = 0)
    }

    fun withRoundLimit(rounds: Int): PomodoroTimer {
        val limit = if (mode == PomodoroMode.FOCUS) rounds - 1 else rounds
        return if (completed > limit) copy(completed = limit) else this
    }

    fun reset(target: PomodoroMode, rounds: Int) = PomodoroTimer(
        mode = target,
        completed = if (target == PomodoroMode.FOCUS && completed >= rounds) 0 else completed,
    )

    fun finish(rounds: Int): PomodoroTimer {
        if (mode != PomodoroMode.FOCUS) return reset(PomodoroMode.FOCUS, rounds)
        val next = if (round >= rounds) PomodoroMode.LONG_BREAK else PomodoroMode.SHORT_BREAK
        return PomodoroTimer(next, completed = round.coerceAtMost(rounds))
    }

    companion object {
        val Saver = listSaver<PomodoroTimer, Any>(
            save = { listOf(it.mode.name, it.completed, it.deadline, it.pausedMillis) },
            restore = { PomodoroTimer(PomodoroMode.valueOf(it[0] as String), it[1] as Int, it[2] as Long, it[3] as Long) },
        )
    }
}
