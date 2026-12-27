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
import androidx.compose.runtime.mutableLongStateOf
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
internal class DaySheetRevealState(
    val cardMotion: Boolean,
    val blurEffects: List<BlurEffect?>,
    initiallyActive: Boolean = true,
) {
    val progress = Animatable(0f)
    var active by mutableStateOf(initiallyActive)
        private set

    suspend fun play(startMillis: Int = 0) {
        val duration = if (cardMotion) CardRevealDurationMillis else 480
        progress.snapTo(startMillis.toFloat() / duration)
        active = true
        progress.animateTo(1f, tween(duration - startMillis, easing = LinearEasing))
        active = false
    }
}

internal val LocalDaySheetReveal = staticCompositionLocalOf<DaySheetRevealState?> { null }
private val LocalDaySheetPreparationRows = compositionLocalOf { Int.MAX_VALUE }

@Composable
private fun rememberRevealEffects(): List<BlurEffect?> {
    val density = LocalDensity.current
    return remember(density) {
        val blurRadius = with(density) { 12.dp.toPx() }
        List(BlurSteps + 1) { step ->
            if (step == 0) null else {
                val radius = blurRadius * step / BlurSteps
                BlurEffect(radius, radius, TileMode.Decal)
            }
        }
    }
}

@Composable
internal fun rememberDaySheetReveal(show: Boolean, cardMotion: Boolean = false): DaySheetRevealState {
    val effects = if (cardMotion) rememberRevealEffects() else emptyList()
    val state = remember(cardMotion, effects) { DaySheetRevealState(cardMotion, effects) }
    LaunchedEffect(show, state) {
        if (show) state.play()
    }
    return state
}

@Composable
internal fun rememberCardSwitchReveal(itemId: Long): DaySheetRevealState {
    val effects = rememberRevealEffects()
    val previousId = remember { mutableLongStateOf(itemId) }
    val state = remember(itemId, effects, previousId) {
        DaySheetRevealState(cardMotion = true, blurEffects = effects, initiallyActive = previousId.longValue != itemId)
    }
    LaunchedEffect(state) {
        if (state.active) {
            previousId.longValue = itemId
            state.play(startMillis = RevealStartMillis)
        }
    }
    return state
}

@Composable
internal fun Modifier.dayRowReveal(reveal: DaySheetRevealState?, index: Int): Modifier {
    if (reveal?.active != true) return this
    return graphicsLayer {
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
    }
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
    Box(Modifier.fillMaxWidth().dayRowReveal(LocalDaySheetReveal.current, index)) {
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
            .graphicsLayer { alpha = 0f }
            .clearAndSetSemantics { }.focusProperties { canFocus = false },
    ) { constraints ->
        val prepared = subcompose(Unit) {
            CompositionLocalProvider(LocalDaySheetPreparationRows provides rows) { content() }
        }.map { it.measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)) }
        layout(0, 0) { prepared.forEach { it.placeRelative(0, 0) } }
    }
}
