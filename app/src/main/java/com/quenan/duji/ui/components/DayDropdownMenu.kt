package com.quenan.duji.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import com.quenan.duji.ui.theme.StatusColors
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassSecondaryPopup
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.layout.CascadingPopupDefaults
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class DayMenuItem(
    val text: String,
    val icon: VariableSymbol? = null,
    val selected: Boolean = false,
    val onClick: () -> Unit = {},
    val summary: String? = null,
    val children: List<DayMenuItem> = emptyList(),
    val destructive: Boolean = false,
)

internal data class DayMenuGroup(val items: List<DayMenuItem>)

@Composable
internal fun BoxScope.DayDropdownMenu(
    show: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    entries: List<DayMenuGroup>,
    backdrop: Backdrop?,
) {
    var opened by remember { mutableStateOf(false) }
    if (show) opened = true
    if (!opened) return
    var menuShown by remember { mutableStateOf(false) }
    var submenuShown by remember { mutableStateOf(false) }
    var submenuPath by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var submenuBounds by remember { mutableStateOf(Rect.Zero) }
    var sizing by remember { mutableStateOf(GlassPopupSizing()) }
    val density = LocalDensity.current
    val arrow = animateFloatAsState(
        targetValue = if (submenuShown) CascadingPopupDefaults.arrowRotation(LocalLayoutDirection.current) else 0f,
        animationSpec = CascadingPopupDefaults.arrowSpring(submenuShown),
    )
    LaunchedEffect(show) {
        menuShown = show
        if (!show) submenuShown = false
    }
    val primaryBackdrop = rememberLayerBackdrop()
    val secondaryBackdrop = remember(backdrop, primaryBackdrop) {
        backdrop?.let { scene ->
            object : Backdrop {
                override val isCoordinatesDependent = true
                override val offsetResidualX: Float get() = scene.offsetResidualX
                override val offsetResidualY: Float get() = scene.offsetResidualY

                override fun DrawScope.drawBackdrop(
                    density: Density, coordinates: LayoutCoordinates?,
                    layerBlock: (GraphicsLayerScope.() -> Unit)?, downscaleFactor: Float,
                ) {
                    with(scene) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
                    with(primaryBackdrop) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
                }
            }
        }
    }
    Box(Modifier.matchParentSize().then(if (submenuPath != null) Modifier.layerBackdrop(primaryBackdrop) else Modifier)) {
        GlassTransformPopup(
            show = menuShown, onDismissRequest = onDismissRequest,
            anchor = anchor, backdrop = backdrop, anchorContent = anchorContent,
            stacked = submenuShown,
            onMeasured = { size -> sizing = sizing.copy(minWidth = with(density) { size.width.toDp() }) },
        ) {
            entries.forEachIndexed { groupIndex, group ->
                group.items.forEachIndexed { itemIndex, item ->
                    var bounds by remember { mutableStateOf(Rect.Zero) }
                    DayMenuRow(
                        item = item,
                        arrowRotation = { if (submenuPath == groupIndex to itemIndex) arrow.value else 0f },
                        modifier = Modifier.onGloballyPositioned { if (submenuPath == null) bounds = it.boundsInWindow() },
                        onClick = {
                            if (item.children.isNotEmpty()) {
                                submenuBounds = bounds
                                submenuPath = groupIndex to itemIndex
                                submenuShown = true
                            } else {
                                item.onClick()
                                onDismissRequest()
                            }
                        },
                    )
                }
                if (groupIndex < entries.lastIndex) DayMenuDivider()
            }
        }
    }
    val parent = submenuPath?.let { entries.getOrNull(it.first)?.items?.getOrNull(it.second) }
    if (parent != null) {
        GlassSecondaryPopup(
            show = menuShown && submenuShown, onDismissRequest = { submenuShown = false },
            anchorBounds = submenuBounds, backdrop = secondaryBackdrop,
            materialAnchor = anchor, sizing = sizing,
            onDismissFinished = { submenuPath = null },
        ) {
            DayMenuRow(
                item = parent.copy(children = emptyList()),
                onClick = { submenuShown = false },
            )
            parent.children.forEach { item ->
                DayMenuRow(item, onClick = {
                    item.onClick()
                    submenuShown = false
                    onDismissRequest()
                })
            }
        }
    }
}

@Composable
private fun DayMenuRow(
    item: DayMenuItem,
    modifier: Modifier = Modifier,
    arrowRotation: () -> Float = { 0f },
    onClick: () -> Unit,
) {
    GlassPopupItem(
        text = item.text, icon = remember(item.icon) { item.icon?.toImageVector() },
        summary = item.summary, selected = item.selected,
        showArrow = item.children.isNotEmpty(), arrowRotation = arrowRotation, modifier = modifier,
        contentColor = if (item.destructive) StatusColors.danger() else MiuixTheme.colorScheme.onSurfaceContainer,
        onClick = onClick,
    )
}

@Composable
private fun DayMenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(
            horizontal = GlassPopupDefaults.DividerPaddingHorizontal,
            vertical = GlassPopupDefaults.DividerPaddingVertical,
        ),
        thickness = GlassPopupDefaults.DividerThickness,
    )
}
