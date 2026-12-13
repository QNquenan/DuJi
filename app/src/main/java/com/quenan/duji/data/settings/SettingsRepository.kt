package com.quenan.duji.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

internal enum class ThemeMode { SYSTEM, LIGHT, DARK }

internal data class AppSettings(val themeMode: ThemeMode = ThemeMode.LIGHT)

internal class SettingsRepository(context: Context) {
    private val store: DataStore<Preferences> = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { preferences ->
        AppSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == preferences[ThemeModeKey] }
                ?: AppSettings().themeMode,
        )
    }.distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[ThemeModeKey] = mode.name }
    }

    private companion object {
        val ThemeModeKey = stringPreferencesKey("theme_mode")
    }
}
