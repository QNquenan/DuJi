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
import com.quenan.duji.data.settings.DayViewMode
import kotlinx.coroutines.flow.collectLatest

internal data class DayListSnapshot(
    val items: ItemSnapshotList<SortedDay>,
    val loadState: CombinedLoadStates,
)

@Stable
internal class DayListPresentation(
    private val source: LazyPagingItems<SortedDay>,
    private val workState: MainPageWorkState?,
) {
    private var snapshot by mutableStateOf(DayListSnapshot(source.itemSnapshotList, source.loadState))

    val itemCount: Int get() = snapshot.items.size
    val loadState: CombinedLoadStates get() = snapshot.loadState
    val initialLoading: Boolean get() = itemCount == 0 && loadState.refresh is LoadState.Loading
    val pinnedCount: Int get() = snapshot.items.indexOfFirst { it?.item?.pinned != true }
        .let { if (it < 0) itemCount else it }

    fun rowFadeKey(viewMode: DayViewMode) = snapshot.items.firstOrNull()?.let { viewMode to it.sort }

    fun isPinned(index: Int): Boolean = snapshot.items[index]?.item?.pinned == true

    operator fun get(index: Int): DayListItem? {
        val items = snapshot.items
        // 位置提示不能订阅实时快照，也不能把冻结的旧位置传给已换代的列表。
        if (workState?.presentationAllowed != false) {
            Snapshot.withoutReadObservation<Unit> {
                if (source.itemSnapshotList === items) source[index]
            }
        }
        return items[index]?.item
    }

    fun itemKey(index: Int): Any = snapshot.items[index]?.item?.id ?: "day_placeholder_$index"

    fun retry() = source.retry()

    fun present(snapshot: DayListSnapshot) {
        this.snapshot = snapshot
    }
}

@Composable
internal fun rememberDayListPresentation(
    source: LazyPagingItems<SortedDay>,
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
