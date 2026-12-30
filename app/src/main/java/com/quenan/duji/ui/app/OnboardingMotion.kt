package com.quenan.duji.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.nav.runtime.NavChange
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope

internal const val LanguageMillis = 1500
internal const val LanguageBackMillis = 520
internal val portalCurve = CubicBezierEasing(0.32f, 0.94f, 0.6f, 1f)
internal val markSpring = FloatSpringSpec(dampingRatio = 0.9f, stiffness = 48.7383f)
internal val liftSpring = FloatSpringSpec(dampingRatio = 0.9f, stiffness = 61.685f)
internal val buttonSpring = FloatSpringSpec(dampingRatio = 0.9f, stiffness = 64.888f)
internal val returnLiftEnd = liftSpring.atMillis(LanguageBackMillis - 90f)

internal fun FloatSpringSpec.atMillis(elapsed: Float): Float =
    if (elapsed <= 0f) 0f else getValueFromNanos((elapsed * 1_000_000).toLong(), 0f, 1f, 0f)

internal fun Float.segment(start: Float, duration: Float) = ((this - start) / duration).coerceIn(0f, 1f)

internal val NavTransitionScope.returning get() = gesture != null || change == NavChange.Pop

// 大范围模糊在半分辨率合成，清晰帧直接绘制原内容。
internal fun Modifier.onboardingBlur(
    tileMode: TileMode = TileMode.Clamp,
    radiusPx: Float? = null,
    steps: Int = 16,
    amount: () -> Float,
) = drawWithCache {
    if (size.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }
    val buffer = IntSize((size.width / 2).roundToInt().coerceAtLeast(1), (size.height / 2).roundToInt().coerceAtLeast(1))
    val sx = buffer.width / size.width
    val sy = buffer.height / size.height
    val layer = obtainGraphicsLayer()
    val maximum = (radiusPx ?: 8.dp.toPx()) / 2
    val effects = arrayOfNulls<RenderEffect>(steps + 1)
    onDrawWithContent {
        val step = (amount().coerceIn(0f, 1f) * effects.lastIndex).roundToInt()
        if (step == 0) {
            drawContent()
        } else {
            layer.record(size = buffer) {
                scale(sx, sy, Offset.Zero) { this@onDrawWithContent.drawContent() }
            }
            layer.renderEffect = effects[step] ?: run {
                val radius = maximum * step / effects.lastIndex
                BlurEffect(null, radius, radius, tileMode).also { effects[step] = it }
            }
            scale(1f / sx, 1f / sy, Offset.Zero) { drawLayer(layer) }
        }
    }
}
