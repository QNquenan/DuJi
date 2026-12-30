package com.quenan.duji.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.update.UpdateRepository
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope

@Composable
internal fun UpdateReminder(updates: UpdateRepository, backdrop: Backdrop?, onOpen: () -> Unit, enabled: Boolean) {
    val state by updates.state.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val release = state.reminder ?: return
    if (!enabled) return
    val nav = LocalNavTransitionScope.current
    var show by remember(release.tag) { mutableStateOf(false) }
    LaunchedEffect(release.tag, nav) {
        delay(1400)
        snapshotFlow { !nav.isRunning && nav.relativeDepth == 0f }.first { it }
        show = true
    }
    if (show) {
        UpdateReminderDialog(release.tag, release.notes, backdrop) { ignore, open ->
            updates.dismiss(release.tag, ignore)
            if (open) onOpen()
        }
    }
}

@Composable
internal fun UpdateReminderDialog(
    tag: String,
    notes: List<String>,
    backdrop: Backdrop?,
    onFinish: (ignore: Boolean, open: Boolean) -> Unit,
) {
    var show by remember(tag) { mutableStateOf(true) }
    var ignore by remember(tag) { mutableStateOf(false) }
    var open by remember(tag) { mutableStateOf(false) }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.update_found, tag),
        onDismissRequest = { show = false },
        onDismissFinished = { onFinish(ignore, open) },
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (notes.isNotEmpty()) {
                Text(
                    text = remember(notes) { notes.joinToString("\n") { "• $it" } },
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                        .padding(bottom = UiSpacing.cardContent),
                )
            }
            Row(Modifier.fillMaxWidth()) {
                GlassDialogButton(
                    onClick = { ignore = true; show = false },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.update_ignore)) }
                Spacer(Modifier.width(UiSpacing.itemGap))
                GlassDialogButton(
                    onClick = { open = true; show = false },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) { Text(stringResource(R.string.update_open)) }
            }
        }
    }
}
