package com.quenan.duji.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState

@Composable
internal fun rememberDaySheetScrollBehavior(): ScrollBehavior = MiuixScrollBehavior(
    state = rememberTopAppBarState(initialHeightOffsetLimit = 0f),
)

internal fun daySheetScrollOffset(list: LazyListState, behavior: ScrollBehavior): Float = when {
    list.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
    !list.canScrollBackward -> 0f
    else -> maxOf(list.firstVisibleItemScrollOffset.toFloat(), -behavior.state.visualContentOffset)
}
