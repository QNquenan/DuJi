package com.quenan.duji.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import java.time.YearMonth
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CheckInPage(
    viewModel: CheckInViewModel,
    workState: MainPageWorkState,
    bottomBarPadding: PaddingValues,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWhenMainPageIdle(workState)
    val page = state
    val selected = page?.selected
    val calendar = if (selected != null) rememberCheckInCalendar(page.today) else null
    val anchor = rememberGlassPopupAnchor()
    var expanded by remember { mutableStateOf(false) }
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
            if (calendar != null) CheckInDateDialog(calendar, backdrop)
        },
    ) {
        if (page == null || page.failed) {
            item {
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
                actionLabel = R.string.add_check_in,
                onAction = { viewModel.openDialog(CheckInAction.CREATE) },
            )
            return@PageScaffold
        }
        item { Spacer(Modifier.height(UiSpacing.cardGap)) }
        item(key = "check_in_tabs") {
            val tabBackdrop = rememberBlurBackdrop()
            Box(Modifier.fillMaxWidth().padding(bottom = UiSpacing.cardGap)) {
                Box(Modifier.matchParentSize().pageBackdrop(tabBackdrop))
                GlassScrollableTabRow(
                    tabs = remember(page.items) { page.items.map { it.name } },
                    selectedIndex = page.selectedIndex,
                    onSelect = { viewModel.select(page.items[it].id) },
                    backdrop = tabBackdrop,
                    contentPadding = PaddingValues(horizontal = UiSpacing.pageHorizontal),
                    colors = GlassTabRowDefaults.primaryColors(
                        selectedContainerColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.85f),
                    ),
                )
            }
        }
        val history = page.history
        checkInCalendar(calendar, page.today, history.days)
        groupedCardItems(listOf(
            DayCardItem("check_in_stats") {
                val month = calendar.month
                CheckInCountRow(
                    firstLabel = stringResource(
                        if (month == YearMonth.from(page.today)) R.string.check_in_this_month
                        else R.string.check_in_selected_month,
                    ),
                    firstCount = history.countIn(month),
                    secondLabel = stringResource(R.string.check_in_total),
                    secondCount = history.days.size,
                    modifier = Modifier.padding(top = UiSpacing.cardContent),
                )
            },
            DayCardItem("check_in_streaks") {
                CheckInCountRow(
                    firstLabel = stringResource(R.string.check_in_streak),
                    firstCount = history.currentStreak,
                    secondLabel = stringResource(R.string.check_in_longest_streak),
                    secondCount = history.longestStreak,
                    modifier = Modifier.padding(vertical = UiSpacing.cardContent),
                )
            },
        ))
        item(key = "check_in_button") {
            TextButton(
                text = stringResource(if (page.checkedToday) R.string.check_in_done else R.string.check_in_today),
                onClick = { viewModel.checkIn(selected.id) },
                enabled = !page.checkedToday,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal),
            )
        }
    }
}

@Composable
private fun CheckInCountRow(
    firstLabel: String,
    firstCount: Int,
    secondLabel: String,
    secondCount: Int,
    modifier: Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = UiSpacing.cardContent),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckInCount(firstLabel, firstCount, Modifier.weight(1f))
        VerticalDivider(Modifier.height(UiSpacing.checkInDaySize))
        CheckInCount(secondLabel, secondCount, Modifier.weight(1f))
    }
}

@Composable
private fun CheckInCount(label: String, days: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        Spacer(Modifier.height(UiSpacing.compactGap))
        Text(
            text = pluralStringResource(R.plurals.check_in_days, days, days),
            style = MiuixTheme.textStyles.title2,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
