package com.quenan.duji.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.CancellationException

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

internal enum class ThemeMode { SYSTEM, LIGHT, DARK }
internal enum class DayViewMode { LIST, CALENDAR }
internal enum class HomePage { THOSE_DAYS, PEOPLE, CHECK_IN, POMODORO }

internal data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val daySort: DaySort = DaySort(),
    val dayViewMode: DayViewMode = DayViewMode.LIST,
    val monetEnabled: Boolean = false,
    val themeColor: Int? = null,
    val defaultHomePage: HomePage = HomePage.THOSE_DAYS,
    val predictiveBackEnabled: Boolean = true,
)

internal class SettingsRepository(context: Context) {
    private val store: DataStore<Preferences> = context.applicationContext.settingsDataStore
    private val _writeResults = Channel<Boolean>(Channel.UNLIMITED)
    val writeResults = _writeResults.receiveAsFlow()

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
            monetEnabled = preferences[MonetEnabledKey] ?: false,
            themeColor = preferences[ThemeColorKey],
            defaultHomePage = HomePage.entries.firstOrNull { it.name == preferences[DefaultHomePageKey] }
                ?: HomePage.THOSE_DAYS,
            predictiveBackEnabled = preferences[PredictiveBackEnabledKey] ?: true,
        )
    }.distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        update { it[ThemeModeKey] = mode.name }
    }

    suspend fun setDaySortField(field: DaySortField) {
        update { it[DaySortFieldKey] = field.name }
    }

    suspend fun setDaySortDirection(direction: DaySortDirection) {
        update { it[DaySortDirectionKey] = direction.name }
    }

    suspend fun setDayViewMode(mode: DayViewMode) {
        update { it[DayViewModeKey] = mode.name }
    }

    suspend fun setMonetEnabled(enabled: Boolean) {
        update { it[MonetEnabledKey] = enabled }
    }

    suspend fun setThemeColor(color: Int?) {
        update {
            if (color == null) it.remove(ThemeColorKey) else it[ThemeColorKey] = color
            it[MonetEnabledKey] = false
        }
    }

    suspend fun setDefaultHomePage(page: HomePage) {
        update { it[DefaultHomePageKey] = page.name }
    }

    suspend fun setPredictiveBackEnabled(enabled: Boolean) {
        update { it[PredictiveBackEnabledKey] = enabled }
    }

    private suspend fun update(transform: (MutablePreferences) -> Unit) {
        try {
            var changed = false
            store.edit {
                val previous = it.asMap().toMap()
                transform(it)
                changed = previous != it.asMap()
            }
            if (changed) _writeResults.send(true)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _writeResults.send(false)
        }
    }

    private companion object {
        val ThemeModeKey = stringPreferencesKey("theme_mode")
        val DaySortFieldKey = stringPreferencesKey("day_sort_field")
        val DaySortDirectionKey = stringPreferencesKey("day_sort_direction")
        val DayViewModeKey = stringPreferencesKey("day_view_mode")
        val MonetEnabledKey = booleanPreferencesKey("monet_enabled")
        val ThemeColorKey = intPreferencesKey("theme_color")
        val DefaultHomePageKey = stringPreferencesKey("default_home_page")
        val PredictiveBackEnabledKey = booleanPreferencesKey("predictive_back_enabled")
    }
}
