package com.quenan.duji.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.paging.compose.collectAsLazyPagingItems
import com.quenan.duji.R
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
) {
    val days = rememberDayListPresentation(viewModel.days.collectAsLazyPagingItems(), workState)
    val environment by viewModel.environment.collectAsStateWhenMainPageIdle(workState)
    val scheduleError by viewModel.scheduleError.collectAsStateWhenMainPageIdle(workState)
    val countLayout = rememberDayCountLayout()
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
                scheduleError = scheduleError,
            )
        },
        actions = {
            TopBarIconButton(
                icon = MiuixIcons.Symbol.Settings,
                contentDescription = stringResource(R.string.settings),
                onClick = onOpenSettings,
            )
        },
    ) {
        dayList(
            days = days,
            environment = environment,
            countLayout = countLayout,
            scheduleError = scheduleError,
            onAddDay = onAddDay,
            onRetrySchedule = viewModel::refresh,
        )
    }
}
