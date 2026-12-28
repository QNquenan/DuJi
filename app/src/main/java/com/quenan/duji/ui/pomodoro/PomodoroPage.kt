package com.quenan.duji.ui

import android.Manifest
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.settings.PomodoroSettings
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PomodoroPage(
    selected: Boolean,
    bottomBarPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onSettingsChange: (PomodoroSettings) -> Unit,
) {
    val savedSettings = LocalAppSettings.current.pomodoro
    var settings by remember(savedSettings) { mutableStateOf(savedSettings) }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var timer by rememberSaveable(stateSaver = PomodoroTimer.Saver) { mutableStateOf(PomodoroTimer()) }
    val notification = remember(context) { PomodoroNotification(context.applicationContext) }
    val requestNotifications = rememberPomodoroNotifications(notification, timer, settings.focusRounds) {
        if (timer == PomodoroTimer()) timer = it
    }
    var resetTarget by rememberSaveable { mutableStateOf<PomodoroMode?>(null) }
    var picker by rememberSaveable { mutableStateOf<PomodoroPicker?>(null) }
    val updateSettings: (PomodoroSettings) -> Unit = { updated ->
        // 计时可能在 DataStore 回传设置前结束，先同步本组进度和长休息判定。
        settings = updated
        timer = timer.withRoundLimit(updated.focusRounds)
        onSettingsChange(updated)
    }
    val editRounds: () -> Unit = { picker = PomodoroPicker.ROUNDS }
    val minutes = timer.mode.minutes(settings)
    val duration = minutes * 60_000L
    val remaining = rememberRemainingMillis(timer, duration, selected) { finished ->
        if (timer == finished) {
            resetTarget = null
            timer = finished.finish(settings.focusRounds)
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            val message = if (finished.mode == PomodoroMode.FOCUS) {
                R.string.pomodoro_focus_done
            } else {
                R.string.pomodoro_break_done
            }
            context.showToast(context.getString(message))
        }
    }
    if (selected && timer.running && settings.keepScreenOn) {
        val view = LocalView.current
        LifecycleResumeEffect(view) {
            val previous = view.keepScreenOn
            view.keepScreenOn = true
            onPauseOrDispose { view.keepScreenOn = previous }
        }
    }
    val anchor = rememberGlassPopupAnchor()
    var expanded by remember { mutableStateOf(false) }
    val tabBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val accent = MiuixTheme.colorScheme.primary
    PageScaffold(
        title = stringResource(R.string.pomodoro),
        compactTitle = true,
        bottomBarPadding = bottomBarPadding,
        verticalArrangement = Arrangement.Center,
        navigationIcon = {
            TopBarIconButton(MiuixIcons.Symbol.Settings, stringResource(R.string.settings), onOpenSettings)
        },
        actions = { DayMoreButton(anchor) { expanded = true } },
        backgroundContent = {
            Box(Modifier.fillMaxSize().layerBackdrop(tabBackdrop).drawWithCache {
                val wash = Brush.radialGradient(listOf(accent.copy(alpha = 0.055f), accent.copy(alpha = 0f)))
                onDrawBehind { drawRect(wash) }
            })
        },
        topLayer = { backdrop ->
            PomodoroTools(
                expanded = expanded,
                onDismiss = { expanded = false },
                anchor = anchor,
                backdrop = backdrop,
                settings = settings,
                onSettingsChange = updateSettings,
                onEditRounds = editRounds,
                onNotificationSettings = { notification.openSettings(context) },
                canResetRounds = timer.completed > 0,
                onResetRounds = { timer = timer.copy(completed = 0) },
            )
            picker?.let { field ->
                PomodoroPickerDialog(
                    picker = field,
                    initialValue = if (field == PomodoroPicker.ROUNDS) settings.focusRounds else minutes,
                    backdrop = backdrop,
                    onConfirm = { value ->
                        val updated = when (field) {
                            PomodoroPicker.DURATION -> timer.mode.withMinutes(settings, value)
                            PomodoroPicker.ROUNDS -> settings.copy(focusRounds = value)
                        }
                        updateSettings(updated)
                    },
                    onClose = { picker = null },
                )
            }
            resetTarget?.let { target ->
                PomodoroResetDialog(
                    switching = remember(target) { target != timer.mode },
                    backdrop = backdrop,
                    onConfirm = { timer = timer.reset(target, settings.focusRounds) },
                    onClose = { resetTarget = null },
                )
            }
        },
    ) {
        item(key = "pomodoro", contentType = "pomodoro") {
            PomodoroContent(
                timer = timer,
                rounds = settings.focusRounds,
                duration = duration,
                remaining = remaining,
                backdrop = tabBackdrop,
                bottomBarPadding = bottomBarPadding,
                onDurationClick = { picker = PomodoroPicker.DURATION },
                onRoundsClick = editRounds,
                onSelect = { mode ->
                    if (mode != timer.mode) {
                        if (timer.active) resetTarget = mode else timer = timer.reset(mode, settings.focusRounds)
                    }
                },
                onToggle = {
                    timer = timer.toggle(duration)
                    if (timer.running) requestNotifications()
                },
                onReset = { if (timer.active) resetTarget = timer.mode },
            )
        }
    }
}

