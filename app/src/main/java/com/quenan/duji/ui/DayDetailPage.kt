package com.quenan.duji.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope

@Composable
internal fun DayDetailPage(
    viewModel: DayDetailViewModel,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onBusyChange: (Boolean) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val deleteState by viewModel.deleteState.collectAsStateWithLifecycle()
    val busy = saveState == DaySaveState.SAVING || deleteState == DayDeleteState.DELETING ||
        deleteState == DayDeleteState.DELETED
    SideEffect { onBusyChange(busy) }
    DisposableEffect(Unit) { onDispose { onBusyChange(false) } }
    BackHandler(enabled = busy) {}
    val transition = LocalNavTransitionScope.current
    val anchor = rememberGlassPopupAnchor()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }
    var overlay by rememberSaveable { mutableIntStateOf(0) }
    var overlayVisible by rememberSaveable { mutableStateOf(false) }
    var retainedState by remember { mutableStateOf(state) }
    SideEffect { if (state.event != null) retainedState = state }
    val displayState = if (state.event == null && (
        deleteState == DayDeleteState.DELETING || deleteState == DayDeleteState.DELETED
    )) retainedState else state
    val event = displayState.event
    val saved = stringResource(R.string.event_updated)
    val saveFailed = stringResource(R.string.day_save_failed)
    val deleteFailed = stringResource(R.string.day_delete_failed)
    LaunchedEffect(saveState) {
        if (saveState == DaySaveState.SAVED) {
            if (overlayVisible) overlayVisible = false
            else {
                overlay = 0
                viewModel.resetSaveState()
                snackbar.showSnackbar(saved)
            }
        }
        if (saveState == DaySaveState.ERROR && overlay == 2) snackbar.showSnackbar(saveFailed)
    }
    LaunchedEffect(deleteState) {
        when (deleteState) {
            DayDeleteState.DELETED -> if (overlayVisible) overlayVisible = false else onDeleted()
            DayDeleteState.ERROR -> snackbar.showSnackbar(deleteFailed)
            else -> Unit
        }
    }
    fun openOverlay(value: Int) {
        if (busy || event == null) return
        menuExpanded = false
        viewModel.resetSaveState()
        overlay = value
        overlayVisible = true
    }
    val dismiss: () -> Unit = { if (!busy) overlayVisible = false }
    val finishOverlay: () -> Unit = {
        overlay = 0
        if (deleteState == DayDeleteState.DELETED) onDeleted()
        else if (saveState == DaySaveState.SAVED) scope.launch { snackbar.showSnackbar(saved) }
        viewModel.resetSaveState()
    }
    PageScaffold(
        title = stringResource(R.string.those_days),
        compactTitle = true,
        verticalArrangement = Arrangement.Center,
        navigationIcon = { BackNavigationIcon { if (!busy) onBack() } },
        actions = { DayMoreButton(anchor) { if (!busy && event != null) menuExpanded = true } },
        topLayer = { backdrop ->
            DayDetailMenu(
                show = menuExpanded,
                anchor = anchor,
                backdrop = backdrop,
                onDismiss = { menuExpanded = false },
                onEdit = { openOverlay(1) },
                onAppearance = { openOverlay(2) },
                onDelete = { openOverlay(3) },
            )
            if (event != null) {
                when (overlay) {
                    1 -> AddDaySheet(
                        show = overlayVisible,
                        backdrop = backdrop,
                        saveState = saveState,
                        preparationAllowed = { !transition.isRunning },
                        onDismiss = dismiss,
                        onDismissFinished = finishOverlay,
                        onConfirm = viewModel::update,
                        initialDraft = event.draft,
                    )
                    2 -> DayColorPicker(
                        show = overlayVisible,
                        backdrop = backdrop,
                        initialColor = event.draft.color,
                        onDismiss = dismiss,
                        onDismissFinished = finishOverlay,
                        onConfirm = viewModel::updateColor,
                        saving = busy,
                    )
                    3 -> GlassDialog(
                        show = overlayVisible,
                        backdrop = backdrop,
                        title = stringResource(R.string.delete_day),
                        summary = stringResource(R.string.delete_day_confirmation, event.draft.name),
                        onDismissRequest = dismiss,
                        onDismissFinished = finishOverlay,
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(UiSpacing.itemGap)) {
                            GlassDialogButton(onClick = dismiss, enabled = !busy, modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.cancel))
                            }
                            GlassDialogButton(
                                onClick = viewModel::delete,
                                enabled = !busy,
                                role = GlassDialogButtonRole.Destructive,
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(if (busy) R.string.deleting_day else R.string.delete_day)) }
                        }
                    }
                }
            }
            SnackbarHost(
                state = snackbar,
                modifier = Modifier.align(Alignment.BottomCenter).padding(UiSpacing.pageHorizontal).navigationBarsPadding(),
            )
        },
    ) {
        item {
            when {
                event != null -> DayDetailCard(event, displayState.occurrenceEpochDay, displayState.environment)
                state.loading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                else -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (state.failed) TextButton(text = stringResource(R.string.day_read_failed), onClick = viewModel::retry)
                    else Text(stringResource(R.string.day_not_found))
                }
            }
        }
    }
}
