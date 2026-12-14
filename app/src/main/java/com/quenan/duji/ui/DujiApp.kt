package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quenan.duji.data.AppContainer
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DujiApp(container: AppContainer, onOpenSettings: () -> Unit) {
    val factory = remember(container) {
        viewModelFactory { initializer { DayViewModel(container.days, container.dayTime, container.settings) } }
    }
    val viewModel: DayViewModel = viewModel(factory = factory)
    DujiTheme(container.settings) {
        val backStack = rememberDayBackStack()
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val deletedMessage = stringResource(R.string.event_deleted)
        val surface = MiuixTheme.colorScheme.surface
        val effects = remember(surface) {
            NavDisplayEffects(blockInputDuringTransition = true, backdropColor = surface)
        }
        var detailBusy by remember { mutableStateOf(false) }
        val pop: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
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
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                effects = effects,
                onBack = { if (!detailBusy) pop() },
            ) {
                entry<DayRoute.Home> {
                    MainPage(
                        onOpenSettings = onOpenSettings,
                        viewModel = viewModel,
                        onOpenDay = { id ->
                            if (backStack.last() == DayRoute.Home) backStack.add(DayRoute.Detail(id))
                        },
                    )
                }
                entry<DayRoute.Detail>(
                    transition = NavTransitions.Expansion,
                    swipeDismiss = if (detailBusy) NavSwipeDirection.None else null,
                ) { route ->
                    val detailFactory = remember(container, route.id) {
                        viewModelFactory {
                            initializer { DayDetailViewModel(route.id, container.days, container.dayTime, container.dayBackgrounds) }
                        }
                    }
                    val detail: DayDetailViewModel = viewModel(factory = detailFactory)
                    DayDetailPage(
                        viewModel = detail,
                        onBack = pop,
                        onBusyChange = { detailBusy = it },
                        onDeleted = {
                            pop()
                            scope.launch { snackbar.showSnackbar(deletedMessage) }
                        },
                    )
                }
            }
        }
    }
}
