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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassShadows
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
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val startSelection by rememberUpdatedState { id: Long ->
        val row = coordinates?.takeIf { it.isAttached }
        val tab = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
        if (selection == null && row != null && tab != null && items.getOrNull(tab.index)?.id == id) {
            val bounds = Rect(row.positionInWindow(), row.size.toSize())
            CheckInTabSelection(items, tab, list, bounds, rtl, id == selectedId, onReorder).also {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPress(it)
            }
        } else null
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = UiSpacing.cardGap)) {
        val maxTabWidth = (maxWidth - UiSpacing.pageHorizontal * 2).coerceAtLeast(0.dp)
        Box(Modifier.matchParentSize().pageBackdrop(backdrop))
        LazyRow(
            state = list,
            contentPadding = PaddingValues(horizontal = UiSpacing.pageHorizontal),
            horizontalArrangement = Arrangement.spacedBy(GlassTabRowDefaults.TabGap),
            modifier = Modifier.fillMaxWidth().selectableGroup().onGloballyPositioned { coordinates = it }
                .pointerInput(list, rtl) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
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
                    label = item.name,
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
    label: String,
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
    Box(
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
        contentAlignment = Alignment.Center,
    ) {
        // 预留选中态文字宽度，切换标签时不挤动相邻的拖动目标。
        if (!selected) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {}.drawWithContent {},
            )
        }
        Text(
            text = label,
            color = remember { ColorProducer { text.value } },
            style = if (selected) MiuixTheme.textStyles.subtitle else MiuixTheme.textStyles.body2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
