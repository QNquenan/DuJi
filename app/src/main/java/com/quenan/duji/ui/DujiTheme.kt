package com.quenan.duji.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.LocalActivity
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quenan.duji.data.settings.SettingsRepository
import com.quenan.duji.data.settings.ThemeMode
import com.quenan.duji.data.settings.AppSettings
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

internal val LocalAppSettings = compositionLocalOf { AppSettings() }

@Composable
internal fun DujiTheme(repository: SettingsRepository, content: @Composable () -> Unit) {
    val factory = remember(repository) { viewModelFactory { initializer { SettingsViewModel(repository) } } }
    val viewModel: SettingsViewModel = viewModel(factory = factory)
    val loadedSettings by viewModel.settings.collectAsStateWithLifecycle()
    val settings = loadedSettings ?: return
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val dynamic = settings.monetEnabled || settings.themeColor != null
    val controller = remember(dark, settings.monetEnabled, settings.themeColor) {
        ThemeController(
            colorSchemeMode = when {
                dynamic && dark -> ColorSchemeMode.MonetDark
                dynamic -> ColorSchemeMode.MonetLight
                dark -> ColorSchemeMode.Dark
                else -> ColorSchemeMode.Light
            },
            keyColor = if (settings.monetEnabled) null else settings.themeColor?.let(::Color),
        )
    }
    val activity = LocalActivity.current
    SideEffect {
        activity?.let {
            WindowInsetsControllerCompat(it.window, it.window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalAppSettings provides settings) {
        AppBackNavigation(settings.predictiveBackEnabled) {
            MiuixTheme(controller = controller, content = content)
        }
    }
}
