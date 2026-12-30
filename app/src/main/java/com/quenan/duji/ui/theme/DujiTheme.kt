package com.quenan.duji.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.LocalActivity
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.DujiApplication
import com.quenan.duji.data.settings.ThemeMode
import com.quenan.duji.data.settings.AppSettings
import com.quenan.duji.widget.WidgetPalette
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

internal val LocalAppSettings = compositionLocalOf { AppSettings() }
internal val LocalSystemBarAppearance = compositionLocalOf<(Boolean?) -> Unit> { {} }

@Composable
internal fun DujiTheme(viewModel: SettingsViewModel, systemBarAppearance: Boolean?, content: @Composable () -> Unit) {
    val loadedSettings by viewModel.settings.collectAsStateWithLifecycle()
    DujiTheme(loadedSettings ?: return, systemBarAppearance, content)
}

@Composable
internal fun DujiTheme(settings: AppSettings, systemBarAppearance: Boolean?, content: @Composable () -> Unit) {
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
    val lightSystemBars = systemBarAppearance ?: !dark
    SideEffect {
        activity?.let {
            WindowInsetsControllerCompat(it.window, it.window.decorView).apply {
                isAppearanceLightStatusBars = lightSystemBars
                isAppearanceLightNavigationBars = lightSystemBars
            }
        }
    }
    CompositionLocalProvider(LocalAppSettings provides settings) {
        AppBackNavigation(settings.predictiveBackEnabled) {
            MiuixTheme(controller = controller) {
                val app = LocalContext.current.applicationContext as DujiApplication
                val palette = WidgetPalette(MiuixTheme.colorScheme)
                LaunchedEffect(app, palette, settings.onboardingCompleted) {
                    app.container.widgets.updateAppearance(palette, settings.onboardingCompleted)
                }
                content()
            }
        }
    }
}
