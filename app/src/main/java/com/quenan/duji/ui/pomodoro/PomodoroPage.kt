package com.quenan.duji.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quenan.duji.R
import com.quenan.duji.data.settings.PomodoroSettings
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PomodoroPage(
    selected: Boolean,
    bottomBarPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onSettingsChange: (PomodoroSettings) -> Unit,
) {
    val settings = LocalAppSettings.current.pomodoro
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var timer by rememberSaveable(stateSaver = PomodoroTimer.Saver) { mutableStateOf(PomodoroTimer()) }
    var resetTarget by rememberSaveable { mutableStateOf<PomodoroMode?>(null) }
    val duration = timer.mode.minutes(settings) * 60_000L
    val remaining = rememberRemainingMillis(timer, duration, selected) { finished ->
        if (timer == finished) {
            resetTarget = null
            timer = finished.finish()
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
    val accent = timer.mode.accent
    PageScaffold(
        title = stringResource(R.string.pomodoro),
        compactTitle = true,
        bottomBarPadding = bottomBarPadding,
        verticalArrangement = Arrangement.Center,
        navigationIcon = { PomodoroToolsButton(anchor) { expanded = true } },
        actions = {
            TopBarIconButton(MiuixIcons.Symbol.Settings, stringResource(R.string.settings), onOpenSettings)
        },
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
                timer = timer,
                settings = settings,
                onSettingsChange = onSettingsChange,
                onReset = { if (timer.active) resetTarget = timer.mode },
            )
            resetTarget?.let { target ->
                PomodoroResetDialog(
                    switching = remember(target) { target != timer.mode },
                    backdrop = backdrop,
                    onConfirm = { timer = timer.reset(target) },
                    onClose = { resetTarget = null },
                )
            }
        },
    ) {
        item(key = "pomodoro", contentType = "pomodoro") {
            PomodoroContent(
                timer = timer,
                duration = duration,
                remaining = remaining,
                backdrop = tabBackdrop,
                bottomBarPadding = bottomBarPadding,
                onSelect = { mode ->
                    if (mode != timer.mode) {
                        if (timer.active) resetTarget = mode else timer = timer.reset(mode)
                    }
                },
                onToggle = { timer = timer.toggle(duration) },
            )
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
                remaining.longValue = left
                if (left == 0L) {
                    finish(timer)
                    break
                }
                delay(if (selected) (left - 1) % 1_000 + 1 else left)
            }
        }
    }
    return remaining
}

@Composable
private fun PomodoroContent(
    timer: PomodoroTimer,
    duration: Long,
    remaining: LongState,
    backdrop: Backdrop,
    bottomBarPadding: PaddingValues,
    onSelect: (PomodoroMode) -> Unit,
    onToggle: () -> Unit,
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
            modifier = Modifier.width(UiSpacing.pomodoroTabsWidth),
            selectedContentColor = MiuixTheme.colorScheme.onSurface,
            contentColor = MiuixTheme.colorScheme.onSurfaceSecondary,
        )
    }
    val modifier = Modifier.fillMaxWidth().padding(horizontal = UiSpacing.pageHorizontal).padding(top = UiSpacing.section)
    if (wide) {
        Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            PomodoroDial(timer, duration, remaining, diameter)
            Column(
                Modifier.padding(start = UiSpacing.section * 2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                tabs()
                PomodoroAction(timer, onToggle)
            }
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            tabs()
            PomodoroDial(timer, duration, remaining, diameter)
            PomodoroAction(timer, onToggle)
        }
    }
}

@Composable
private fun PomodoroAction(timer: PomodoroTimer, onToggle: () -> Unit) {
    val label = when {
        timer.running -> R.string.pomodoro_pause
        timer.paused -> R.string.pomodoro_resume
        else -> timer.mode.start
    }
    Button(
        onClick = onToggle,
        modifier = Modifier.width(UiSpacing.pomodoroButtonWidth),
        minHeight = UiSpacing.pomodoroButtonHeight,
        cornerRadius = UiSpacing.pomodoroButtonHeight / 2,
        colors = ButtonDefaults.buttonColorsPrimary(
            color = timer.mode.accent,
            contentColor = StatusColors.pomodoroOnAccent,
        ),
    ) {
        Icon(
            imageVector = remember(timer.running) {
                (if (timer.running) MiuixIcons.Symbol.Pause else MiuixIcons.Symbol.Play).toImageVector()
            },
            contentDescription = null,
            tint = StatusColors.pomodoroOnAccent,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(label),
            style = MiuixTheme.textStyles.main,
            fontWeight = FontWeight.SemiBold,
            color = StatusColors.pomodoroOnAccent,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(12.sp, MiuixTheme.textStyles.main.fontSize, 1.sp),
            modifier = Modifier.padding(start = UiSpacing.inlineGap),
        )
    }
}
