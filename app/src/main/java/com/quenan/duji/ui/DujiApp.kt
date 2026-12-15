package com.quenan.duji.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quenan.duji.R
import com.quenan.duji.data.AppContainer
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState

@Composable
internal fun DujiApp(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenDay: (Long) -> Unit,
    deletedEventCount: Int,
) {
    val factory = remember(container) {
        viewModelFactory {
            initializer { DayViewModel(container.days, container.dayTime, container.settings, container.dayBackgrounds) }
        }
    }
    val viewModel: DayViewModel = viewModel(factory = factory)
    DujiTheme(container.settings) {
        val snackbar = remember { SnackbarHostState() }
        val deletedMessage = stringResource(R.string.event_deleted)
        LaunchedEffect(deletedEventCount) {
            if (deletedEventCount > 0) snackbar.showSnackbar(deletedMessage)
        }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0),
            snackbarHost = {
                SnackbarHost(
                    state = snackbar,
                    modifier = Modifier.padding(UiSpacing.pageHorizontal).navigationBarsPadding(),
                )
            },
        ) {
            MainPage(onOpenSettings = onOpenSettings, viewModel = viewModel, onOpenDay = onOpenDay)
        }
    }
}
