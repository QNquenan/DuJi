package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quenan.duji.data.AppContainer

@Composable
internal fun DujiApp(container: AppContainer, onOpenSettings: () -> Unit) {
    val factory = remember(container) {
        viewModelFactory { initializer { DayViewModel(container.days, container.dayTime, container.settings) } }
    }
    val viewModel: DayViewModel = viewModel(factory = factory)
    DujiTheme(container.settings) {
        MainPage(onOpenSettings = onOpenSettings, viewModel = viewModel)
    }
}
