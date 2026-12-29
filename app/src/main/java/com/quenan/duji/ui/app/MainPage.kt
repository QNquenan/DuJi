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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.PageRequest
import com.quenan.duji.R
import com.quenan.duji.data.settings.HomePage
import com.quenan.duji.data.settings.PomodoroSettings
import com.quenan.duji.data.update.UpdateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.icon.symbol.Years
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private enum class MainTab(val title: Int, val icon: VariableSymbol) {
    ThoseDays(R.string.those_days, MiuixIcons.Symbol.Years),
    People(R.string.people, MiuixIcons.Symbol.ContactsBook),
    CheckIn(R.string.check_in, MiuixIcons.Symbol.Ok),
    Pomodoro(R.string.pomodoro, MiuixIcons.Symbol.Timer),
}

@Composable
internal fun MainPage(
    updates: UpdateRepository,
    onOpenUpdates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFocusStats: () -> Unit,
    requestedPage: PageRequest?,
    onPageOpened: (PageRequest) -> Unit,
    onPomodoroSettingsChange: (PomodoroSettings) -> Unit,
    viewModel: DayViewModel,
    onOpenDay: (Long) -> Unit,
    peopleViewModel: PeopleViewModel,
    checkInViewModel: CheckInViewModel,
    onOpenPerson: (Long) -> Unit,
) {
    val tabs = MainTab.entries
    val initialPage = when (requestedPage?.page ?: LocalAppSettings.current.defaultHomePage) {
        HomePage.THOSE_DAYS -> MainTab.ThoseDays.ordinal
        HomePage.PEOPLE -> MainTab.People.ordinal
        HomePage.CHECK_IN -> MainTab.CheckIn.ordinal
        HomePage.POMODORO -> MainTab.Pomodoro.ordinal
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { tabs.size }
    val scope = rememberCoroutineScope()
    val navigation = remember(pagerState, scope) { MainPagerNavigation(pagerState, scope) }
    val transition by rememberUpdatedState(LocalNavTransitionScope.current)
    val workState = rememberMainPageWorkState(navigation) {
        navigation.isNavigating || pagerState.isScrollInProgress || transition.isRunning || transition.relativeDepth != 0f
    }
    val backdrop = rememberBlurBackdrop()
    var daySearchExpanded by rememberSaveable { mutableStateOf(false) }
    var peopleSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var checkInSelection by remember { mutableStateOf<CheckInTabSelection?>(null) }
    LaunchedEffect(requestedPage) {
        if (requestedPage != null) {
            daySearchExpanded = false
            peopleSearchExpanded = false
            checkInSelection = null
            if (requestedPage.page == HomePage.CHECK_IN) requestedPage.itemId?.let(checkInViewModel::select)
            pagerState.scrollToPage(initialPage)
            onPageOpened(requestedPage)
        }
    }
    var addSheetMounted by rememberSaveable { mutableStateOf(false) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var creationConfirmed by rememberSaveable { mutableStateOf(false) }
    val onAddDay: () -> Unit = {
        viewModel.resetSaveState()
        creationConfirmed = false
        addSheetMounted = true
        showAddSheet = true
    }
    val context = LocalContext.current
    LaunchedEffect(viewModel, peopleViewModel, context) {
        merge(viewModel.pinAction.messages, peopleViewModel.pinAction.messages).collect {
            context.showToast(context.getString(it))
        }
    }
    val successMessage = stringResource(R.string.event_created)
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    LaunchedEffect(saveState) {
        if (saveState == DaySaveState.SAVED) {
            if (showAddSheet) {
                creationConfirmed = true
                showAddSheet = false
            } else {
                addSheetMounted = false
                creationConfirmed = false
                viewModel.resetSaveState()
                context.showToast(successMessage)
            }
        }
    }
    val labels = tabs.map { stringResource(it.title) }
    val navigationItems = remember(labels) {
        tabs.mapIndexed { index, tab ->
            GlassNavigationItem(icon = tab.icon.toImageVector(), label = labels[index])
        }
    }
    val preparationAllowed = remember(workState) { { workState.preparationAllowed } }
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = PagerNavigationSpringSpec,
    )
    LaunchedEffect(addSheetMounted) {
        if (!addSheetMounted) {
            snapshotFlow { workState.preparationAllowed }.collectLatest { allowed ->
                if (allowed) {
                    delay(150)
                    addSheetMounted = true
                }
            }
        }
    }
    LaunchedEffect(navigation) {
        snapshotFlow { pagerState.currentPage }.collect { navigation.syncPage() }
    }

    DayItemMenuHost(onAction = viewModel::openItemAction, onSetPinned = viewModel.pinAction::setPinned) { onShowMenu ->
        Scaffold(
            modifier = Modifier.fillMaxSize().checkInTabBlur(checkInSelection),
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                if (!daySearchExpanded && !peopleSearchExpanded) {
                    Box(
                        modifier = Modifier.fillMaxWidth().trackMainNavigationInput(workState),
                        contentAlignment = Alignment.Center,
                    ) {
                        val addAction = when (tabs[navigation.selectedPage]) {
                            MainTab.ThoseDays -> R.string.add_day to onAddDay
                            MainTab.People -> R.string.add_person to { peopleViewModel.openAction(PersonItemAction.CREATE) }
                            MainTab.CheckIn -> R.string.add_check_in to { checkInViewModel.openDialog(CheckInAction.CREATE) }
                            MainTab.Pomodoro -> null
                        }
                        GlassNavigationBar(
                            items = navigationItems,
                            selectedIndex = navigation.selectedPage,
                            onSelect = { page ->
                                workState.prioritizeTransition()
                                navigation.animateToPage(page)
                            },
                            backdrop = backdrop,
                            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 24.dp),
                            trailingAction = if (addAction != null) {
                                {
                                    GlassFloatingActionButton(
                                        onClick = addAction.second,
                                        backdrop = backdrop,
                                        size = 54.dp,
                                        fill = MiuixTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                                            contentDescription = stringResource(addAction.first),
                                            tint = MiuixTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }
                            } else null,
                        )
                    }
                }
            },
        ) { contentPadding ->
            UpdateReminder(
                updates, backdrop, onOpenUpdates,
                enabled = !daySearchExpanded && !peopleSearchExpanded && !showAddSheet && checkInSelection == null,
            )
            PersonActionOverlays(peopleViewModel, backdrop)
            if (addSheetMounted) {
                AddDaySheet(
                    show = showAddSheet,
                    backdrop = backdrop,
                    saveState = saveState,
                    preparationAllowed = preparationAllowed,
                    onDismiss = { if (saveState != DaySaveState.SAVING) showAddSheet = false },
                    onConfirm = viewModel::create,
                    onDismissFinished = {
                        addSheetMounted = false
                        viewModel.resetSaveState()
                        if (creationConfirmed) {
                            creationConfirmed = false
                            context.showToast(successMessage)
                        }
                    },
                )
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().pageBackdrop(backdrop).pagerGestureOverride(
                    pagerState = pagerState,
                    flingBehavior = flingBehavior,
                    enabled = !daySearchExpanded && !peopleSearchExpanded,
                    onTriggered = workState::prioritizeTransition,
                ),
                userScrollEnabled = false,
                pageNestedScrollConnection = PagerGestureNestedScrollConnection,
                verticalAlignment = Alignment.Top,
                flingBehavior = flingBehavior,
                overscrollEffect = null,
                beyondViewportPageCount = tabs.lastIndex,
                key = { tabs[it].name },
            ) { page ->
                if (page == MainTab.ThoseDays.ordinal) {
                    ThoseDaysPage(
                        viewModel = viewModel,
                        workState = workState,
                        bottomBarPadding = contentPadding,
                        searchExpanded = daySearchExpanded,
                        onSearchExpandedChange = { daySearchExpanded = it },
                        onOpenSettings = onOpenSettings,
                        onOpenDay = onOpenDay,
                        onShowItemMenu = onShowMenu,
                    )
                } else if (page == MainTab.People.ordinal) {
                    PeoplePage(
                        bottomBarPadding = contentPadding,
                        searchExpanded = peopleSearchExpanded,
                        onSearchExpandedChange = { peopleSearchExpanded = it },
                        onOpenSettings = onOpenSettings,
                        viewModel = peopleViewModel,
                        onOpenPerson = onOpenPerson,
                        onPersonAction = peopleViewModel::openAction,
                    )
                } else if (page == MainTab.CheckIn.ordinal) {
                    CheckInPage(
                        viewModel = checkInViewModel,
                        selection = checkInSelection,
                        onLongPress = { checkInSelection = it },
                        workState = workState,
                        bottomBarPadding = contentPadding,
                        onOpenSettings = onOpenSettings,
                    )
                } else {
                    PomodoroPage(
                        selected = pagerState.currentPage == page,
                        bottomBarPadding = contentPadding,
                        onOpenSettings = onOpenSettings,
                        onOpenFocusStats = onOpenFocusStats,
                        onSettingsChange = onPomodoroSettingsChange,
                    )
                }
            }
        }
        checkInSelection?.let { selection ->
            CheckInTabMenu(selection, checkInViewModel, backdrop) {
                checkInSelection = null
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
    var isNavigating by mutableStateOf(false)
        private set
    private var navigationJob: Job? = null

    fun animateToPage(page: Int) {
        if (page == selectedPage) return
        val previousJob = navigationJob
        isNavigating = true
        selectedPage = page
        navigationJob = scope.launch(start = CoroutineStart.LAZY) {
            try {
                pagerState.springAnimateToPage(page)
            } finally {
                if (navigationJob === coroutineContext.job) {
                    navigationJob = null
                    isNavigating = false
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
