package com.quenan.duji.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.paging.compose.collectAsLazyPagingItems
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayListItem
import com.quenan.duji.data.settings.DayViewMode
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun DaySearchResults(
    query: String,
    contentPadding: PaddingValues,
    listState: LazyListState,
    scrollBehavior: ScrollBehavior,
    viewModel: DayViewModel,
    environment: DayEnvironment,
    countLayout: DayCountLayout,
    viewMode: DayViewMode,
    scheduleError: Boolean,
    onOpenDay: (Long) -> Unit,
    onLongPressDay: (DayListItem, Rect) -> Unit,
) {
    val days = rememberDayListPresentation(viewModel.searchDays.collectAsLazyPagingItems())
    val rowFade = rememberRowFadeOnChange(days.rowFadeKey(viewMode))
    LaunchedEffect(query) { viewModel.search(query) }
    DisposableEffect(viewModel) {
        onDispose { viewModel.search(null) }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().horizontalCutoutPadding()
            .then(rowFade?.modifier(listState) ?: Modifier)
            .scrollEndHaptic().overScrollVertical()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = contentPadding,
    ) {
        dayList(
            days = days,
            environment = environment,
            countLayout = countLayout,
            viewMode = viewMode,
            scheduleError = scheduleError,
            onRetrySchedule = viewModel::refresh,
            onOpenDay = onOpenDay,
            onLongPressDay = onLongPressDay,
            searchResult = true,
        )
        item { Spacer(Modifier.height(UiSpacing.section).navigationBarsPadding()) }
    }
}
