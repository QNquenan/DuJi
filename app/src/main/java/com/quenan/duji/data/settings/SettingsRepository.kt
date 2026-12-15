package com.quenan.duji.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quenan.duji.data.day.DaySort
import com.quenan.duji.data.day.DaySortDirection
import com.quenan.duji.data.day.DaySortField
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

internal enum class ThemeMode { SYSTEM, LIGHT, DARK }
internal enum class DayViewMode { LIST, CALENDAR }

internal data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val daySort: DaySort = DaySort(),
    val dayViewMode: DayViewMode = DayViewMode.LIST,
)

internal class SettingsRepository(context: Context) {
    private val store: DataStore<Preferences> = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { preferences ->
        AppSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == preferences[ThemeModeKey] }
                ?: AppSettings().themeMode,
            daySort = DaySort(
                field = DaySortField.entries.firstOrNull { it.name == preferences[DaySortFieldKey] }
                    ?: DaySort().field,
                direction = DaySortDirection.entries.firstOrNull { it.name == preferences[DaySortDirectionKey] }
                    ?: DaySort().direction,
            ),
            dayViewMode = DayViewMode.entries.firstOrNull { it.name == preferences[DayViewModeKey] }
                ?: DayViewMode.LIST,
        )
    }.distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[ThemeModeKey] = mode.name }
    }

    suspend fun setDaySortField(field: DaySortField) {
        store.edit { it[DaySortFieldKey] = field.name }
    }

    suspend fun setDaySortDirection(direction: DaySortDirection) {
        store.edit { it[DaySortDirectionKey] = direction.name }
    }

    suspend fun setDayViewMode(mode: DayViewMode) {
        store.edit { it[DayViewModeKey] = mode.name }
    }

    private companion object {
        val ThemeModeKey = stringPreferencesKey("theme_mode")
        val DaySortFieldKey = stringPreferencesKey("day_sort_field")
        val DaySortDirectionKey = stringPreferencesKey("day_sort_direction")
        val DayViewModeKey = stringPreferencesKey("day_view_mode")
    }
}
