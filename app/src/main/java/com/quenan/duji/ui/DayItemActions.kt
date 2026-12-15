package com.quenan.duji.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.day.DayListItem
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassPopup
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.symbol.toImageVector

internal data class DayItemMenuTarget(val event: DayListItem, val bounds: Rect)

@Composable
internal fun BoxScope.DayItemMenu(
    target: DayItemMenuTarget?,
    show: Boolean,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onAction: (Long, DayItemAction) -> Unit,
) {
    if (target == null) return
    var menuShown by remember { mutableStateOf(false) }
    LaunchedEffect(show) { menuShown = show }
    GlassPopup(
        show = menuShown,
        onDismissRequest = onDismiss,
        anchorBounds = Rect(target.bounds.center, target.bounds.center),
        backdrop = backdrop,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlassPopupItem(
            text = stringResource(R.string.edit_day),
            icon = remember { MiuixIcons.Symbol.Edit.toImageVector() },
            onClick = { onDismiss(); onAction(target.event.id, DayItemAction.EDIT) },
        )
        GlassPopupItem(
            text = stringResource(R.string.delete_day),
            icon = remember { MiuixIcons.Symbol.Delete.toImageVector() },
            contentColor = StatusColors.danger(),
            onClick = { onDismiss(); onAction(target.event.id, DayItemAction.DELETE) },
        )
    }
}

@Composable
internal fun BoxScope.DayItemActionOverlays(
    viewModel: DayViewModel,
    backdrop: Backdrop?,
    preparationAllowed: () -> Boolean,
) {
    val state by viewModel.itemAction.collectAsStateWithLifecycle()
    val event = state.event
    var show by remember(event?.id, state.action) { mutableStateOf(event != null) }
    val completed = state.saveState == DaySaveState.SAVED || state.deleteState == DayDeleteState.DELETED
    val busy = state.busy || completed
    BackHandler(enabled = busy) {}
    val context = LocalContext.current
    val saved = stringResource(R.string.event_updated)
    val deleted = stringResource(R.string.event_deleted)
    val readFailed = stringResource(R.string.day_read_failed)
    val deleteFailed = stringResource(R.string.day_delete_failed)
    LaunchedEffect(completed) { if (completed) show = false }
    LaunchedEffect(state.loadFailed) {
        if (state.loadFailed) {
            viewModel.closeItemAction()
            context.showToast(readFailed)
        }
    }
    LaunchedEffect(state.deleteState) {
        if (state.deleteState == DayDeleteState.ERROR) context.showToast(deleteFailed)
    }
    val dismiss: () -> Unit = { if (!busy) show = false }
    val finish: () -> Unit = {
        viewModel.closeItemAction()
        if (completed) context.showToast(if (state.saveState == DaySaveState.SAVED) saved else deleted)
    }
    if (event != null) {
        when (state.action) {
            DayItemAction.EDIT -> AddDaySheet(
                show = show,
                backdrop = backdrop,
                saveState = state.saveState,
                preparationAllowed = preparationAllowed,
                onDismiss = dismiss,
                onDismissFinished = finish,
                onConfirm = viewModel::updateItem,
                initialDraft = event.draft,
            )
            DayItemAction.DELETE -> GlassDialog(
                show = show,
                backdrop = backdrop,
                title = stringResource(R.string.delete_day),
                summary = stringResource(R.string.delete_day_confirmation, event.draft.name),
                onDismissRequest = dismiss,
                onDismissFinished = finish,
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(UiSpacing.itemGap)) {
                    GlassDialogButton(onClick = dismiss, enabled = !busy, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.cancel))
                    }
                    GlassDialogButton(
                        onClick = viewModel::deleteItem,
                        enabled = !busy,
                        role = GlassDialogButtonRole.Destructive,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(if (state.busy) R.string.deleting_day else R.string.delete_day),
                            color = StatusColors.danger(),
                        )
                    }
                }
            }
            null -> Unit
        }
    }
}
