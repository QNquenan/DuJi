package com.quenan.duji.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quenan.duji.DujiApplication
import com.quenan.duji.PageRequest
import com.quenan.duji.R
import com.quenan.duji.data.AppContainer
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.data.settings.ThemeMode
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius

@Composable
internal fun DujiApp(
    container: AppContainer,
    requestedPage: PageRequest?,
    onPageOpened: () -> Unit,
) {
    val settingsFactory = remember(container) {
        viewModelFactory { initializer { SettingsViewModel(container.settings) } }
    }
    val settingsViewModel: SettingsViewModel = viewModel(factory = settingsFactory)
    val settings = settingsViewModel.settings.collectAsStateWithLifecycle().value
    if (settings == null) {
        KeepSplashScreen()
        return
    }
    SyncSplashTheme(if (settings.onboardingCompleted) settings.themeMode else ThemeMode.LIGHT)
    val scope = rememberCoroutineScope()
    if (!settings.onboardingCompleted) {
        DujiTheme(settings, systemBarAppearance = true) { OnboardingFlow(settingsViewModel) }
        return
    }
    val backStack = rememberAppBackStack()
    val systemBarAppearances = remember { mutableStateMapOf<NavKey, Boolean>() }
    DujiTheme(settings, systemBarAppearance = systemBarAppearances[backStack.lastOrNull()]) {
        LaunchedEffect(requestedPage) {
            if (requestedPage != null) {
                while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
            }
        }
        val context = LocalContext.current
        val notifications = settings.notifications
        fun resetOnboarding() {
            scope.launch {
                if (!settingsViewModel.setOnboardingCompleted(false)) {
                    context.showToast(context.getString(R.string.onboarding_save_failed))
                    return@launch
                }
                container.updates.cancelTransfers()
                container.reminders.refresh()
                (context.applicationContext as DujiApplication).pomodoro.refresh(settings.pomodoro.focusRounds)
            }
        }
        LifecycleResumeEffect(container) {
            container.updates.check()
            scope.launch { container.widgets.refreshDaily() }
            onPauseOrDispose { }
        }
        LaunchedEffect(notifications.enabled, notifications.checkIn, notifications.checkInMinutes) {
            container.reminders.refresh()
        }
        LifecycleResumeEffect(notifications.enabled, notifications.live) {
            (context.applicationContext as DujiApplication).pomodoro.refresh(settings.pomodoro.focusRounds)
            onPauseOrDispose { }
        }
        val deletedMessage = stringResource(R.string.event_deleted)
        fun pop(route: AppRoute): Boolean {
            if (backStack.size <= 1 || backStack.lastOrNull() != route) return false
            backStack.removeAt(backStack.lastIndex)
            return true
        }
        fun push(from: AppRoute, to: AppRoute) {
            if (backStack.lastOrNull() == from) backStack.add(to)
        }
        val systemCornerRadius = rememberNavSystemCornerRadius()
        val changelogFlip = remember(backStack) {
            ChangelogFlip { backStack.lastOrNull() == AppRoute.Changelog }
        }
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.fillMaxSize(),
            effects = NavDisplayEffects(
                cornerClipRadius = systemCornerRadius.takeIf { it.value > 0f } ?: UiSpacing.navigationCorner,
            ),
        ) {
            entry<AppRoute.Home>(contentKey = { it.savedKey }) { route ->
                val factory = remember(container) {
                    viewModelFactory {
                        initializer { DayViewModel(container.days, container.dayTime, container.settings, container.dayBackgrounds) }
                    }
                }
                val dayViewModel: DayViewModel = viewModel(factory = factory)
                val peopleFactory = remember(container) {
                    viewModelFactory {
                        initializer { PeopleViewModel(container.people, container.dayTime, container.personAvatars) }
                    }
                }
                val peopleViewModel: PeopleViewModel = viewModel(factory = peopleFactory)
                val checkInFactory = remember(container) {
                    viewModelFactory {
                        initializer { CheckInViewModel(container.checkIns, container.dayTime, createSavedStateHandle()) }
                    }
                }
                val checkInViewModel: CheckInViewModel = viewModel(factory = checkInFactory)
                NavigationPage {
                    MainPage(
                        updates = container.updates,
                        onOpenUpdates = { push(route, AppRoute.Updates) },
                        onOpenSettings = { push(route, AppRoute.Settings) },
                        onOpenFocusStats = { push(route, AppRoute.FocusStats) },
                        requestedPage = requestedPage?.takeIf { backStack.lastOrNull() == route },
                        onPageOpened = { request ->
                            onPageOpened()
                            request.itemId?.let { id ->
                                when (request.page) {
                                    HomePage.THOSE_DAYS -> push(route, AppRoute.DayDetail(id))
                                    HomePage.PEOPLE -> push(route, AppRoute.PersonDetail(id))
                                    else -> Unit
                                }
                            }
                        },
                        onPomodoroSettingsChange = settingsViewModel::setPomodoroSettings,
                        viewModel = dayViewModel,
                        onOpenDay = { id -> push(route, AppRoute.DayDetail(id)) },
                        peopleViewModel = peopleViewModel,
                        checkInViewModel = checkInViewModel,
                        onOpenPerson = { id -> push(route, AppRoute.PersonDetail(id)) },
                    )
                }
            }
            entry<AppRoute.Settings>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    SettingsPage(
                        onBack = { pop(route) },
                        onNotifications = { push(route, AppRoute.Notifications) },
                        onWidgets = { push(route, AppRoute.Widgets) },
                        onImportExport = { push(route, AppRoute.ImportExport) },
                        onUpdates = { push(route, AppRoute.Updates) },
                        onAbout = { push(route, AppRoute.About) },
                        onDeveloperOptions = { push(route, AppRoute.DeveloperOptions) },
                        onPersonalization = { target -> push(route, AppRoute.Personalization(target)) },
                    )
                }
            }
            entry<AppRoute.Notifications>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    NotificationSettingsPage(settingsViewModel, onBack = { pop(route) })
                }
            }
            entry<AppRoute.DeveloperOptions>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    DeveloperOptionsPage(
                        updates = container.updates,
                        onBack = { pop(route) },
                        onReset = ::resetOnboarding,
                        onNotifications = { push(route, AppRoute.Notifications) },
                        onUpdates = { push(route, AppRoute.Updates) },
                    )
                }
            }
            entry<AppRoute.Widgets>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    WidgetsPage(onBack = { pop(route) })
                }
            }
            entry<AppRoute.ImportExport>(contentKey = { it.savedKey }) { route ->
                val factory = remember(container) {
                    viewModelFactory { initializer { ImportExportViewModel(container.backups) } }
                }
                val transfer: ImportExportViewModel = viewModel(factory = factory)
                NavigationPage {
                    ImportExportPage(transfer, onBack = { pop(route) })
                }
            }
            entry<AppRoute.Updates>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    UpdatesPage(
                        updates = container.updates,
                        onPreferences = { push(route, AppRoute.UpdatePreferences) },
                        flip = changelogFlip,
                        onBack = { pop(route) },
                        onChangelog = { push(route, AppRoute.Changelog) },
                    )
                }
            }
            entry<AppRoute.UpdatePreferences>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    UpdatePreferencesPage(container.updates, onBack = { pop(route) })
                }
            }
            entry<AppRoute.Changelog>(contentKey = { it.savedKey }, transition = changelogFlip) { route ->
                ChangelogFlipLayer(changelogFlip, systemCornerRadius) {
                    NavigationPage {
                        ChangelogPage(onBack = { pop(route) })
                    }
                }
            }
            entry<AppRoute.About>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    AboutPage(
                        onBack = { pop(route) },
                        onLicense = { push(route, AppRoute.License) },
                        onPrivacy = { push(route, AppRoute.Privacy) },
                        onRevoke = ::resetOnboarding,
                    )
                }
            }
            entry<AppRoute.License>(contentKey = { it.savedKey }) { route ->
                NavigationPage { LicensePage(onBack = { pop(route) }) }
            }
            entry<AppRoute.Privacy>(contentKey = { it.savedKey }) { route ->
                NavigationPage { PrivacyPage(onBack = { pop(route) }) }
            }
            entry<AppRoute.FocusStats>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    FocusStatsPage(
                        repository = container.pomodoroStats,
                        onBack = { pop(route) },
                    )
                }
            }
            entry<AppRoute.Personalization>(contentKey = { it.savedKey }) { route ->
                NavigationPage {
                    PersonalizationPage(
                        viewModel = settingsViewModel,
                        target = route.target,
                        onBack = { pop(route) },
                    )
                }
            }
            entry<AppRoute.DayDetail>(contentKey = { it.savedKey }) { route ->
                val factory = remember(container, route.id) {
                    viewModelFactory {
                        initializer { DayDetailViewModel(route.id, container.days, container.dayTime, container.dayBackgrounds) }
                    }
                }
                val detailViewModel: DayDetailViewModel = viewModel(factory = factory)
                val updateSystemBars: (Boolean?) -> Unit = remember(route) {
                    { light ->
                        if (light == null) systemBarAppearances.remove(route)
                        else systemBarAppearances[route] = light
                    }
                }
                CompositionLocalProvider(LocalSystemBarAppearance provides updateSystemBars) {
                    NavigationPage {
                        DayDetailPage(
                            viewModel = detailViewModel,
                            onBack = { pop(route) },
                            onDeleted = { if (pop(route)) context.showToast(deletedMessage) },
                        )
                    }
                }
            }
            entry<AppRoute.PersonDetail>(contentKey = { it.savedKey }) { route ->
                val factory = remember(container, route.id) {
                    viewModelFactory {
                        initializer {
                            PersonDetailViewModel(route.id, container.people, container.dayTime, container.personAvatars)
                        }
                    }
                }
                val detailViewModel: PersonDetailViewModel = viewModel(factory = factory)
                NavigationPage {
                    PersonDetailPage(
                        viewModel = detailViewModel,
                        onBack = { pop(route) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun NavigationPage(content: @Composable () -> Unit) {
    Scaffold(modifier = Modifier.fillMaxSize(), contentWindowInsets = WindowInsets(0)) {
        content()
    }
}
