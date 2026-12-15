package com.quenan.duji.ui

import android.app.Activity
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toIntSize
import androidx.core.view.WindowCompat
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Background
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DayAppearanceEditor(
    draft: DayAppearanceDraft?,
    saveState: DaySaveState,
    onPickImage: (android.net.Uri) -> Unit,
    onApply: () -> Unit,
    onClosed: () -> Unit,
    content: @Composable () -> Unit,
) {
    val motion = remember(draft) { DayAppearanceMotion() }
    val snapshot = rememberGraphicsLayer()
    val corners = rememberDayPreviewCorners()
    var sheet by remember(draft) { mutableStateOf(0) }
    var sheetVisible by remember(draft) { mutableStateOf(false) }
    var screenSize by remember { mutableStateOf(IntSize.Zero) }
    val saving = saveState == DaySaveState.SAVING
    val busy = saving || draft?.loading == true || motion.moving || draft?.exiting == true ||
        (draft != null && !motion.snapshotReady)
    val controlsBusy = busy || draft?.adjusting == true
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(uri)
    }
    val backdrop = if (draft != null) rememberBlurBackdrop() else null
    LaunchedEffect(draft, motion.captured) {
        if (draft != null && motion.captured) {
            try {
                motion.snapshotImage = withContext(Dispatchers.Default) { snapshot.toImageBitmap() }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                motion.snapshotImage = null
            } catch (_: OutOfMemoryError) {
                motion.snapshotImage = null
            } finally {
                motion.snapshotReady = true
            }
        }
    }
    LaunchedEffect(draft, motion.editing, draft?.exiting) {
        if (draft == null) return@LaunchedEffect
        when {
            draft.exiting -> { motion.exit(saveState == DaySaveState.SAVED); onClosed() }
            motion.editing -> motion.edit()
            else -> motion.enter()
        }
    }
    LaunchedEffect(sheetVisible, draft) {
        if (draft == null) return@LaunchedEffect
        coroutineScope {
            launch { motion.buttonAlpha.animateTo(if (sheetVisible) 0f else 1f, tween(250)) }
            launch { motion.sheetOffset.animateTo(if (sheetVisible) 1f else 0f,
                tween(if (sheetVisible) 400 else 350, easing = DayAppearanceEasing)) }
        }
    }
    LaunchedEffect(saveState, draft) {
        if (saveState == DaySaveState.SAVED && draft != null) draft.exiting = true
    }
    BackHandler(draft != null) {
        if (!controlsBusy) {
            if (sheet != 0) sheetVisible = false else draft?.exiting = true
        }
    }
    Box(Modifier.fillMaxSize().onSizeChanged { screenSize = it }
        .background(if (draft == null) MiuixTheme.colorScheme.surface else StatusColors.appearanceBackground)) {
        Box(Modifier.fillMaxSize().pageBackdrop(backdrop)) {
            val previewModifier = if (draft == null) Modifier else Modifier.graphicsLayer {
                val scale = motion.previewScale()
                val fraction = motion.offsetFraction()
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
                translationX = size.width * (1f - scale) / 2f
                translationY = size.height * (1f - scale) / 2f +
                    (size.height * 0.028f - UiSpacing.appearanceEditLift.toPx() * motion.editOffset.value -
                        UiSpacing.appearanceSheetLift.toPx() * motion.sheetOffset.value) * fraction
                clip = true
                val minimum = when {
                    motion.editing -> UiSpacing.appearancePreviewCorner.toPx() / scale
                    motion.entered -> UiSpacing.appearancePreviewCorner.toPx()
                    else -> 0f
                }
                shape = DayPreviewShape(corners, minimum)
            }
            Box(Modifier.fillMaxSize().then(previewModifier)) {
                Box(Modifier.fillMaxSize()
                    .then(if (draft != null) Modifier.clearAndSetSemantics { } else Modifier)
                    .drawWithContent {
                        // Capture once before editing; nested RenderNodes alone would keep reflecting draft changes.
                        if (draft != null && !motion.captured) {
                            snapshot.record { this@drawWithContent.drawContent() }
                            motion.captured = true
                        }
                        if (draft == null || motion.liveVisible) drawContent()
                    }) { content() }
                if (draft != null) {
                    Box(Modifier.fillMaxSize().graphicsLayer { alpha = motion.coverAlpha.value }
                        .drawWithContent {
                            val image = motion.snapshotImage
                            if (image != null) drawImage(image, dstSize = size.toIntSize()) else drawLayer(snapshot)
                        })
                }
            }
        }
        if (draft != null) {
            AppearanceSystemBars()
            val editDescription = stringResource(R.string.appearance_edit_hint)
            Box(Modifier.fillMaxSize().semantics {
                contentDescription = editDescription
                if (!motion.editing && !busy) onClick { motion.editing = true; true }
            }.pointerInput(draft, motion.editing, busy, sheet) {
                if (motion.editing && !busy && sheet == 0) editDayWallpaper(draft)
                else detectTapGestures { if (!busy && sheet == 0) motion.editing = true }
            })
            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha = motion.buttonAlpha.value * motion.chromeAlpha.value
                scaleX = motion.buttonScale.value
                scaleY = scaleX
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }) {
                Row(Modifier.fillMaxWidth().statusBarsPadding().horizontalCutoutPadding()
                    .padding(top = UiSpacing.cardContent).padding(horizontal = UiSpacing.appearanceTopHorizontal),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    AppearanceCapsule(stringResource(R.string.cancel), StatusColors.appearanceCancel,
                        enabled = !controlsBusy && sheet == 0, backdrop = backdrop) { draft.exiting = true }
                    Box(Modifier.size(UiSpacing.appearancePageSwitchWidth, UiSpacing.appearanceTopHeight)
                        .squircleBackground(StatusColors.appearanceControl, UiSpacing.appearanceTopHeight / 2),
                        contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.those_days), color = StatusColors.appearanceContent,
                            fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    AppearanceCapsule(stringResource(R.string.apply), MiuixTheme.colorScheme.primary,
                        enabled = !controlsBusy && sheet == 0, backdrop = backdrop, onClick = onApply)
                }
            }
            val blurSteps = remember { List(25) { if (it == 0) null else BlurEffect(it / 3f, it / 3f) } }
            CapturedAnimatedVisibility(
                visible = motion.editing && !saving && saveState != DaySaveState.SAVED,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                enter = slideInVertically(tween(350, easing = DayAppearanceEasing)) { it },
                exit = slideOutVertically(tween(250, easing = DayAppearanceEasing)) { it },
            ) {
                Row(Modifier.fillMaxWidth().horizontalCutoutPadding()
                    .offset {
                        val scale = motion.previewScale()
                        val center = screenSize.height / 2f + (screenSize.height * 0.028f -
                            UiSpacing.appearanceEditLift.toPx() * motion.editOffset.value -
                            UiSpacing.appearanceSheetLift.toPx() * motion.sheetOffset.value) * motion.offsetFraction()
                        val gap = (screenSize.height - center - screenSize.height * scale / 2f).coerceAtLeast(0f)
                        val bottom = ((gap / 2f - motion.toolbarHeight / 2f + UiSpacing.appearanceToolbarBottom.toPx()) * 2f / 3f).coerceAtLeast(0f)
                        IntOffset(0, -bottom.roundToInt())
                    }.onSizeChanged { motion.toolbarHeight = it.height.toFloat() }
                    .graphicsLayer {
                        alpha = motion.tools.value * motion.chromeAlpha.value
                        translationY = (1f - motion.tools.value) * UiSpacing.appearanceToolTravel.toPx()
                        renderEffect = blurSteps[((1f - motion.tools.value) * 24).roundToInt().coerceIn(0, 24)]
                    }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    val hasImage = draft.bitmap != null || (!draft.imageChanged && draft.original.backgroundPath != null)
                    AppearanceTool(if (hasImage) MiuixIcons.Symbol.Close1 else MiuixIcons.Symbol.Image,
                        stringResource(if (hasImage) R.string.clear_background else R.string.add_background),
                        if (hasImage) StatusColors.appearanceRemove else StatusColors.appearanceControl,
                        enabled = !controlsBusy && sheet == 0, iconSize = 26.dp) {
                        if (hasImage) draft.replaceImage(null)
                        else picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    Spacer(Modifier.width(UiSpacing.compactGap))
                    Box(Modifier.padding(UiSpacing.appearanceToolPadding)) {
                        VerticalDivider(Modifier.height(UiSpacing.appearanceToolbarDivider)
                            .squircleClip(1.dp), thickness = 2.dp, color = StatusColors.appearanceControl)
                    }
                    Spacer(Modifier.width(UiSpacing.compactGap))
                    AppearanceTool(MiuixIcons.Symbol.Background, stringResource(R.string.background_effects),
                        enabled = !controlsBusy && sheet == 0) { sheet = 1; sheetVisible = true }
                    Spacer(Modifier.width(UiSpacing.dayItemVertical))
                    AppearanceTool(MiuixIcons.Symbol.GridView, stringResource(R.string.event_color),
                        enabled = !controlsBusy && sheet == 0, iconSize = 24.dp) { sheet = 2; sheetVisible = true }
                }
            }
            if (sheet != 0) DayAppearanceSheet(
                show = sheetVisible, effects = sheet == 1, draft = draft, backdrop = backdrop,
                onDismiss = { sheetVisible = false }, onDismissFinished = { sheet = 0 },
            )
            if (saving || draft.loading) Box(Modifier.fillMaxSize().background(StatusColors.appearanceScrim),
                contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            if (draft.imageFailed || saveState == DaySaveState.ERROR) Box(
                Modifier.align(Alignment.BottomCenter).padding(UiSpacing.section)) {
                Text(stringResource(if (draft.imageFailed) R.string.background_load_failed else R.string.day_save_failed),
                    color = StatusColors.appearanceContent)
            }
        }
    }
}

