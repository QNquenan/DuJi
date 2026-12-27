package com.quenan.duji.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.people.toDraft
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole

@Composable
internal fun PersonActionOverlays(viewModel: PersonActionViewModel, backdrop: Backdrop?) {
    val state by viewModel.itemAction.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val successMessage = stringResource(when (state.action) {
        PersonItemAction.CREATE -> R.string.person_created
        PersonItemAction.DELETE -> R.string.person_deleted
        else -> R.string.person_updated
    })
    val deleteFailed = stringResource(R.string.person_delete_failed)
    var show by remember(state.action, state.person?.id) { mutableStateOf(state.action != null) }
    val busy = state.busy || state.completed
    PageBackHandler(enabled = busy) {}
    LaunchedEffect(state.completed) { if (state.completed) show = false }
    LaunchedEffect(state.deleteState) {
        if (state.deleteState == PersonDeleteState.ERROR) context.showToast(deleteFailed)
    }
    val dismiss: () -> Unit = { if (!busy) show = false }
    val finish: () -> Unit = {
        if (state.completed) context.showToast(successMessage)
        viewModel.closeAction()
    }
    when (state.action) {
        PersonItemAction.CREATE, PersonItemAction.EDIT -> key(state.action, state.person?.id) {
            AddPersonSheet(
                show = show,
                backdrop = backdrop,
                saveState = state.saveState,
                avatarStore = viewModel.avatarStore,
                onDismiss = dismiss,
                onConfirm = { if (show) viewModel.save(it) },
                onDismissFinished = finish,
                initialDraft = state.person?.toDraft(),
            )
        }
        PersonItemAction.DELETE -> GlassDialog(
            show = show,
            backdrop = backdrop,
            title = stringResource(R.string.delete_person),
            summary = stringResource(R.string.delete_person_confirmation, state.person?.name.orEmpty()),
            onDismissRequest = dismiss,
            onDismissFinished = finish,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(UiSpacing.itemGap)) {
                GlassDialogButton(onClick = dismiss, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel))
                }
                GlassDialogButton(
                    onClick = viewModel::delete,
                    enabled = show && !busy,
                    role = GlassDialogButtonRole.Destructive,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        stringResource(if (state.busy) R.string.deleting_person else R.string.delete_person),
                        color = StatusColors.danger(),
                    )
                }
            }
        }
        null -> Unit
    }
}
