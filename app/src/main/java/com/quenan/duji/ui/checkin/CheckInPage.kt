package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassMotion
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
    val transition = if (selected != null) rememberItemTransition(selected.id) else Modifier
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
                actionLabel = R.string.add_check_in,
                onAction = { viewModel.openDialog(CheckInAction.CREATE) },
            )
            return@PageScaffold
        }
        item(key = "check_in_space", contentType = "spacer") { Spacer(Modifier.height(UiSpacing.cardGap)) }
        item(key = "check_in_tabs", contentType = "check_in_tabs") {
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
        checkInCalendar(calendar, page.today, page.history.days, transition)
        item(key = "check_in_button", contentType = "check_in_button") {
            TextButton(
                text = stringResource(if (page.checkedToday) R.string.check_in_done else R.string.check_in_today),
                onClick = { viewModel.checkIn(selected.id) },
                enabled = !page.checkedToday,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal)
                    .padding(bottom = UiSpacing.cardGap).then(transition),
            )
        }
        checkInStatistics(calendar, page.today, page.history, transition)
        checkInHeatmap(page.today, page.history, transition)
    }
}

@Composable
private fun rememberItemTransition(itemId: Long): Modifier {
    val progress = remember { Animatable(1f) }
    var previousId by remember { mutableLongStateOf(itemId) }
    LaunchedEffect(itemId) {
        if (itemId == previousId) return@LaunchedEffect
        previousId = itemId
        progress.snapTo(0f)
        progress.animateTo(1f, GlassMotion.navContentFloat())
    }
    return remember(progress) {
        Modifier.graphicsLayer {
            val remaining = 1f - progress.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = 1f - 0.6f * remaining
            translationY = UiSpacing.compactGap.toPx() * remaining
        }
    }
}
