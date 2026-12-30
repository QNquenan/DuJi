package com.quenan.duji.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.paging.compose.collectAsLazyPagingItems
import com.quenan.duji.R
import com.quenan.duji.data.day.DayListItem
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Settings

@Composable
internal fun ThoseDaysPage(
    viewModel: DayViewModel,
    workState: MainPageWorkState,
    bottomBarPadding: PaddingValues,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDay: (Long) -> Unit,
    onShowItemMenu: (DayItemMenuTarget) -> Unit,
) {
    val days = rememberDayListPresentation(viewModel.days.collectAsLazyPagingItems(), workState)
    val pageLoad = rememberPageLoadTransition(days.initialLoading)
    val environment by viewModel.environment.collectAsStateWhenMainPageIdle(workState)
    val scheduleError by viewModel.scheduleError.collectAsStateWhenMainPageIdle(workState)
    val countLayout = rememberDayCountLayout()
    val sort by viewModel.sort.collectAsStateWhenMainPageIdle(workState)
    val viewMode by viewModel.viewMode.collectAsStateWhenMainPageIdle(workState)
    val rowFade = if (pageLoad?.showingSpinner == true) null else rememberRowFadeOnChange(days.rowFadeKey(viewMode))
    val viewAnchor = rememberGlassPopupAnchor()
    var viewExpanded by remember { mutableStateOf(false) }
    val sortAnchor = rememberGlassPopupAnchor()
    var sortExpanded by remember { mutableStateOf(false) }
    val onLongPressDay: (DayListItem, Rect) -> Unit = { event, bounds ->
        if (viewModel.itemAction.value.action == null) {
            sortExpanded = false
            viewExpanded = false
            onShowItemMenu(DayItemMenuTarget(event, bounds, viewMode, environment, countLayout))
        }
    }
    val preparationAllowed = remember(workState) { { workState.preparationAllowed } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    PageScaffold(
        title = stringResource(R.string.those_days),
        rowFade = rowFade ?: pageLoad?.rowFade,
        bottomBarPadding = bottomBarPadding,
        searchLabel = stringResource(R.string.search_days),
        searchExpanded = searchExpanded,
        onSearchExpandedChange = onSearchExpandedChange,
        searchContent = { query, padding, listState, scrollBehavior ->
            DaySearchResults(
                query = query,
                contentPadding = padding,
                listState = listState,
                scrollBehavior = scrollBehavior,
                viewModel = viewModel,
                environment = environment,
                countLayout = countLayout,
                viewMode = viewMode,
                scheduleError = scheduleError,
                onOpenDay = onOpenDay,
                onLongPressDay = onLongPressDay,
            )
        },
        navigationIcon = {
            TopBarIconButton(
                icon = MiuixIcons.Symbol.Settings,
                contentDescription = stringResource(R.string.settings),
                onClick = onOpenSettings,
            )
        },
        actions = {
            DayViewButton(anchor = viewAnchor, mode = viewMode, onClick = {
                sortExpanded = false
                viewExpanded = true
            })
            DaySortButton(anchor = sortAnchor, onClick = {
                viewExpanded = false
                sortExpanded = true
            })
        },
        topLayer = { backdrop ->
            DayItemActionOverlays(
                viewModel = viewModel,
                backdrop = backdrop.takeUnless { searchExpanded },
                preparationAllowed = preparationAllowed,
            )
            DayViewMenu(
                expanded = viewExpanded,
                onDismissRequest = { viewExpanded = false },
                anchor = viewAnchor,
                backdrop = backdrop,
                mode = viewMode,
                onModeChange = viewModel::setViewMode,
            )
            DaySortMenu(
                expanded = sortExpanded,
                onDismissRequest = { sortExpanded = false },
                anchor = sortAnchor,
                backdrop = backdrop,
                sort = sort,
                onFieldChange = viewModel::setSortField,
                onDirectionChange = viewModel::setSortDirection,
            )
        },
    ) {
        dayList(
            days = days,
            pageLoad = pageLoad,
            environment = environment,
            countLayout = countLayout,
            viewMode = viewMode,
            scheduleError = scheduleError,
            onRetrySchedule = viewModel::refresh,
            onOpenDay = onOpenDay,
            onLongPressDay = onLongPressDay,
        )
    }
}
