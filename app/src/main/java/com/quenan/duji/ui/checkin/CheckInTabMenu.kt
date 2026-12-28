package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit

private const val TabExpandedScale = 1.05f

internal fun Modifier.checkInTabBlur(selection: CheckInTabSelection?): Modifier =
    if (selection == null) this else clearAndSetSemantics {}.graphicsLayer {
        val radius = UiSpacing.dayShortcutBlur.toPx() * selection.focus.value
        renderEffect = if (radius > 0.01f) BlurEffect(radius, radius, TileMode.Clamp) else null
    }

@Composable
internal fun CheckInTabMenu(
    selection: CheckInTabSelection,
    viewModel: CheckInViewModel,
    backdrop: Backdrop?,
    onDismissFinished: () -> Unit,
) {
    val density = LocalDensity.current
    val scale = remember { Animatable(1f) }
    val settle = remember { Animatable(0f) }
    val dragging = selection.dragging
    val closing = selection.closing
    LaunchedEffect(selection, dragging, closing) {
        coroutineScope {
            launch { selection.focus.animateTo(if (closing || dragging) 0f else 1f, tween(if (dragging) 120 else 250)) }
            launch { scale.animateTo(if (closing) 1f else TabExpandedScale, tween(if (closing) 180 else 120)) }
            if (closing && dragging) launch { settle.animateTo(1f, tween(180)) }
        }
        if (closing) {
            onDismissFinished()
            selection.action?.invoke()
        }
    }
    LaunchedEffect(selection, dragging, closing) {
        if (dragging && !closing) selection.autoScroll(with(density) { UiSpacing.section.toPx() })
    }
    PageBackHandler(enabled = true) { selection.dismiss() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        Box(Modifier.fillMaxSize().clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { selection.dismiss() },
        ))
        val bounds = selection.bounds.translate(-origin)
        CheckInTab(
            item = selection.item,
            selected = selection.selected,
            backdrop = backdrop,
            onClick = { selection.dismiss() },
            modifier = Modifier.align(AbsoluteAlignment.TopLeft)
                .absoluteOffset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    val x = selection.translation
                    translationX = if (closing) x + (selection.destination() - x) * settle.value else x
                }
                .pointerInput(selection) {
                    awaitEachGesture {
                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                        trackCheckInDrag(selection, down.id)
                        if (!selection.dragging) selection.dismiss()
                    }
                },
        )
        if (!dragging) {
            ItemShortcutToolbar(bounds, TabExpandedScale, buttonCount = 3, backdrop, progress = { selection.focus.value }) {
                PinShortcutButton(selection.item.pinned, !closing) { pinned ->
                    selection.dismiss { viewModel.setPinned(selection.item.id, pinned) }
                }
                ItemShortcutButton(MiuixIcons.Symbol.Edit, stringResource(R.string.modify_check_in), !closing) {
                    selection.dismiss { viewModel.openDialog(CheckInAction.EDIT, selection.item) }
                }
                ItemShortcutButton(MiuixIcons.Symbol.Delete, stringResource(R.string.delete_day), !closing, destructive = true) {
                    selection.dismiss { viewModel.openDialog(CheckInAction.DELETE, selection.item) }
                }
            }
        }
    }
}
