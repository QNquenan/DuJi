package com.quenan.duji.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField

@Composable
internal fun CheckInDialog(viewModel: CheckInViewModel, backdrop: Backdrop?) {
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val state = dialog ?: return
    val context = LocalContext.current
    val deleting = state.action == CheckInAction.DELETE
    var show by remember(state.action, state.item?.id) { mutableStateOf(true) }
    val busy = state.saving || state.completed
    val dismiss: () -> Unit = { if (!busy) show = false }
    PageBackHandler(enabled = busy) {}
    LaunchedEffect(state.completed) { if (state.completed) show = false }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(when (state.action) {
            CheckInAction.CREATE -> R.string.add_check_in
            CheckInAction.EDIT -> R.string.edit_check_in
            CheckInAction.DELETE -> R.string.delete_check_in
        }),
        summary = if (deleting) stringResource(R.string.delete_check_in_confirmation, state.item?.name.orEmpty()) else null,
        onDismissRequest = dismiss,
        onDismissFinished = {
            if (state.completed) {
                context.showToast(context.getString(when (state.action) {
                    CheckInAction.CREATE -> R.string.event_created
                    CheckInAction.EDIT -> R.string.event_updated
                    CheckInAction.DELETE -> R.string.event_deleted
                }))
            }
            viewModel.closeDialog()
        },
    ) {
        if (deleting) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(UiSpacing.itemGap)) {
                GlassDialogButton(onClick = dismiss, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel))
                }
                GlassDialogButton(
                    onClick = { viewModel.submit() },
                    enabled = show && !busy,
                    role = GlassDialogButtonRole.Destructive,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(if (state.saving) R.string.deleting_day else R.string.delete_day), color = StatusColors.danger())
                }
            }
        } else {
            key(state.item?.id) {
                val name = rememberTextFieldState(state.item?.name.orEmpty())
                GlassTextField(
                    state = name,
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.check_in_name),
                    useLabelAsPlaceholder = true,
                    readOnly = busy,
                    lineLimits = TextFieldLineLimits.SingleLine,
                )
                DayDialogActions(
                    onCancel = dismiss,
                    onConfirm = { if (show) viewModel.submit(name.text.toString()) },
                    enabled = show && !busy && name.text.isNotBlank(),
                )
            }
        }
    }
}
