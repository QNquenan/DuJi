package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.data.settings.SettingsRepository
import com.quenan.duji.data.settings.ThemeMode
import com.quenan.duji.data.settings.HomePage
import kotlinx.coroutines.launch

internal class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    val settings = repository.settingsState

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { repository.setThemeMode(mode) } }
    fun setMonetEnabled(enabled: Boolean) { viewModelScope.launch { repository.setMonetEnabled(enabled) } }
    fun setThemeColor(color: Int?) { viewModelScope.launch { repository.setThemeColor(color) } }
    fun setDefaultHomePage(page: HomePage) { viewModelScope.launch { repository.setDefaultHomePage(page) } }
    fun setPredictiveBackEnabled(enabled: Boolean) { viewModelScope.launch { repository.setPredictiveBackEnabled(enabled) } }
}
