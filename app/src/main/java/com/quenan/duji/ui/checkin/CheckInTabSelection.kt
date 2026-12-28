package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.positionChange
import com.quenan.duji.data.checkin.CheckInItem
import kotlin.math.abs

internal class CheckInTabSelection(
    private val original: List<CheckInItem>,
    pinnedCount: Int,
    tab: LazyListItemInfo,
    private val list: LazyListState,
    private val row: Rect,
    rtl: Boolean,
    val selected: Boolean,
    private val onReorder: (List<CheckInItem>) -> Unit,
) {
    private val originalIndex = tab.index
    private var index = originalIndex
    private val start = (tab.offset - list.layoutInfo.viewportStartOffset).toFloat()
    private val direction = if (rtl) -1f else 1f
    val item = original[index]
    private val groupEdge = if (item.pinned) pinnedCount - 1 else pinnedCount
    val bounds = run {
        val left = if (rtl) row.right - start - tab.size else row.left + start
        Rect(left, row.top, left + tab.size, row.bottom)
    }
    val focus = Animatable(0f)
    var order by mutableStateOf(original)
        private set
    var dragging by mutableStateOf(false)
        private set
    var closing by mutableStateOf(false)
        private set
    var action: (() -> Unit)? = null
        private set
    private var delta by mutableFloatStateOf(0f)
    private val dragStart: Float
        get() {
            val position = start + delta * direction
            val layout = list.layoutInfo
            val edge = layout.visibleItemsInfo.firstOrNull { it.index == groupEdge } ?: return position
            val offset = (edge.offset - layout.viewportStartOffset).toFloat()
            return if (item.pinned) minOf(position, offset + edge.size - bounds.width) else maxOf(position, offset)
        }
    val translation: Float
        get() = if (dragging) (dragStart.coerceIn(0f, row.width - bounds.width) - start) * direction else 0f

    fun drag(distance: Float) {
        if (closing) return
        dragging = true
        delta = distance
        movePastNeighbors()
    }

    private fun movePastNeighbors() {
        val layout = list.layoutInfo
        val left = dragStart + layout.viewportStartOffset
        val right = left + bounds.width
        var target = index
        for (neighbor in layout.visibleItemsInfo) {
            val other = order.getOrNull(neighbor.index) ?: return
            if (other.id != neighbor.key) return
            if (other.pinned != item.pinned) continue
            val center = neighbor.offset + neighbor.size / 2f
            if (neighbor.index < index && left < center) target = minOf(target, neighbor.index)
            if (neighbor.index > index && right > center) target = maxOf(target, neighbor.index)
        }
        if (target == index) return
        // 首个可见标签换位时，让视口保持原位，避免列表跟随它的 key 跳动。
        if (list.firstVisibleItemIndex in minOf(index, target)..maxOf(index, target)) {
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        }
        order = order.toMutableList().apply { add(target, removeAt(index)) }
        index = target
    }

    suspend fun autoScroll(edge: Float) {
        var previous = withFrameNanos { it }
        while (dragging && !closing) {
            val now = withFrameNanos { it }
            val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(0.05f)
            previous = now
            val center = dragStart + bounds.width / 2
            val zone = minOf(edge + bounds.width / 2, row.width / 2)
            val speed = when {
                center < zone -> (center - zone) / edge
                center > row.width - zone -> (center - row.width + zone) / edge
                else -> 0f
            }
            if (speed < 0f && list.canScrollBackward || speed > 0f && list.canScrollForward) {
                list.scrollBy(speed.coerceIn(-1f, 1f) * edge * 15f * seconds)
            }
            movePastNeighbors()
        }
    }

    fun drop() {
        if (closing || !dragging) return
        closing = true
        if (index != originalIndex) onReorder(order)
    }

    fun dismiss(action: (() -> Unit)? = null) {
        if (closing) return
        this.action = action
        order = original
        closing = true
    }

    fun destination(): Float {
        val layout = list.layoutInfo
        val target = layout.visibleItemsInfo.firstOrNull { it.key == item.id } ?: return translation
        return (target.offset - layout.viewportStartOffset - start) * direction
    }
}

internal suspend fun AwaitPointerEventScope.trackCheckInDrag(
    selection: CheckInTabSelection,
    pointer: PointerId,
) {
    var distance = 0f
    var released = false
    try {
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: return
            if (change.id != pointer || change.isConsumed) return
            distance += change.positionChange().x
            change.consume()
            if (selection.dragging || abs(distance) > viewConfiguration.touchSlop) selection.drag(distance)
            if (!change.pressed) {
                released = true
                selection.drop()
                return
            }
        }
    } finally {
        if (!released) selection.dismiss()
    }
}
