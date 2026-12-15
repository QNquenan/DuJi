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
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Background
import top.yukonga.miuix.kmp.icon.symbol.Date
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Months
import top.yukonga.miuix.kmp.icon.symbol.Weeks
import top.yukonga.miuix.kmp.icon.symbol.Years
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
    DayDropdownMenu(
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
        entries = listOf(DayMenuGroup(items = listOf(
            DayMenuItem(text = stringResource(R.string.edit_day), icon = MiuixIcons.Symbol.Edit, onClick = onEdit),
            DayMenuItem(text = stringResource(R.string.appearance), icon = MiuixIcons.Symbol.Background, onClick = onAppearance),
            DayMenuItem(
                text = stringResource(R.string.day_detail_view),
                icon = MiuixIcons.Symbol.GridView,
                summary = stringResource(unit.title),
                children = DayDetailUnit.entries.map { option ->
                    DayMenuItem(
                        text = stringResource(option.title),
                        icon = when (option) {
                            DayDetailUnit.YEARS -> MiuixIcons.Symbol.Years
                            DayDetailUnit.MONTHS -> MiuixIcons.Symbol.Months
                            DayDetailUnit.WEEKS -> MiuixIcons.Symbol.Weeks
                            DayDetailUnit.DAYS -> MiuixIcons.Symbol.Date
                        },
                        selected = unit == option,
                        onClick = { onUnitChange(option) },
                    )
                },
            ),
            DayMenuItem(text = stringResource(R.string.delete_day), icon = MiuixIcons.Symbol.Delete, destructive = true, onClick = onDelete),
        ))),
        backdrop = backdrop,
    )
}
