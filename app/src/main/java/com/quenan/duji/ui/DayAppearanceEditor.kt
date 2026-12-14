package com.quenan.duji.ui

import android.app.Activity
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val AppearanceEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

@Composable
internal fun DayAppearanceEditor(
    draft: DayAppearanceDraft?,
    saveState: DaySaveState,
    onPickImage: (android.net.Uri) -> Unit,
    onApply: () -> Unit,
    onClosed: () -> Unit,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val editProgress = remember { Animatable(0f) }
    val sheetShift = remember { Animatable(0f) }
    var editing by rememberSaveable(draft != null) { mutableStateOf(false) }
    var colorPicker by rememberSaveable(draft != null) { mutableStateOf(false) }
    var colorPickerVisible by rememberSaveable(draft != null) { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }
    val saving = saveState == DaySaveState.SAVING
    val busy = saving || draft?.loading == true || moving || draft?.exiting == true
    val controlsBusy = busy || draft?.adjusting == true
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(uri)
    }
    val backdrop = if (draft != null) rememberBlurBackdrop() else null
    LaunchedEffect(draft, draft?.exiting) {
        if (draft == null) {
            progress.snapTo(0f)
            editProgress.snapTo(0f)
            return@LaunchedEffect
        }
        moving = true
        val exit = draft.exiting
        progress.animateTo(if (exit) 0f else 1f, tween(if (exit) 500 else 380, easing = AppearanceEasing))
        moving = false
        if (exit) onClosed()
    }
    LaunchedEffect(editing) {
        if (draft != null) {
            moving = true
            editProgress.animateTo(if (editing) 1f else 0f, tween(400, easing = AppearanceEasing))
            moving = false
        }
    }
    LaunchedEffect(colorPicker, draft) {
        if (draft == null) sheetShift.snapTo(0f)
        else sheetShift.animateTo(if (colorPicker) 1f else 0f, tween(if (colorPicker) 400 else 350, easing = AppearanceEasing))
    }
    LaunchedEffect(saveState, draft) {
        if (saveState == DaySaveState.SAVED && draft != null) draft.exiting = true
    }
    BackHandler(draft != null) {
        if (!controlsBusy) {
            if (colorPicker) colorPickerVisible = false else draft?.exiting = true
        }
    }
    Box(Modifier.fillMaxSize().background(if (draft == null) MiuixTheme.colorScheme.surface else StatusColors.appearanceBackground)) {
        Box(Modifier.fillMaxSize().pageBackdrop(if (colorPicker) backdrop else null)) {
            val previewModifier = if (draft != null) Modifier.graphicsLayer {
                val p = progress.value
                val scale = 1f + (0.65f + 0.1f * editProgress.value - 1f) * p
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0.58f)
                translationY = (size.height * 0.028f - UiSpacing.appearanceEditLift.toPx() * editProgress.value -
                    UiSpacing.appearanceSheetLift.toPx() * sheetShift.value) * p
            }.squircleClip(UiSpacing.appearancePreviewCorner) else Modifier
            Box(
                modifier = Modifier.fillMaxSize().then(previewModifier),
            ) {
                Box(Modifier.fillMaxSize().then(if (draft != null) Modifier.clearAndSetSemantics { } else Modifier)) {
                    content()
                }
                if (draft != null) {
                    val editDescription = stringResource(R.string.appearance_edit_hint)
                    Box(
                        Modifier.fillMaxSize().semantics {
                            contentDescription = editDescription
                            if (!editing && !busy) onClick { editing = true; true }
                        }
                            .pointerInput(draft, editing, busy, colorPicker) {
                                if (editing && !busy && !colorPicker) {
                                    editDayWallpaper(draft)
                                } else {
                                    detectTapGestures { if (!busy && !colorPicker) editing = true }
                                }
                            },
                    )
                }
            }
        }
        if (draft != null) {
            AppearanceSystemBars()
            val blurSteps = remember { List(25) { if (it == 0) null else BlurEffect(it / 3f, it / 3f) } }
            Row(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()
                    .horizontalCutoutPadding().padding(horizontal = UiSpacing.section, vertical = UiSpacing.cardContent)
                    .graphicsLayer {
                        val p = progress.value
                        alpha = p * (1f - sheetShift.value)
                        scaleX = 1.5f - 0.5f * p
                        scaleY = scaleX
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassDialogButton(
                    onClick = { if (!controlsBusy) draft.exiting = true }, enabled = !controlsBusy && !colorPicker,
                    cornerRadius = UiSpacing.appearanceButton / 2,
                    colors = GlassDialogButtonDefaults.buttonColors().copy(color = StatusColors.appearanceCancel),
                ) { Text(stringResource(R.string.cancel), color = StatusColors.appearanceContent) }
                Text(stringResource(R.string.appearance), color = StatusColors.appearanceContent)
                GlassDialogButton(onClick = onApply, enabled = !controlsBusy && !colorPicker, cornerRadius = UiSpacing.appearanceButton / 2) {
                    Text(stringResource(if (saving) R.string.saving_day else R.string.apply))
                }
            }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().horizontalCutoutPadding()
                    .padding(horizontal = UiSpacing.section, vertical = UiSpacing.appearanceToolbarBottom)
                    .graphicsLayer {
                        val p = progress.value
                        alpha = p * (1f - sheetShift.value)
                        translationY = (1f - p) * UiSpacing.appearanceToolTravel.toPx()
                        renderEffect = blurSteps[((1f - p) * 24).roundToInt().coerceIn(0, 24)]
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(UiSpacing.itemGap),
            ) {
                if (draft.loading || saving) CircularProgressIndicator()
                if (draft.imageFailed || saveState == DaySaveState.ERROR) {
                    Text(
                        stringResource(if (draft.imageFailed) R.string.background_load_failed else R.string.day_save_failed),
                        color = StatusColors.appearanceContent,
                    )
                }
                if (!editing) Text(
                    stringResource(R.string.appearance_edit_hint),
                    color = StatusColors.appearanceContent.copy(alpha = 0.6f),
                    style = MiuixTheme.textStyles.body2,
                )
                if (editing) Row(
                    modifier = Modifier.graphicsLayer {
                        alpha = editProgress.value
                        translationY = (1f - editProgress.value) * UiSpacing.appearanceToolTravel.toPx()
                    },
                    horizontalArrangement = Arrangement.spacedBy(UiSpacing.cardContent),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hasImage = draft.bitmap != null || (!draft.imageChanged && draft.original.backgroundPath != null)
                    val imageDescription = stringResource(if (hasImage) R.string.clear_background else R.string.add_background)
                    GlassIconButton(
                        onClick = {
                            if (!controlsBusy && !colorPicker) {
                                if (hasImage) draft.replaceImage(null)
                                else picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        },
                        size = UiSpacing.appearanceButton,
                        fill = if (hasImage) StatusColors.appearanceRemove else StatusColors.appearanceControl,
                    ) {
                        Icon(
                            painter = rememberSymbolPainter(if (hasImage) MiuixIcons.Symbol.Close1 else MiuixIcons.Symbol.Image),
                            contentDescription = imageDescription,
                            tint = StatusColors.appearanceContent,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    VerticalDivider(Modifier.height(UiSpacing.appearanceToolbarDivider), color = StatusColors.appearanceControl)
                    val colorDescription = stringResource(R.string.event_color)
                    val eventColor = StatusColors.eventColor(draft.color)
                    GlassIconButton(
                        modifier = Modifier.semantics { contentDescription = colorDescription },
                        onClick = { if (!controlsBusy && !colorPicker) { colorPicker = true; colorPickerVisible = true } },
                        size = UiSpacing.appearanceButton,
                        fill = if (eventColor.alpha > 0f) eventColor else StatusColors.appearanceControl,
                    ) {
                        Text(
                            stringResource(R.string.color),
                            color = StatusColors.eventTitleColor(eventColor, StatusColors.appearanceControl),
                        )
                    }
                }
            }
            if (colorPicker) DayColorPicker(
                show = colorPickerVisible,
                backdrop = backdrop,
                initialColor = draft.color,
                onDismiss = { colorPickerVisible = false },
                onDismissFinished = { colorPicker = false },
                onConfirm = { draft.color = it; colorPickerVisible = false },
            )
        }
    }
}

@Composable
private fun AppearanceSystemBars() {
    val view = LocalView.current
    DisposableEffect(view) {
        val activity = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()
        val controller = activity?.let { WindowCompat.getInsetsController(it.window, view) }
        val lightStatus = controller?.isAppearanceLightStatusBars
        val lightNavigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (lightStatus != null) controller.isAppearanceLightStatusBars = lightStatus
            if (lightNavigation != null) controller.isAppearanceLightNavigationBars = lightNavigation
        }
    }
}
