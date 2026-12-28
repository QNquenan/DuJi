package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Unpin
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CheckInPage(
    viewModel: CheckInViewModel,
    selection: CheckInTabSelection?,
    onLongPress: (CheckInTabSelection) -> Unit,
    workState: MainPageWorkState,
    bottomBarPadding: PaddingValues,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWhenMainPageIdle(workState)
    val page = state
    val selected = page?.selected
    val calendar = if (selected != null) rememberCheckInCalendar(page.today) else null
    val reveal = if (selected != null) rememberCardSwitchReveal(selected.id) else null
    val anchor = rememberGlassPopupAnchor()
    var expanded by remember { mutableStateOf(false) }
    var pendingPin by remember { mutableStateOf<CheckInItem?>(null) }
    val context = LocalContext.current
    LaunchedEffect(viewModel, context) {
        viewModel.messages.collect { context.showToast(context.getString(it)) }
    }
    PageScaffold(
        title = stringResource(R.string.check_in),
        bottomBarPadding = bottomBarPadding,
        navigationIcon = {
            TopBarIconButton(MiuixIcons.Symbol.Settings, stringResource(R.string.settings), onOpenSettings)
        },
        actions = { if (selected != null) DayMoreButton(anchor) { expanded = true } },
        topLayer = { backdrop ->
            DayDropdownMenu(
                show = expanded,
                onDismissRequest = { expanded = false },
                onDismissFinished = {
                    pendingPin?.let { viewModel.setPinned(it.id, !it.pinned) }
                    pendingPin = null
                },
                anchor = anchor,
                backdrop = backdrop,
                anchorContent = {
                    Icon(
                        imageVector = remember { MiuixIcons.Symbol.More.toImageVector() },
                        contentDescription = stringResource(R.string.more),
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                },
                entries = listOf(DayMenuGroup(listOf(
                    DayMenuItem(
                        text = stringResource(if (selected?.pinned == true) R.string.unpin_item else R.string.pin_item),
                        icon = if (selected?.pinned == true) MiuixIcons.Symbol.Unpin else MiuixIcons.Symbol.Pin,
                        enabled = selected != null,
                        onClick = { pendingPin = selected },
                    ),
                    DayMenuItem(
                        text = stringResource(R.string.modify_check_in),
                        icon = MiuixIcons.Symbol.Edit,
                        enabled = selected != null,
                        onClick = { viewModel.openDialog(CheckInAction.EDIT, selected) },
                    ),
                    DayMenuItem(
                        text = stringResource(R.string.delete_day),
                        icon = MiuixIcons.Symbol.Delete,
                        destructive = true,
                        enabled = selected != null,
                        onClick = { viewModel.openDialog(CheckInAction.DELETE, selected) },
                    ),
                ))),
            )
            CheckInDialog(viewModel, backdrop)
            if (calendar != null) CheckInMonthDialog(calendar, backdrop)
        },
    ) {
        if (page == null || page.failed) {
            item(key = "check_in_status", contentType = "check_in_status") {
                Box(Modifier.fillMaxWidth().fillParentMaxHeight(0.6f), contentAlignment = Alignment.Center) {
                    if (page == null) CircularProgressIndicator()
                    else TextButton(text = stringResource(R.string.check_in_read_failed), onClick = viewModel::retry)
                }
            }
            return@PageScaffold
        }
        if (selected == null || calendar == null) {
            emptyState(
                title = R.string.check_in_empty,
                description = R.string.check_in_empty_description,
                icon = MiuixIcons.Symbol.Ok,
            )
            return@PageScaffold
        }
        item(key = "check_in_tabs", contentType = "check_in_tabs") {
            CheckInTabRow(
                items = page.items,
                selectedId = selected.id,
                selection = selection,
                onSelect = viewModel::select,
                onLongPress = onLongPress,
                onReorder = viewModel::reorder,
            )
        }
        checkInCalendar(calendar, page.today, page.history.days, reveal)
        item(key = "check_in_button", contentType = "check_in_button") {
            TextButton(
                text = stringResource(if (page.checkedToday) R.string.check_in_done else R.string.check_in_today),
                onClick = { viewModel.checkIn(selected.id) },
                enabled = !page.checkedToday,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
                    .padding(bottom = UiSpacing.cardGap).dayRowReveal(reveal, index = 1),
            )
        }
        checkInStatistics(calendar, page.today, page.history, reveal)
        checkInHeatmap(page.today, page.history, reveal)
    }
}