@Composable
private fun AppearanceCapsule(text: String, fill: androidx.compose.ui.graphics.Color, enabled: Boolean,
    backdrop: Backdrop?, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    GlassIconButton(
        onClick = { if (enabled) { haptics.performHapticFeedback(HapticFeedbackType.VirtualKey); onClick() } },
        modifier = Modifier.size(UiSpacing.appearanceTopWidth, UiSpacing.appearanceTopHeight),
        inheritTopBarMaterial = false, backdrop = backdrop, fill = fill, shadow = null,
        size = UiSpacing.appearanceTopHeight,
    ) { Text(text, color = StatusColors.appearanceContent, fontSize = 16.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun AppearanceTool(symbol: VariableSymbol, description: String,
    color: androidx.compose.ui.graphics.Color = StatusColors.appearanceControl, enabled: Boolean,
    iconSize: Dp = 28.dp, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(Modifier.padding(UiSpacing.appearanceToolPadding)) {
        GlassIconButton(onClick = { if (enabled) { haptics.performHapticFeedback(HapticFeedbackType.VirtualKey); onClick() } },
            size = UiSpacing.appearanceButton, fill = color, stroke = null, shadow = null, inheritTopBarMaterial = false) {
            Icon(rememberSymbolPainter(symbol), description, tint = StatusColors.appearanceContent, modifier = Modifier.size(iconSize))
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
