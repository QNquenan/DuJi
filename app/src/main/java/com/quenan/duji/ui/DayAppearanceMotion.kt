package com.quenan.duji.ui

import android.view.RoundedCorner
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.quenan.duji.ui.theme.UiSpacing
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.squircle.addSquircleRect

internal val DayAppearanceEasing = CubicBezierEasing(0.3f, 0.5f, 0.2f, 1f)

@Stable
internal class DayAppearanceMotion {
    val enter = Animatable(0f)
    val scale = Animatable(0.65f)
    val editOffset = Animatable(0f)
    val sheetOffset = Animatable(0f)
    val buttonScale = Animatable(1.5f)
    val buttonAlpha = Animatable(1f)
    val tools = Animatable(0f)
    val coverAlpha = Animatable(1f)
    val chromeAlpha = Animatable(1f)
    var entered by mutableStateOf(false)
    var editing by mutableStateOf(false)
    var moving by mutableStateOf(true)
    var liveVisible by mutableStateOf(false)
    var toolbarHeight by mutableFloatStateOf(0f)
    var captured by mutableStateOf(false)
    var snapshotReady by mutableStateOf(false)
    var snapshotImage by mutableStateOf<ImageBitmap?>(null)

    fun previewScale() = if (entered) scale.value else 1f - 0.35f * enter.value
    fun offsetFraction() = ((1f - previewScale()) / 0.35f).coerceIn(0f, 1f)

    suspend fun enter() {
        moving = true
        coroutineScope {
            launch { enter.animateTo(1f, tween(380, easing = DayAppearanceEasing)) }
            launch { buttonScale.animateTo(1f, tween(380, easing = DayAppearanceEasing)) }
            launch { tools.animateTo(1f, tween(380, easing = DayAppearanceEasing)) }
        }
        entered = true
        moving = false
    }

    suspend fun edit() {
        moving = true
        liveVisible = true
        coroutineScope {
            launch { scale.animateTo(0.75f, tween(400, easing = DayAppearanceEasing)) }
            launch { editOffset.animateTo(1f, tween(400, easing = DayAppearanceEasing)) }
        }
        moving = false
        coverAlpha.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
    }

    suspend fun exit(applied: Boolean) {
        moving = true
        liveVisible = true
        coroutineScope {
            launch { scale.animateTo(1f, tween(500, easing = DayAppearanceEasing)) }
            launch { buttonScale.animateTo(1.5f, tween(500, easing = DayAppearanceEasing)) }
            launch { tools.animateTo(0f, tween(500, easing = DayAppearanceEasing)) }
            launch { coverAlpha.animateTo(if (applied) 0f else 1f, tween(400, easing = DayAppearanceEasing)) }
            if (!applied) launch { chromeAlpha.animateTo(0f, tween(500, easing = DayAppearanceEasing)) }
        }
    }
}

internal class DayPreviewShape(private val corners: List<Float>, private val minimum: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(Path().apply {
            addSquircleRect(size.width, size.height, corners[0].coerceAtLeast(minimum),
                corners[1].coerceAtLeast(minimum), corners[2].coerceAtLeast(minimum), corners[3].coerceAtLeast(minimum))
        })
}

@Composable
internal fun rememberDayPreviewCorners(): List<Float> {
    val context = LocalContext.current
    val density = LocalDensity.current
    val size = LocalWindowInfo.current.containerSize
    return remember(context, density, size) {
        val fallback = with(density) { UiSpacing.appearancePreviewCorner.toPx() }
        val measured = runCatching {
            val manager = context.getSystemService(WindowManager::class.java)
            val metrics = manager.currentWindowMetrics
            val full = manager.maximumWindowMetrics.bounds
            if (metrics.bounds.width() < full.width() * 0.95f || metrics.bounds.height() < full.height() * 0.95f) null
            else listOf(RoundedCorner.POSITION_TOP_LEFT, RoundedCorner.POSITION_TOP_RIGHT,
                RoundedCorner.POSITION_BOTTOM_RIGHT, RoundedCorner.POSITION_BOTTOM_LEFT).map {
                metrics.windowInsets.getRoundedCorner(it)?.radius?.toFloat() ?: 0f
            }.takeIf { it.any { radius -> radius > 0f } }
        }.getOrNull()
        measured ?: List(4) { fallback }
    }
}
