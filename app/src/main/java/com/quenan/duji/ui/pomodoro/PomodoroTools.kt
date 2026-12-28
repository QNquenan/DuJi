package com.quenan.duji.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.settings.PomodoroSettings
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Menu
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Timer
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PomodoroToolsButton(anchor: GlassPopupAnchor, onClick: () -> Unit) {
    TopBarIconButton(
        icon = MiuixIcons.Symbol.Menu,
        contentDescription = stringResource(R.string.pomodoro_tools),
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
internal fun BoxScope.PomodoroTools(
    expanded: Boolean,
    onDismiss: () -> Unit,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    timer: PomodoroTimer,
    settings: PomodoroSettings,
    onSettingsChange: (PomodoroSettings) -> Unit,
    onReset: () -> Unit,
) {
    var editDuration by rememberSaveable { mutableStateOf(false) }
    var afterDismiss by remember { mutableStateOf<(() -> Unit)?>(null) }
    DayDropdownMenu(
        show = expanded,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            afterDismiss?.invoke()
            afterDismiss = null
        },
        anchor = anchor,
        backdrop = backdrop,
        anchorContent = {
            Icon(
                imageVector = remember { MiuixIcons.Symbol.Menu.toImageVector() },
                contentDescription = stringResource(R.string.pomodoro_tools),
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        },
        entries = listOf(DayMenuGroup(listOf(
            DayMenuItem(
                text = stringResource(R.string.pomodoro_duration),
                summary = stringResource(R.string.pomodoro_minutes, timer.mode.minutes(settings)),
                icon = MiuixIcons.Symbol.Timer,
                enabled = !timer.active,
                onClick = { afterDismiss = { editDuration = true } },
            ),
            DayMenuItem(
                text = stringResource(R.string.pomodoro_keep_screen_on),
                icon = MiuixIcons.Symbol.DisplayBrightness,
                selected = settings.keepScreenOn,
                onClick = { onSettingsChange(settings.copy(keepScreenOn = !settings.keepScreenOn)) },
            ),
            DayMenuItem(
                text = stringResource(R.string.pomodoro_reset),
                icon = MiuixIcons.Symbol.Reset,
                enabled = timer.active,
                onClick = { afterDismiss = onReset },
            ),
        ))),
    )
    if (editDuration) {
        val resources = LocalResources.current
        var minutes by rememberSaveable { mutableIntStateOf(timer.mode.minutes(settings)) }
        var show by remember { mutableStateOf(true) }
        GlassDialog(
            show = show,
            backdrop = backdrop,
            title = stringResource(R.string.pomodoro_duration),
            onDismissRequest = { show = false },
            onDismissFinished = { editDuration = false },
        ) {
            val height = LocalWindowInfo.current.containerDpSize.height
            Column(Modifier.fillMaxWidth().heightIn(max = height * 0.65f).verticalScroll(rememberScrollState())) {
                NumberPicker(
                    value = minutes,
                    onValueChange = { minutes = it },
                    range = PomodoroSettings.minuteRange,
                    label = { resources.getString(R.string.pomodoro_minutes, it) },
                    visibleItemCount = if (height < 480.dp) 3 else 5,
                    textStyle = MiuixTheme.textStyles.title4,
                    modifier = Modifier.fillMaxWidth(),
                )
                DayDialogActions(
                    onCancel = { show = false },
                    onConfirm = {
                        onSettingsChange(timer.mode.withMinutes(settings, minutes))
                        show = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun PomodoroResetDialog(
    switching: Boolean,
    backdrop: Backdrop?,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
) {
    var show by remember { mutableStateOf(true) }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(
            if (switching) R.string.pomodoro_switch_confirmation else R.string.pomodoro_reset_confirmation,
        ),
        onDismissRequest = { show = false },
        onDismissFinished = onClose,
    ) {
        DayDialogActions(
            onCancel = { show = false },
            onConfirm = {
                onConfirm()
                show = false
            },
        )
    }
}
