package com.quenan.duji.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import com.quenan.duji.ui.theme.StatusColors
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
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
    GlassIconDropdownMenu(
        show = show,
        onDismissRequest = onDismissRequest,
        anchor = anchor,
        anchorContent = anchorContent,
        entries = entries.map { group ->
            DropdownEntry(group.items.map { it.toDropdownItem(includeIcon = true) })
        },
        backdrop = backdrop,
    )
}

private fun DayMenuItem.toDropdownItem(includeIcon: Boolean): DropdownItem = DropdownItem(
    text = text,
    selected = selected,
    summary = summary,
    icon = icon?.takeIf { includeIcon }?.let { symbol ->
        { modifier ->
            Icon(
                imageVector = symbol.toImageVector(),
                contentDescription = null,
                modifier = modifier,
                tint = if (destructive) StatusColors.danger() else MiuixTheme.colorScheme.onSurfaceContainer,
            )
        }
    },
    children = children.takeIf { it.isNotEmpty() }?.map { it.toDropdownItem(includeIcon = false) },
    onClick = onClick,
)
