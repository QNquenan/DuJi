package com.quenan.duji.ui

import android.graphics.RuntimeShader
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.runtime.NavChange
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val Open = NavSettleSpec.Tween(720, Easing { 1f - (1f - it).pow(4.5f) })
private val Close = NavSettleSpec.Tween(540, Easing { 1f - (1f - it).pow(3) })
private val OpenMotion = NavMotion(programmatic = Open, commit = Close, cancel = Open)
private val CloseMotion = NavMotion(programmatic = Close, commit = Close, cancel = Open)

internal class ChangelogFlip(private val opening: () -> Boolean) : NavTransition {
    var showingLog by mutableStateOf(false)
    var bounds by mutableStateOf(Rect.Zero)
    var face by mutableStateOf<GraphicsLayer?>(null)
    override val motion get() = if (opening()) OpenMotion else CloseMotion
    override fun Modifier.transformEntry(scope: NavTransitionScope) = this
    override fun handlesCornerClip(scope: NavTransitionScope) = true
    override fun scrimFraction(scope: NavTransitionScope) = 0f
}

private const val BackgroundShrink = 0.9f
private const val BackgroundResolution = 0.5f

// 导航进度走完整的展开曲线，反解时间让翻转提前结束。拖动返回时两面共用手势进度。
private fun NavTransitionScope.flipRotation(growth: Float): Float = when {
    growth <= 0f -> 0f
    growth >= 1f -> 1f
    gesture != null -> growth
    change == NavChange.Pop -> {
        val elapsed = (1f - growth.pow(1f / 3f)) * Close.durationMillis
        (1f - elapsed / 460f).coerceAtLeast(0f).pow(3)
    }
    else -> {
        val elapsed = (1f - (1f - growth).pow(1f / 4.5f)) * Open.durationMillis
        1f - (1f - elapsed / 600f).coerceAtLeast(0f).pow(4.5f)
    }
}

