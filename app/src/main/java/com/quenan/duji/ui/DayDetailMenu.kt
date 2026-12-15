package com.quenan.duji.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DayMoreButton(anchor: GlassPopupAnchor, onClick: () -> Unit) {
    TopBarIconButton(
        icon = MiuixIcons.Symbol.More,
        contentDescription = stringResource(R.string.more),
        onClick = onClick,
        iconModifier = Modifier.glassPopupAnchorContent(anchor),
        modifier = Modifier.glassPopupAnchor(
            anchor, cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2, floating = true,
        ),
    )
}

@Composable
internal fun BoxScope.DayDetailMenu(
    show: Boolean,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    unit: DayDetailUnit,
    onUnitChange: (DayDetailUnit) -> Unit,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAppearance: () -> Unit,
    onDelete: () -> Unit,
    controlColor: Color? = null,
) {
    GlassIconDropdownMenu(
        show = show,
        onDismissRequest = onDismiss,
        anchor = anchor,
        anchorContent = {
            Icon(
                imageVector = remember { MiuixIcons.Symbol.More.toImageVector() },
                contentDescription = stringResource(R.string.more),
                tint = controlColor ?: MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        },
        entries = listOf(DropdownEntry(items = listOf(
            DropdownItem(text = stringResource(R.string.edit_day), onClick = onEdit),
            DropdownItem(text = stringResource(R.string.appearance), onClick = onAppearance),
            DropdownItem(
                text = stringResource(R.string.day_detail_view),
                summary = stringResource(unit.title),
                children = DayDetailUnit.entries.map { option ->
                    DropdownItem(
                        text = stringResource(option.title),
                        selected = unit == option,
                        onClick = { onUnitChange(option) },
                    )
                },
            ),
            DropdownItem(text = stringResource(R.string.delete_day), onClick = onDelete),
        ))),
        backdrop = backdrop,
        collapseOnSelection = true,
    )
}
