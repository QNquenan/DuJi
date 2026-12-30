package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.data.settings.SettingsRepository
import com.quenan.duji.data.settings.ThemeMode
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.data.settings.NotificationSettings
import com.quenan.duji.data.settings.PomodoroSettings
import java.io.IOException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

internal class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    val settings = repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun setOnboardingCompleted(completed: Boolean): Boolean = try {
        repository.setOnboardingCompleted(completed)
        true
    } catch (_: IOException) {
        false
    }

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { repository.setThemeMode(mode) } }
    fun setMonetEnabled(enabled: Boolean) { viewModelScope.launch { repository.setMonetEnabled(enabled) } }
    fun setThemeColor(color: Int?) { viewModelScope.launch { repository.setThemeColor(color) } }
    fun setDefaultHomePage(page: HomePage) { viewModelScope.launch { repository.setDefaultHomePage(page) } }
    fun setPredictiveBackEnabled(enabled: Boolean) { viewModelScope.launch { repository.setPredictiveBackEnabled(enabled) } }
    fun setPomodoroSettings(settings: PomodoroSettings) { viewModelScope.launch { repository.setPomodoroSettings(settings) } }
    fun updateNotifications(change: (NotificationSettings) -> NotificationSettings) {
        viewModelScope.launch { repository.updateNotifications(change) }
    }
}
