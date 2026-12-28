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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.settings.PomodoroSettings
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Cycle
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BoxScope.PomodoroTools(
    expanded: Boolean,
    onDismiss: () -> Unit,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    settings: PomodoroSettings,
    onSettingsChange: (PomodoroSettings) -> Unit,
    onEditRounds: () -> Unit,
    onNotificationSettings: () -> Unit,
    canResetRounds: Boolean,
    onResetRounds: () -> Unit,
) {
    DayDropdownMenu(
        show = expanded,
        onDismissRequest = onDismiss,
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
                text = stringResource(R.string.pomodoro_edit_rounds),
                icon = MiuixIcons.Symbol.Cycle,
                summary = pluralStringResource(R.plurals.pomodoro_rounds, settings.focusRounds, settings.focusRounds),
                onClick = onEditRounds,
            ),
            DayMenuItem(
                text = stringResource(R.string.pomodoro_reset_rounds),
                icon = MiuixIcons.Symbol.Reset,
                enabled = canResetRounds,
                onClick = onResetRounds,
            ),
            DayMenuItem(
                text = stringResource(R.string.pomodoro_keep_screen_on),
                icon = MiuixIcons.Symbol.DisplayBrightness,
                selected = settings.keepScreenOn,
                onClick = { onSettingsChange(settings.copy(keepScreenOn = !settings.keepScreenOn)) },
            ),
            DayMenuItem(
                text = stringResource(R.string.pomodoro_notification_settings),
                icon = MiuixIcons.Symbol.Notifications,
                onClick = onNotificationSettings,
            ),
        ))),
    )
}

internal enum class PomodoroPicker(val title: Int, val range: IntRange) {
    DURATION(R.string.pomodoro_duration, PomodoroSettings.minuteRange),
    ROUNDS(R.string.pomodoro_edit_rounds, PomodoroSettings.roundRange),
}

@Composable
internal fun PomodoroPickerDialog(
    picker: PomodoroPicker,
    initialValue: Int,
    backdrop: Backdrop?,
    onConfirm: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val resources = LocalResources.current
    var value by rememberSaveable(picker) { mutableIntStateOf(initialValue) }
    var show by remember { mutableStateOf(true) }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(picker.title),
        onDismissRequest = { show = false },
        onDismissFinished = onClose,
    ) {
        val height = LocalWindowInfo.current.containerDpSize.height
        Column(Modifier.fillMaxWidth().heightIn(max = height * 0.65f).verticalScroll(rememberScrollState())) {
            NumberPicker(
                value = value,
                onValueChange = { value = it },
                range = picker.range,
                label = {
                    when (picker) {
                        PomodoroPicker.DURATION -> resources.getString(R.string.pomodoro_minutes, it)
                        PomodoroPicker.ROUNDS -> resources.getQuantityString(R.plurals.pomodoro_rounds, it, it)
                    }
                },
                visibleItemCount = if (height < 480.dp) 3 else 5,
                textStyle = MiuixTheme.textStyles.title4,
                modifier = Modifier.fillMaxWidth(),
            )
            DayDialogActions(
                onCancel = { show = false },
                onConfirm = {
                    if (value != initialValue) onConfirm(value)
                    show = false
                },
            )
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
