package com.quenan.duji.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.day.DaySort
import com.quenan.duji.data.day.DaySortDirection
import com.quenan.duji.data.day.DaySortField
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DaySortButton(anchor: GlassPopupAnchor, onClick: () -> Unit) {
    TopBarIconButton(
        icon = MiuixIcons.Symbol.Sort1,
        contentDescription = stringResource(R.string.sort_days),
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
internal fun BoxScope.DaySortMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    sort: DaySort,
    onFieldChange: (DaySortField) -> Unit,
    onDirectionChange: (DaySortDirection) -> Unit,
) {
    val ascending = stringResource(R.string.sort_ascending)
    val descending = stringResource(R.string.sort_descending)
    val sortOrder = stringResource(R.string.sort_order)
    val sortBy = stringResource(R.string.sort_by)
    val name = stringResource(R.string.sort_by_name)
    val date = stringResource(R.string.sort_by_date)
    val entries = remember(sort, ascending, descending, sortOrder, sortBy, name, date, onFieldChange, onDirectionChange) {
        listOf(
            DayMenuGroup(
                items = listOf(
                    DayMenuItem(
                        text = sortOrder,
                        icon = MiuixIcons.Symbol.Sort1,
                        summary = if (sort.direction == DaySortDirection.ASCENDING) ascending else descending,
                        children = listOf(
                            DayMenuItem(
                                text = ascending,
                                selected = sort.direction == DaySortDirection.ASCENDING,
                                onClick = { onDirectionChange(DaySortDirection.ASCENDING) },
                            ),
                            DayMenuItem(
                                text = descending,
                                selected = sort.direction == DaySortDirection.DESCENDING,
                                onClick = { onDirectionChange(DaySortDirection.DESCENDING) },
                            ),
                        ),
                    ),
                    DayMenuItem(
                        text = sortBy,
                        icon = MiuixIcons.Symbol.Filter,
                        summary = if (sort.field == DaySortField.NAME) name else date,
                        children = listOf(
                            DayMenuItem(
                                text = name,
                                selected = sort.field == DaySortField.NAME,
                                onClick = { onFieldChange(DaySortField.NAME) },
                            ),
                            DayMenuItem(
                                text = date,
                                selected = sort.field == DaySortField.DATE,
                                onClick = { onFieldChange(DaySortField.DATE) },
                            ),
                        ),
                    ),
                ),
            ),
        )
    }
    DayDropdownMenu(
        show = expanded,
        onDismissRequest = onDismissRequest,
        anchor = anchor,
        anchorContent = {
            Icon(
                imageVector = remember { MiuixIcons.Symbol.Sort1.toImageVector() },
                contentDescription = stringResource(R.string.sort_days),
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        },
        entries = entries,
        backdrop = backdrop,
    )
}
