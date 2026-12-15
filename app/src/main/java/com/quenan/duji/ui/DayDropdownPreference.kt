package com.quenan.duji.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.glassPopupAnchorValue
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.PopupLayout

@Composable
internal fun DayDropdownPreference(
    items: List<String>,
    icons: List<VariableSymbol>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    title: String,
    backdrop: Backdrop?,
    enabled: Boolean = true,
    renderInRootScaffold: Boolean = true,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    val mounted = remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val anchor = rememberGlassPopupAnchor()
    val haptics = LocalHapticFeedback.current
    val actionColor = if (enabled) MiuixTheme.colorScheme.onSurfaceVariantActions else MiuixTheme.colorScheme.disabledOnSecondaryVariant
    fun setExpanded(value: Boolean) {
        expanded = value
        if (value) mounted.value = true
        onExpandedChange(value)
    }
    LaunchedEffect(enabled) { if (!enabled && expanded) setExpanded(false) }
    BasicComponent(
        title = title, enabled = enabled && items.isNotEmpty(), role = Role.DropdownList,
        holdDownState = mounted.value,
        onClick = {
            setExpanded(!expanded)
            if (expanded) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        },
        endActions = {
            Row(
                modifier = Modifier.glassPopupAnchorValue(anchor).onGloballyPositioned { bounds = it.boundsInWindow() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = items.getOrNull(selectedIndex).orEmpty(),
                    modifier = Modifier.padding(end = 8.dp).weight(1f, fill = false),
                    fontSize = MiuixTheme.textStyles.body2.fontSize, color = actionColor,
                )
                DropdownArrowEndAction(actionColor)
            }
        },
    )
    if (!mounted.value) return
    PopupLayout(
        visible = mounted, enableWindowDim = false, enableBackHandler = false,
        enterTransition = EnterTransition.None, exitTransition = ExitTransition.None,
        renderInRootScaffold = renderInRootScaffold,
    ) {
        Box(Modifier.fillMaxSize()) {
            GlassDropdownPopup(
                show = expanded && enabled, onDismissRequest = { setExpanded(false) },
                anchorBounds = bounds, backdrop = backdrop, anchor = anchor,
            ) {
                DisposableEffect(Unit) {
                    onDispose { mounted.value = false }
                }
                items.forEachIndexed { index, item ->
                    val symbol = icons[index]
                    GlassPopupItem(
                        text = item, icon = remember(symbol) { symbol.toImageVector() },
                        selected = selectedIndex == index,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            setExpanded(false)
                            onSelectedIndexChange(index)
                        },
                    )
                }
            }
        }
    }
}
