package com.quenan.duji.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.paging.CombinedLoadStates
import androidx.paging.ItemSnapshotList
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.quenan.duji.data.day.DayListItem
import kotlinx.coroutines.flow.collectLatest

internal data class DayListSnapshot(
    val items: ItemSnapshotList<DayListItem>,
    val loadState: CombinedLoadStates,
)

@Stable
internal class DayListPresentation(
    private val source: LazyPagingItems<DayListItem>,
    private val workState: MainPageWorkState?,
) {
    var snapshot by mutableStateOf(DayListSnapshot(source.itemSnapshotList, source.loadState))
        private set

    val itemCount: Int get() = snapshot.items.size
    val loadState: CombinedLoadStates get() = snapshot.loadState
    val initialLoading: Boolean get() = itemCount == 0 && loadState.refresh is LoadState.Loading

    operator fun get(index: Int): DayListItem? {
        val items = snapshot.items
        // 位置提示不能订阅实时快照，也不能把冻结的旧位置传给已换代的列表。
        if (workState?.presentationAllowed != false) {
            Snapshot.withoutReadObservation<Unit> {
                if (source.itemSnapshotList === items) source[index]
            }
        }
        return items[index]
    }

    fun itemKey(index: Int): Any = snapshot.items[index]?.id ?: "day_placeholder_$index"

    fun retry() = source.retry()

    fun present(snapshot: DayListSnapshot) {
        this.snapshot = snapshot
    }
}

@Composable
internal fun rememberDayListPresentation(
    source: LazyPagingItems<DayListItem>,
    workState: MainPageWorkState? = null,
): DayListPresentation {
    val presentation = remember(source, workState) { DayListPresentation(source, workState) }
    LaunchedEffect(presentation) {
        snapshotFlow { DayListSnapshot(source.itemSnapshotList, source.loadState) }.collectLatest { latest ->
            workState?.awaitPresentation()
            presentation.present(latest)
        }
    }
    return presentation
}
