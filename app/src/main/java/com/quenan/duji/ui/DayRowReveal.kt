package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults

private const val RevealStartMillis = 120
private const val RevealStepMillis = 56
private const val RevealEnterMillis = 260
private const val LastRevealIndex = 10
private const val CardGroupCount = 5
private const val CardRevealDurationMillis = RevealStartMillis + (CardGroupCount - 1) * RevealStepMillis + RevealEnterMillis
private const val BlurSteps = 24

@Stable
internal class DaySheetRevealState(val cardMotion: Boolean, val blurEffects: List<BlurEffect?>) {
    val progress = Animatable(0f)
    var active by mutableStateOf(true)
}

internal val LocalDaySheetReveal = staticCompositionLocalOf<DaySheetRevealState?> { null }
private val LocalDaySheetPreparationRows = compositionLocalOf { Int.MAX_VALUE }

@Composable
internal fun rememberDaySheetReveal(show: Boolean, cardMotion: Boolean = false): DaySheetRevealState {
    val density = LocalDensity.current
    val state = remember(density, cardMotion) {
        val blurRadius = with(density) { 12.dp.toPx() }
        val effects = if (cardMotion) List(BlurSteps + 1) { step ->
            if (step == 0) null else {
                val radius = blurRadius * step / BlurSteps
                BlurEffect(radius, radius, TileMode.Decal)
            }
        } else emptyList()
        DaySheetRevealState(cardMotion, effects)
    }
    LaunchedEffect(show, state) {
        if (!show) return@LaunchedEffect
        state.active = true
        state.progress.snapTo(0f)
        val duration = if (cardMotion) CardRevealDurationMillis else 480
        state.progress.animateTo(1f, tween(duration, easing = LinearEasing))
        state.active = false
    }
    return state
}

@Composable
internal fun DayRowReveal(
    index: Int,
    preparationIndex: Int = index,
    content: @Composable () -> Unit,
) {
    if (preparationIndex >= LocalDaySheetPreparationRows.current) {
        Spacer(Modifier.fillMaxWidth().height(60.dp))
        return
    }
    val reveal = LocalDaySheetReveal.current
    Box(
        modifier = Modifier.fillMaxWidth().then(
            if (reveal?.active == true) Modifier.graphicsLayer {
                if (reveal.cardMotion) {
                    val elapsed = reveal.progress.value * CardRevealDurationMillis
                    val fraction = ((elapsed - RevealStartMillis - index.coerceIn(0, CardGroupCount - 1) * RevealStepMillis) /
                        RevealEnterMillis).coerceIn(0f, 1f)
                    val progress = FastOutSlowInEasing.transform(fraction)
                    alpha = progress
                    translationY = (1f - progress) * 8.dp.toPx()
                    scaleX = 0.97f + 0.03f * progress
                    scaleY = scaleX
                    renderEffect = if (progress > 0f && progress < 1f) {
                        reveal.blurEffects[((1f - progress) * BlurSteps).roundToInt()]
                    } else null
                } else {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = ((reveal.progress.value * 480f - index.coerceAtMost(LastRevealIndex) * 24f) / 180f).coerceIn(0f, 1f)
                }
            } else Modifier,
        ),
    ) {
        content()
    }
}

@Composable
internal fun DaySheetPreparation(canPrepare: () -> Boolean = { true }, content: @Composable () -> Unit) {
    var rows by remember { mutableIntStateOf(0) }
    LaunchedEffect(canPrepare) {
        while (rows <= LastRevealIndex) {
            snapshotFlow { canPrepare() }.first { it }
            repeat(2) { withFrameNanos { } }
            if (canPrepare()) rows++
        }
        snapshotFlow { canPrepare() }.first { it }
        rows = Int.MAX_VALUE
    }
    SubcomposeLayout(
        modifier = Modifier.widthIn(max = BottomSheetDefaults.maxWidth).fillMaxWidth()
            .padding(horizontal = GlassBottomSheetDefaults.InsideMargin.width)
            .clearAndSetSemantics { }.focusProperties { canFocus = false },
    ) { constraints ->
        val prepared = subcompose(Unit) {
            CompositionLocalProvider(LocalDaySheetPreparationRows provides rows) { content() }
        }.map { it.measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)) }
        // 放在主页不透明内容后面绘制，提前完成控件、字形和绘制资源的首次初始化。
        layout(0, 0) { prepared.forEach { it.placeRelative(0, 0) } }
    }
}
