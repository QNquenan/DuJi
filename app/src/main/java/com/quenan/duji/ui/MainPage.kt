package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private enum class MainTab(val title: Int, val emptyMessage: Int, val icon: VariableSymbol) {
    ThoseDays(R.string.those_days, R.string.those_days_empty, MiuixIcons.Symbol.Years),
    People(R.string.people, R.string.people_empty, MiuixIcons.Symbol.ContactsBook),
    CheckIn(R.string.check_in, R.string.check_in_empty, MiuixIcons.Symbol.Ok),
    Pomodoro(R.string.pomodoro, R.string.pomodoro_empty, MiuixIcons.Symbol.Timer),
}

@Composable
internal fun MainPage(onOpenSettings: () -> Unit) {
    val tabs = MainTab.entries
    val pagerState = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    val navigation = remember(pagerState, scope) { MainPagerNavigation(pagerState, scope) }
    val backdrop = rememberBlurBackdrop()
    var addSheetMounted by rememberSaveable { mutableStateOf(false) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var creationConfirmed by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val successMessage = stringResource(R.string.event_created)
    val labels = tabs.map { stringResource(it.title) }
    val navigationItems = remember(labels) {
        tabs.mapIndexed { index, tab ->
            GlassNavigationItem(icon = tab.icon.toImageVector(), label = labels[index])
        }
    }
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = PagerNavigationSpringSpec,
    )
    LaunchedEffect(addSheetMounted) {
        if (!addSheetMounted) {
            delay(150)
            addSheetMounted = true
        }
    }
    LaunchedEffect(navigation) {
        snapshotFlow { pagerState.currentPage }.collect { navigation.syncPage() }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar, modifier = Modifier.padding(horizontal = 12.dp)) },
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlassNavigationBar(
                    items = navigationItems,
                    selectedIndex = navigation.selectedPage,
                    onSelect = navigation::animateToPage,
                    backdrop = backdrop,
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 24.dp),
                    trailingAction = if (navigation.selectedPage == MainTab.ThoseDays.ordinal) {
                        {
                            GlassFloatingActionButton(
                                onClick = {
                                    creationConfirmed = false
                                    addSheetMounted = true
                                    showAddSheet = true
                                },
                                backdrop = backdrop,
                                size = 54.dp,
                                fill = MiuixTheme.colorScheme.primary.copy(alpha = 0.85f),
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                                    contentDescription = stringResource(R.string.add_day),
                                    tint = MiuixTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    } else null,
                )
            }
        },
    ) { contentPadding ->
        if (addSheetMounted) {
            AddDaySheet(
                show = showAddSheet,
                backdrop = backdrop,
                onDismiss = { showAddSheet = false },
                onConfirm = {
                    creationConfirmed = true
                    showAddSheet = false
                },
                onDismissFinished = {
                    addSheetMounted = false
                    if (creationConfirmed) {
                        creationConfirmed = false
                        scope.launch { snackbar.showSnackbar(successMessage) }
                    }
                },
            )
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .pageBackdrop(backdrop)
                .pagerGestureOverride(pagerState, flingBehavior),
            userScrollEnabled = false,
            pageNestedScrollConnection = PagerGestureNestedScrollConnection,
            verticalAlignment = Alignment.Top,
            flingBehavior = flingBehavior,
            beyondViewportPageCount = tabs.lastIndex,
            key = { tabs[it].name },
        ) { page ->
            PageScaffold(
                title = labels[page],
                bottomBarPadding = contentPadding,
                actions = {
                    TopBarIconButton(
                        icon = MiuixIcons.Symbol.Settings,
                        contentDescription = stringResource(R.string.settings),
                        onClick = onOpenSettings,
                    )
                },
            ) {
                emptyStateCard(tabs[page].emptyMessage)
            }
        }

    }
}

@Stable
private class MainPagerNavigation(
    private val pagerState: PagerState,
    private val scope: CoroutineScope,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set
    private var navigationJob: Job? = null

    fun animateToPage(page: Int) {
        if (page == selectedPage) return
        val previousJob = navigationJob
        selectedPage = page
        navigationJob = scope.launch(start = CoroutineStart.LAZY) {
            try {
                pagerState.springAnimateToPage(page)
            } finally {
                if (navigationJob === coroutineContext.job) {
                    navigationJob = null
                    selectedPage = pagerState.currentPage
                }
            }
        }
        previousJob?.cancel()
        navigationJob?.start()
    }

    fun syncPage() {
        if (navigationJob == null) selectedPage = pagerState.currentPage
    }
}
