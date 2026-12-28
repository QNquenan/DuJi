package com.quenan.duji.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.settings.DayViewMode
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.theme.MiuixTheme

@get:DrawableRes
private val DayViewMode.iconRes: Int
    get() = when (this) {
        DayViewMode.LIST -> R.drawable.kubai_line_layout_list
        DayViewMode.CALENDAR -> R.drawable.kubai_line_calendar_days
    }

@Composable
internal fun DayViewButton(anchor: GlassPopupAnchor, mode: DayViewMode, onClick: () -> Unit) {
    TopBarIconButton(
        icon = mode.iconRes,
        contentDescription = stringResource(R.string.days_view),
        onClick = onClick,
        iconModifier = Modifier.glassPopupAnchorContent(anchor),
        modifier = Modifier.glassPopupAnchor(
            anchor = anchor,
            cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
            floating = true,
        ),
    )
}

@Composable
internal fun BoxScope.DayViewMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    mode: DayViewMode,
    onModeChange: (DayViewMode) -> Unit,
) {
    DayDropdownMenu(
        show = expanded,
        onDismissRequest = onDismissRequest,
        anchor = anchor,
        anchorContent = {
            Icon(
                painter = painterResource(mode.iconRes),
                contentDescription = stringResource(R.string.days_view),
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        },
        entries = listOf(DayMenuGroup(items = listOf(
            DayMenuItem(
                text = stringResource(R.string.days_view_list),
                icon = DayViewMode.LIST.iconRes,
                selected = mode == DayViewMode.LIST,
                onClick = { onModeChange(DayViewMode.LIST) },
            ),
            DayMenuItem(
                text = stringResource(R.string.days_view_calendar),
                icon = DayViewMode.CALENDAR.iconRes,
                selected = mode == DayViewMode.CALENDAR,
                onClick = { onModeChange(DayViewMode.CALENDAR) },
            ),
        ))),
        backdrop = backdrop,
    )
}