@Composable
private fun rememberPomodoroNotifications(
    notification: PomodoroNotification,
    timer: PomodoroTimer,
    rounds: Int,
    onRestore: (PomodoroTimer) -> Unit,
): () -> Unit {
    val activity = LocalActivity.current
    var asked by rememberSaveable { mutableStateOf(false) }
    var postedDeadline by rememberSaveable { mutableLongStateOf(0L) }
    var refresh by remember { mutableIntStateOf(0) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) refresh++
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (timer.running) refresh++
    }
    val currentTimer by rememberUpdatedState(timer)
    val currentRounds by rememberUpdatedState(rounds)
    LaunchedEffect(notification) {
        // 发布与撤销按顺序完成，避免授权回调或快速暂停取消正在进行的更新。
        snapshotFlow { Triple(currentTimer, currentRounds, refresh) }.collect { (state, count) ->
            when {
                state.running -> {
                    val posted = notification.show(state, count, updateOnly = state.deadline == postedDeadline)
                    postedDeadline = if (posted) state.deadline else 0L
                }
                postedDeadline != 0L -> {
                    notification.cancel()
                    postedDeadline = 0L
                }
                state == PomodoroTimer() -> notification.restore()?.let { restored ->
                    postedDeadline = restored.deadline
                    onRestore(restored.withRoundLimit(count))
                }
            }
        }
    }
    return {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (!asked && !notification.hasPermission() &&
            activity?.shouldShowRequestPermissionRationale(permission) == false
        ) {
            asked = true
            request.launch(permission)
        }
    }
}

@Composable
private fun rememberRemainingMillis(
    timer: PomodoroTimer,
    duration: Long,
    selected: Boolean,
    onFinished: (PomodoroTimer) -> Unit,
): LongState {
    val remaining = remember(timer, duration, selected) { mutableLongStateOf(timer.remainingMillis(duration)) }
    if (!timer.running) return remaining
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(remaining, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val left = timer.remainingMillis(duration)
                if (left == 0L) {
                    finish(timer)
                    break
                }
                remaining.longValue = left
                if (selected) withFrameNanos { } else delay(left)
            }
        }
    }
    return remaining
}

@Composable
private fun PomodoroContent(
    timer: PomodoroTimer,
    rounds: Int,
    duration: Long,
    remaining: LongState,
    backdrop: Backdrop,
    bottomBarPadding: PaddingValues,
    onDurationClick: () -> Unit,
    onRoundsClick: () -> Unit,
    onSelect: (PomodoroMode) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit,
) {
    val window = LocalWindowInfo.current.containerDpSize
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val width = window.width - insets.calculateStartPadding(direction) - insets.calculateEndPadding(direction) -
        UiSpacing.pageHorizontal * 2
    val height = window.height - insets.calculateTopPadding() - TopAppBarDefaults.CollapsedHeight -
        bottomBarPadding.calculateBottomPadding() - UiSpacing.section * 2
    val wide = window.width > window.height && width >= 520.dp
    val gap = (height * 0.09f).coerceIn(UiSpacing.itemGap, UiSpacing.section * 2)
    val diameter = if (wide) {
        minOf(height, width - UiSpacing.pomodoroTabsWidth - UiSpacing.section * 2)
    } else {
        val controls = GlassSegmentedTabRowDefaults.Height + UiSpacing.pomodoroButtonHeight + gap * 2
        minOf(width * 0.85f, height - controls)
    }.coerceIn(UiSpacing.pomodoroDialMin, UiSpacing.pomodoroDialMax)
    val tabs: @Composable () -> Unit = {
        GlassSegmentedTabRow(
            tabs = PomodoroMode.entries.map { stringResource(it.title) },
            selectedIndex = timer.mode.ordinal,
            onSelect = { onSelect(PomodoroMode.entries[it]) },
            backdrop = backdrop,
            modifier = Modifier.offset(y = -UiSpacing.inlineGap).width(UiSpacing.pomodoroTabsWidth),
            selectedContentColor = MiuixTheme.colorScheme.primary,
            contentColor = MiuixTheme.colorScheme.onSurfaceSecondary,
        )
    }
    val dial: @Composable () -> Unit = {
        PomodoroDial(timer, rounds, duration, remaining, diameter, onDurationClick, onRoundsClick)
    }
    val modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal).padding(top = UiSpacing.section)
    if (wide) {
        Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            dial()
            Column(
                Modifier.padding(start = UiSpacing.section * 2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                tabs()
                PomodoroAction(timer, onToggle, onReset)
            }
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            tabs()
            dial()
            PomodoroAction(timer, onToggle, onReset)
        }
    }
}
