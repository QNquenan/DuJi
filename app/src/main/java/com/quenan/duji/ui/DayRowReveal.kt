package com.quenan.duji.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

internal val LocalDaySheetOpenedAt = staticCompositionLocalOf<Long?> { null }

@Composable
internal fun DayRowReveal(index: Int, minHeight: Dp = 60.dp, content: @Composable () -> Unit) {
    val openedAt = LocalDaySheetOpenedAt.current
    val enter = remember { openedAt != null && SystemClock.uptimeMillis() - openedAt < 1_000 }
    var ready by remember { mutableStateOf(!enter) }
    var animating by remember { mutableStateOf(enter) }
    val progress = remember { Animatable(if (enter) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!enter) return@LaunchedEffect
        val scheduledAt = requireNotNull(openedAt) + 120L + index.coerceAtMost(10) * 56L
        delay((scheduledAt - SystemClock.uptimeMillis()).coerceAtLeast(0))
        ready = true
        withFrameNanos { }
        progress.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        animating = false
    }
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight)
            .then(if (animating) Modifier.graphicsLayer {
                val fraction = progress.value
                alpha = fraction
                translationY = (1f - fraction) * 8.dp.toPx()
                scaleX = 0.97f + 0.03f * fraction
                scaleY = scaleX
            } else Modifier),
    ) {
        if (ready) content()
    }
}
