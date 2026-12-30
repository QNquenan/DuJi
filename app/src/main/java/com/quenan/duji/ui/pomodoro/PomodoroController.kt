package com.quenan.duji.ui

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quenan.duji.data.pomodoro.PomodoroStatsRepository
import com.quenan.duji.data.settings.SettingsRepository
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Context.timerStore by preferencesDataStore(name = "pomodoro_timer")
private val ModeKey = stringPreferencesKey("mode")
private val CompletedKey = intPreferencesKey("completed")
private val DeadlineKey = longPreferencesKey("deadline")
private val PausedKey = longPreferencesKey("paused")
private val BootKey = intPreferencesKey("boot")
private val RevisionKey = stringPreferencesKey("revision")
private val PostedKey = stringPreferencesKey("posted")

internal class PomodoroController(
    context: Context,
    private val settings: SettingsRepository,
    private val stats: PomodoroStatsRepository,
) {
    val notification = PomodoroNotification(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutex = Mutex()
    private val store = context.timerStore
    private val current = MutableStateFlow<PomodoroTimer?>(null)
    val timer = current.asStateFlow()
    private var boot = 0
    private var revision = ""
    private var posted = ""

    init {
        scope.launch {
            mutex.withLock {
                boot = withContext(Dispatchers.IO) {
                    Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
                }
                val saved = try {
                    store.data.first()
                } catch (_: IOException) {
                    emptyPreferences()
                }
                val mode = PomodoroMode.entries.firstOrNull { it.name == saved[ModeKey] }
                if (mode != null && boot == saved[BootKey]) {
                    revision = saved[RevisionKey].orEmpty()
                    posted = saved[PostedKey].orEmpty()
                    current.value = PomodoroTimer(
                        mode, saved[CompletedKey] ?: 0, saved[DeadlineKey] ?: 0L, saved[PausedKey] ?: 0L,
                    )
                } else {
                    current.value = notification.restore() ?: PomodoroTimer()
                }
            }
        }
    }

    fun update(expected: PomodoroTimer, next: PomodoroTimer, rounds: Int) {
        scope.launch {
            mutex.withLock {
                if (current.value == expected) applyTimer(next, rounds)
            }
        }
    }

    fun refresh(rounds: Int) {
        scope.launch {
            mutex.withLock {
                val state = current.value ?: return@withLock
                if (state.active) applyTimer(state.withRoundLimit(rounds), rounds)
            }
        }
    }

    fun handle(action: PomodoroCommand, identifier: String, onFinished: () -> Unit) {
        val tappedAt = SystemClock.elapsedRealtime()
        scope.launch {
            try {
                mutex.withLock {
                    val state = current.value ?: return@withLock
                    if (!state.active || identifier != revision) return@withLock
                    if (action == PomodoroCommand.PAUSE && !state.running) return@withLock
                    if (action == PomodoroCommand.RESUME && !state.paused) return@withLock
                    val app = settings.settings.first()
                    if (!app.onboardingCompleted) return@withLock
                    val preferences = app.pomodoro
                    val rounds = preferences.focusRounds
                    val next = when {
                        state.running && state.deadline <= tappedAt -> state.finish(rounds)
                        action == PomodoroCommand.STOP -> state.reset(state.mode, rounds)
                        else -> state.toggle(state.mode.minutes(preferences) * 60_000L, tappedAt)
                    }
                    applyTimer(next, rounds)
                }
            } finally {
                onFinished()
            }
        }
    }

    private suspend fun applyTimer(next: PomodoroTimer, rounds: Int) {
        val previous = current.value
        val completedFocus = previous?.mode == PomodoroMode.FOCUS &&
            previous.active && next.mode != PomodoroMode.FOCUS && next.completed > previous.completed
        if (next != previous || next.active && revision.isEmpty()) {
            revision = when {
                !next.active -> ""
                previous != null && next.deadline == previous.deadline &&
                    next.pausedMillis == previous.pausedMillis && revision.isNotEmpty() -> revision
                else -> UUID.randomUUID().toString()
            }
            current.value = next
            try {
                store.edit {
                    it[BootKey] = boot
                    it[ModeKey] = next.mode.name
                    it[CompletedKey] = next.completed
                    it[DeadlineKey] = next.deadline
                    it[PausedKey] = next.pausedMillis
                    it[RevisionKey] = revision
                }
            } catch (_: IOException) {
                // 存储不可用时仍允许在当前进程控制计时。
            }
        }
        if (completedFocus) {
            try {
                stats.recordFocus(settings.settings.first().pomodoro.focusMinutes)
            } catch (_: IOException) {
                // 统计存储不可用时仍允许计时正常完成。
            }
        }
        if (!next.active) {
            if (previous?.active == true) notification.cancel()
            return
        }
        val app = settings.settings.first()
        val preferences = app.notifications
        val shown = if (app.onboardingCompleted && preferences.enabled) {
            notification.show(next, rounds, revision, updateOnly = posted == revision, live = preferences.live)
        } else {
            notification.cancel()
            false
        }
        val published = if (shown) revision else ""
        if (published != posted) {
            posted = published
            try {
                store.edit { it[PostedKey] = posted }
            } catch (_: IOException) {
                // 发布记录只用于防止重新显示已划掉的通知。
            }
        }
    }
}
