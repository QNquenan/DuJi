package com.quenan.duji.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication

@Composable
internal fun CheckInTabRow(
    items: List<CheckInItem>,
    selectedId: Long,
    selection: CheckInTabSelection?,
    onSelect: (Long) -> Unit,
    onLongPress: (CheckInTabSelection) -> Unit,
    onReorder: (List<CheckInItem>) -> Unit,
) {
    val backdrop = rememberBlurBackdrop()
    val list = rememberLazyListState()
    LaunchedEffect(selectedId) {
        if (list.layoutInfo.visibleItemsInfo.none { it.key == selectedId }) {
            val index = items.indexOfFirst { it.id == selectedId }
            if (index >= 0) list.scrollToItem(index)
        }
    }
    val pins = remember(items) { items.asSequence().takeWhile { it.pinned }.map { it.id }.toSet() }
    var previousPins by remember { mutableStateOf(pins) }
    SideEffect(pins) {
        val previous = previousPins
        previousPins = pins
        if (pins.size > previous.size) {
            // LazyRow 默认跟随原首项的 key，可能把新置顶的标签留在视口外。
            val index = pins.indexOfFirst { it !in previous }
            val lastVisible = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (index <= list.firstVisibleItemIndex || index > lastVisible) list.requestScrollToItem(index)
        }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val inset = with(LocalDensity.current) { UiSpacing.cardGap.roundToPx() }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val startSelection by rememberUpdatedState { id: Long ->
        val row = coordinates?.takeIf { it.isAttached }
        val tab = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
        if (selection == null && row != null && tab != null && items.getOrNull(tab.index)?.id == id) {
            val origin = row.positionInWindow()
            val bounds = Rect(origin.x, origin.y + inset, origin.x + row.size.width, origin.y + row.size.height - inset)
            CheckInTabSelection(items, pins.size, tab, list, bounds, rtl, id == selectedId, onReorder).also {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPress(it)
            }
        } else null
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val maxTabWidth = (maxWidth - UiSpacing.pageHorizontal * 2).coerceAtLeast(0.dp)
        Box(Modifier.matchParentSize().pageBackdrop(backdrop))
        LazyRow(
            state = list,
            contentPadding = PaddingValues(horizontal = UiSpacing.pageHorizontal, vertical = UiSpacing.cardGap),
            horizontalArrangement = Arrangement.spacedBy(GlassTabRowDefaults.TabGap),
            modifier = Modifier.fillMaxWidth().selectableGroup().onGloballyPositioned { coordinates = it }
                .pointerInput(list, rtl, inset) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.position.y < inset || down.position.y >= size.height - inset) return@awaitEachGesture
                        val layout = list.layoutInfo
                        val x = (if (rtl) size.width - down.position.x else down.position.x) + layout.viewportStartOffset
                        val tab = layout.visibleItemsInfo.firstOrNull { x >= it.offset && x < it.offset + it.size }
                            ?: return@awaitEachGesture
                        val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                        val target = startSelection(tab.key as Long) ?: return@awaitEachGesture
                        trackCheckInDrag(target, press.id)
                    }
                },
        ) {
            items(selection?.order ?: items, key = { it.id }, contentType = { "check_in_tab" }) { item ->
                val tabModifier = if (selection?.item?.id == item.id) {
                    Modifier.drawWithContent {}
                } else {
                    Modifier.animateItem(fadeInSpec = null, placementSpec = tween(180), fadeOutSpec = null)
                }
                CheckInTab(
                    item = item,
                    selected = item.id == selectedId,
                    backdrop = backdrop,
                    modifier = tabModifier.widthIn(max = maxTabWidth)
                        .semantics { onLongClick { startSelection(item.id) != null } },
                    onClick = { onSelect(item.id) },
                )
            }
        }
    }
}

@Composable
internal fun CheckInTab(
    item: CheckInItem,
    selected: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = GlassTabRowDefaults.primaryColors(
        selectedContainerColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.85f),
    )
    val resting = if (backdrop == null) colors.restingContainerColor else colors.containerColor
    val container = animateColorAsState(if (selected) colors.selectedContainerColor else resting, tween(160))
    val text = animateColorAsState(if (selected) colors.selectedContentColor else colors.contentColor, tween(160))
    val contentColor = remember { ColorProducer { text.value } }
    Row(
        modifier = modifier.height(GlassTabRowDefaults.Height).widthIn(min = GlassTabRowDefaults.MinTabWidth)
            .glassPanel(
                backdrop = backdrop,
                shape = GlassTabRowDefaults.shape(),
                material = GlassTabRowDefaults.material(),
                stroke = GlassTabRowDefaults.stroke(),
                shadow = GlassShadows.Float,
                shading = false,
            )
            .drawBehind { drawRect(container.value) }
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = remember { MiuixIndication() },
                onClick = onClick,
            )
            .padding(horizontal = GlassTabRowDefaults.TabPaddingHorizontal),
        horizontalArrangement = Arrangement.spacedBy(UiSpacing.compactGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.pinned) {
            Icon(
                painter = rememberVectorPainter(remember { MiuixIcons.Symbol.Pin.toImageVector() }),
                contentDescription = stringResource(R.string.item_pinned),
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
        }
        Box(contentAlignment = Alignment.Center) {
            // 预留选中态文字宽度，切换标签时不挤动相邻的拖动目标。
            if (!selected) {
                Text(
                    text = item.name,
                    style = MiuixTheme.textStyles.subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clearAndSetSemantics {}.drawWithContent {},
                )
            }
            Text(
                text = item.name,
                color = contentColor,
                style = if (selected) MiuixTheme.textStyles.subtitle else MiuixTheme.textStyles.body2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