private fun expansion(growth: Float): Float =
    ((growth - 0.4f) / 0.6f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

private fun bendCurve(rotation: Float): Float = sin(PI * rotation).toFloat()

private fun GraphicsLayerScope.frontBend(curve: Float): Float {
    val amount = 0.35f * curve
    return if (amount * size.width / 2f >= 0.5f) amount else 0f
}

private fun GraphicsLayerScope.backBend(curve: Float): Float {
    val pixels = 110.dp.toPx() * curve
    return if (pixels >= 0.5f) -pixels else 0f
}

@Composable
internal fun UpdateFlipBackground(flip: ChangelogFlip, dark: Boolean, content: @Composable (Modifier) -> Unit) {
    val nav = LocalNavTransitionScope.current
    val rotation = remember(nav, flip) {
        computedStateOf { if (flip.showingLog) nav.flipRotation(nav.relativeDepth) else 0f }
    }
    val lifted by remember(rotation) { computedStateOf { rotation.value > 0f } }
    val covered by remember(nav, flip) { computedStateOf { flip.showingLog && nav.relativeDepth >= 1f } }
    val dim = StatusColors.updateFlipDim(dark)
    val surface = MiuixTheme.colorScheme.surface
    val face = rememberGraphicsLayer()
    val source = remember { CardPosition() }
    val mirror = remember { FlipShader(MirrorShader) }
    DisposableEffect(flip, face) {
        flip.face = face
        onDispose {
            flip.face = null
            flip.bounds = Rect.Zero
        }
    }
    val card = Modifier.onGloballyPositioned {
        source.card = it
        source.update(flip)
    }.drawWithCache {
        face.record { drawContent() }
        onDrawWithContent { if (!lifted) drawLayer(face) }
    }
    Box(
        Modifier.fillMaxSize().onGloballyPositioned {
            source.host = it
            source.update(flip)
        }.drawWithCache {
            if (covered) return@drawWithCache onDrawWithContent { }
            if (!lifted || size.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }

            val buffer = IntSize(
                (size.width * BackgroundResolution).roundToInt().coerceAtLeast(1),
                (size.height * BackgroundResolution).roundToInt().coerceAtLeast(1),
            )
            val sx = buffer.width / size.width
            val sy = buffer.height / size.height
            val background = obtainGraphicsLayer()
            background.record(size = buffer) {
                scale(sx, sy, Offset.Zero) { this@record.drawContent() }
            }
            // 一次补足缩到 90% 时的镜像边缘，动画只改变取景范围和模糊半径。
            val mirrored = mirror.effect(buffer.toSize(), BackgroundShrink)
            val maxBlur = 12.dp.toPx() * BackgroundResolution * BackgroundShrink
            val steps = (maxBlur * 2f).roundToInt().coerceAtLeast(1)
            val effects = arrayOfNulls<RenderEffect>(steps + 1)
            onDrawWithContent {
                val progress = rotation.value
                val step = (progress * steps).roundToInt()
                val shrink = lerp(1f, BackgroundShrink, progress)
                if (step == 0) {
                    drawRect(surface)
                    scale(shrink) { this@onDrawWithContent.drawContent() }
                } else {
                    background.renderEffect = effects[step] ?: run {
                        val blur = maxBlur * step / steps
                        BlurEffect(mirrored, blur, blur, TileMode.Mirror).also { effects[step] = it }
                    }
                    scale(shrink / BackgroundShrink) {
                        scale(1f / sx, 1f / sy, Offset.Zero) { drawLayer(background) }
                    }
                }
                drawRect(dim, alpha = progress)
            }
        }.graphicsLayer(),
    ) {
        content(card)
    }
}

private class CardPosition {
    var host: LayoutCoordinates? = null
    var card: LayoutCoordinates? = null

    fun update(flip: ChangelogFlip) {
        val parent = host?.takeIf { it.isAttached } ?: return
        val child = card?.takeIf { it.isAttached } ?: return
        flip.bounds = Rect(parent.localPositionOf(child, Offset.Zero), child.size.toSize())
    }
}

@Composable
internal fun ChangelogFlipLayer(flip: ChangelogFlip, screenCorner: Dp, content: @Composable () -> Unit) {
    DisposableEffect(flip) {
        flip.showingLog = true
        onDispose { flip.showingLog = false }
    }
    val nav = LocalNavTransitionScope.current
    val frontRotation by remember(nav) {
        computedStateOf { nav.flipRotation(nav.relativeDepth + 1f).coerceAtMost(0.5f) }
    }
    val backRotation by remember(nav) {
        computedStateOf { nav.flipRotation(nav.relativeDepth + 1f).coerceAtLeast(0.5f) }
    }
    val bounds = flip.bounds
    val face = flip.face
    val bend = remember { FlipShader(BendShader) }
    val density = LocalDensity.current
    val radius = UiSpacing.updateCardCorner
    val targetRadius = if (screenCorner > radius) screenCorner else radius
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                if (bounds.isEmpty) return@graphicsLayer
                val rotation = backRotation
                if (rotation <= 0.5f) {
                    alpha = 0f
                    return@graphicsLayer
                }
                val growth = nav.relativeDepth + 1f
                if (growth >= 1f) return@graphicsLayer
                val expand = expansion(growth)
                val curve = bendCurve(rotation)
                val scale = lerp(bounds.width / size.width, 1f, expand)
                val visible = lerp(bounds.height, size.height, expand) / scale
                cameraDistance = 40f * this.density
                transformOrigin = TransformOrigin(0.5f, visible / (2f * size.height))
                scaleX = scale
                scaleY = scale
                rotationX = 180f * (rotation - 1f)
                translationX = (bounds.center.x - size.width / 2f) * (1f - expand)
                translationY = lerp(bounds.center.y, size.height / 2f, expand) +
                    bounds.height * 0.5f * curve - visible / 2f
                // 侧立时透视变换会放大着色器的裁切范围，先在平面图层上完成弯曲。
                if (backBend(curve) != 0f) compositingStrategy = CompositingStrategy.Offscreen
            }.graphicsLayer {
                val rotation = backRotation
                if (bounds.isEmpty || rotation <= 0.5f || rotation >= 1f) return@graphicsLayer
                val amount = backBend(bendCurve(rotation))
                if (amount != 0f) renderEffect = bend.effect(size, amount)
            }.graphicsLayer {
                if (bounds.isEmpty || backRotation <= 0.5f) return@graphicsLayer
                val growth = nav.relativeDepth + 1f
                if (growth >= 1f) return@graphicsLayer
                val expand = expansion(growth)
                val scale = lerp(bounds.width / size.width, 1f, expand)
                val height = lerp(bounds.height, size.height, expand) / scale
                clip = true
                shape = RevealShape(height, (radius + (targetRadius - radius) * expand) / scale)
            },
        ) { content() }
        if (face != null && !bounds.isEmpty) {
            val bleed = with(density) { bounds.left.coerceIn(0f, 24.dp.toPx()) }
            Spacer(
                Modifier.align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset { IntOffset((bounds.left - bleed).roundToInt(), bounds.top.roundToInt()) }
                    .wrapContentSize(AbsoluteAlignment.TopLeft, unbounded = true)
                    .requiredSize(with(density) { (bounds.width + 2 * bleed).toDp() }, with(density) { bounds.height.toDp() })
                    .graphicsLayer {
                        val rotation = frontRotation
                        if (rotation <= 0f || rotation >= 0.5f) {
                            alpha = 0f
                            return@graphicsLayer
                        }
                        val curve = bendCurve(rotation)
                        cameraDistance = 40f * this.density
                        rotationX = 180f * rotation
                        translationY = bounds.height * 0.5f * curve
                        if (frontBend(curve) != 0f) compositingStrategy = CompositingStrategy.Offscreen
                    }.graphicsLayer {
                        val rotation = frontRotation
                        if (rotation <= 0f || rotation >= 0.5f) return@graphicsLayer
                        val amount = frontBend(bendCurve(rotation))
                        if (amount != 0f) renderEffect = bend.effect(size, amount)
                    }.drawBehind {
                        translate(left = bleed) { drawLayer(face) }
                    },
            )
        }
    }
}

private class RevealShape(private val height: Float, private val corner: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        GlassShape(corner).createOutline(Size(size.width, height), layoutDirection, density)
}

private class FlipShader(source: String) {
    private val shader by lazy { RuntimeShader(source) }
    private var extent = Size.Zero

    fun effect(size: Size, amount: Float): RenderEffect {
        if (extent != size) {
            shader.setFloatUniform("extent", size.width, size.height)
            extent = size
        }
        shader.setFloatUniform("amount", amount)
        return android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "page").asComposeRenderEffect()
    }
}

private const val MirrorShader = """
uniform shader page;
uniform float2 extent;
uniform float amount;
half4 main(float2 xy) {
    float2 center = extent * 0.5;
    return page.eval(extent - abs(abs((xy - center) / amount + center) - extent));
}
"""

private const val BendShader = """
uniform shader page;
uniform float2 extent;
uniform float amount;
half4 main(float2 xy) {
    float u = xy.y / max(extent.y, 1.0);
    float mid = extent.x * 0.5;
    float delta = amount > 0.0 ? amount * (2.0 * u * u - 1.0) : amount * u * u * u / max(mid, 1.0);
    float x = mid + (xy.x - mid) / max(0.2, 1.0 + delta);
    if (x < 0.0 || x >= extent.x) return half4(0.0);
    return page.eval(float2(x, xy.y));
}
"""
