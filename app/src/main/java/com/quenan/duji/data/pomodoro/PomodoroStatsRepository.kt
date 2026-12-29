package com.quenan.duji.data.pomodoro

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.pomodoroStatsDataStore by preferencesDataStore(name = "pomodoro_stats")

internal data class PomodoroFocusDay(
    val epochDay: Long,
    val minutes: Int,
    val rounds: Int,
)

internal class PomodoroStatsRepository(context: Context) {
    private val store: DataStore<Preferences> = context.applicationContext.pomodoroStatsDataStore

    val history: Flow<List<PomodoroFocusDay>> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { decode(it[HistoryKey]) }
        .distinctUntilChanged()

    suspend fun snapshot(): List<PomodoroFocusDay> = decode(store.data.first()[HistoryKey])

    suspend fun importMissing(days: List<PomodoroFocusDay>): Int {
        if (days.isEmpty()) return 0
        var added = 0
        store.edit { preferences ->
            val current = decode(preferences[HistoryKey])
            val existing = current.mapTo(mutableSetOf()) { it.epochDay }
            val missing = days.filter { existing.add(it.epochDay) }
            added = missing.size
            if (added > 0) {
                preferences[HistoryKey] = (current + missing).sortedBy { it.epochDay }
                    .joinToString(separator = ",", transform = ::encode)
            }
        }
        return added
    }

    suspend fun recordFocus(minutes: Int) {
        if (minutes <= 0) return
        val today = LocalDate.now().toEpochDay()
        store.edit { preferences ->
            val current = decode(preferences[HistoryKey]).associateBy { it.epochDay }.toMutableMap()
            val previous = current[today]
            current[today] = PomodoroFocusDay(
                epochDay = today,
                minutes = (previous?.minutes ?: 0) + minutes,
                rounds = (previous?.rounds ?: 0) + 1,
            )
            preferences[HistoryKey] = current.values
                .filter { it.epochDay >= today - HistoryDays + 1 }
                .sortedBy { it.epochDay }
                .joinToString(separator = ",", transform = ::encode)
        }
    }

    private companion object {
        const val HistoryDays = 365L
        val HistoryKey = stringPreferencesKey("focus_history")

        fun encode(day: PomodoroFocusDay): String = "${day.epochDay}:${day.minutes}:${day.rounds}"

        fun decode(value: String?): List<PomodoroFocusDay> = value.orEmpty()
            .split(',')
            .mapNotNull { token ->
                val parts = token.split(':')
                if (parts.size != 3) return@mapNotNull null
                val epochDay = parts[0].toLongOrNull() ?: return@mapNotNull null
                val minutes = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
                val rounds = parts[2].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
                PomodoroFocusDay(epochDay, minutes, rounds)
            }
            .sortedBy { it.epochDay }
    }
}
