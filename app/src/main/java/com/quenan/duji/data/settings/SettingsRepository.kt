package com.quenan.duji.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

internal enum class ThemeMode { SYSTEM, LIGHT, DARK }
internal enum class DayViewMode { LIST, CALENDAR }
internal enum class HomePage { THOSE_DAYS, PEOPLE, CHECK_IN, POMODORO }

internal data class NotificationSettings(
    val enabled: Boolean = true,
    val live: Boolean = true,
    val checkIn: Boolean = false,
    val checkInMinutes: Int = 20 * 60,
) {
    val remindCheckIn get() = enabled && checkIn
}

internal data class PomodoroSettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val focusRounds: Int = 4,
    val keepScreenOn: Boolean = false,
) {
    companion object {
        val minuteRange = 1..90
        val roundRange = 1..99
    }
}

internal data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val daySort: DaySort = DaySort(),
    val dayViewMode: DayViewMode = DayViewMode.LIST,
    val monetEnabled: Boolean = false,
    val themeColor: Int? = null,
    val defaultHomePage: HomePage = HomePage.THOSE_DAYS,
    val predictiveBackEnabled: Boolean = true,
    val pomodoro: PomodoroSettings = PomodoroSettings(),
    val notifications: NotificationSettings = NotificationSettings(),
)

internal class SettingsRepository(context: Context, private val onPomodoroChanged: suspend () -> Unit) {
    private val store: DataStore<Preferences> = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { preferences ->
        val defaults = PomodoroSettings()
        fun minutes(key: Preferences.Key<Int>, default: Int) =
            preferences[key]?.coerceIn(PomodoroSettings.minuteRange) ?: default

        AppSettings(
            onboardingCompleted = preferences[OnboardingCompletedKey] ?: false,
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
            notifications = preferences.notificationSettings(),
            pomodoro = PomodoroSettings(
                focusMinutes = minutes(FocusMinutesKey, defaults.focusMinutes),
                shortBreakMinutes = minutes(ShortBreakMinutesKey, defaults.shortBreakMinutes),
                longBreakMinutes = minutes(LongBreakMinutesKey, defaults.longBreakMinutes),
                focusRounds = preferences[FocusRoundsKey]?.coerceIn(PomodoroSettings.roundRange) ?: defaults.focusRounds,
                keepScreenOn = preferences[KeepScreenOnKey] ?: defaults.keepScreenOn,
            ),
        )
    }.distinctUntilChanged()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        store.edit { it[OnboardingCompletedKey] = completed }
    }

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

    suspend fun setMonetEnabled(enabled: Boolean) {
        store.edit { it[MonetEnabledKey] = enabled }
    }

    suspend fun setThemeColor(color: Int?) {
        store.edit {
            if (color == null) it.remove(ThemeColorKey) else it[ThemeColorKey] = color
            it[MonetEnabledKey] = false
        }
    }

    suspend fun setDefaultHomePage(page: HomePage) {
        store.edit { it[DefaultHomePageKey] = page.name }
    }

    suspend fun setPredictiveBackEnabled(enabled: Boolean) {
        store.edit { it[PredictiveBackEnabledKey] = enabled }
    }

    private fun Preferences.notificationSettings(): NotificationSettings {
        val defaults = NotificationSettings()
        return NotificationSettings(
            enabled = this[NotificationsKey] ?: defaults.enabled,
            live = this[LiveNotificationsKey] ?: defaults.live,
            checkIn = this[CheckInReminderKey] ?: defaults.checkIn,
            checkInMinutes = this[CheckInMinutesKey]?.takeIf { it in 0..1439 } ?: defaults.checkInMinutes,
        )
    }

    suspend fun updateNotifications(change: (NotificationSettings) -> NotificationSettings) {
        store.edit {
            val next = change(it.notificationSettings())
            it[NotificationsKey] = next.enabled
            it[LiveNotificationsKey] = next.live
            it[CheckInReminderKey] = next.checkIn
            it[CheckInMinutesKey] = next.checkInMinutes
        }
    }

    suspend fun setPomodoroSettings(settings: PomodoroSettings) {
        store.edit {
            it[FocusMinutesKey] = settings.focusMinutes
            it[ShortBreakMinutesKey] = settings.shortBreakMinutes
            it[LongBreakMinutesKey] = settings.longBreakMinutes
            it[FocusRoundsKey] = settings.focusRounds.coerceIn(PomodoroSettings.roundRange)
            it[KeepScreenOnKey] = settings.keepScreenOn
        }
        onPomodoroChanged()
    }

    private companion object {
        val OnboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
        val ThemeModeKey = stringPreferencesKey("theme_mode")
        val DaySortFieldKey = stringPreferencesKey("day_sort_field")
        val DaySortDirectionKey = stringPreferencesKey("day_sort_direction")
        val DayViewModeKey = stringPreferencesKey("day_view_mode")
        val MonetEnabledKey = booleanPreferencesKey("monet_enabled")
        val ThemeColorKey = intPreferencesKey("theme_color")
        val DefaultHomePageKey = stringPreferencesKey("default_home_page")
        val PredictiveBackEnabledKey = booleanPreferencesKey("predictive_back_enabled")
        val FocusMinutesKey = intPreferencesKey("pomodoro_focus_minutes")
        val ShortBreakMinutesKey = intPreferencesKey("pomodoro_short_break_minutes")
        val LongBreakMinutesKey = intPreferencesKey("pomodoro_long_break_minutes")
        val FocusRoundsKey = intPreferencesKey("pomodoro_focus_rounds")
        val KeepScreenOnKey = booleanPreferencesKey("pomodoro_keep_screen_on")
        val NotificationsKey = booleanPreferencesKey("notifications_enabled")
        val LiveNotificationsKey = booleanPreferencesKey("notifications_live")
        val CheckInReminderKey = booleanPreferencesKey("check_in_reminder")
        val CheckInMinutesKey = intPreferencesKey("check_in_reminder_minutes")
    }
}
