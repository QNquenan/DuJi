package com.quenan.duji.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.paging.compose.collectAsLazyPagingItems
import com.quenan.duji.R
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
    onAddDay: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDay: (Long) -> Unit,
) {
    val days = rememberDayListPresentation(viewModel.days.collectAsLazyPagingItems(), workState)
    val environment by viewModel.environment.collectAsStateWhenMainPageIdle(workState)
    val scheduleError by viewModel.scheduleError.collectAsStateWhenMainPageIdle(workState)
    val countLayout = rememberDayCountLayout()
    val sort by viewModel.sort.collectAsStateWhenMainPageIdle(workState)
    val viewMode by viewModel.viewMode.collectAsStateWhenMainPageIdle(workState)
    val viewAnchor = rememberGlassPopupAnchor()
    var viewExpanded by remember { mutableStateOf(false) }
    val sortAnchor = rememberGlassPopupAnchor()
    var sortExpanded by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    PageScaffold(
        title = stringResource(R.string.those_days),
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
            environment = environment,
            countLayout = countLayout,
            viewMode = viewMode,
            scheduleError = scheduleError,
            onAddDay = onAddDay,
            onRetrySchedule = viewModel::refresh,
            onOpenDay = onOpenDay,
        )
    }
}
