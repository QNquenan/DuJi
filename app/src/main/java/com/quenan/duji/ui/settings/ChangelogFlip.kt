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
import androidx.compose.runtime.State
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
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

private val Open = NavSettleSpec.Tween(720, Easing { 1f - (1f - it).pow(4.5f) })
private val Close = NavSettleSpec.Tween(540, Easing { 1f - (1f - it).pow(3) })
private val OpenMotion = NavMotion(programmatic = Open, commit = Close, cancel = Open)
private val CloseMotion = NavMotion(programmatic = Close, commit = Close, cancel = Open)

internal class ChangelogFlip(private val opening: () -> Boolean) : NavTransition {
    var bounds by mutableStateOf(Rect.Zero)
    var face by mutableStateOf<GraphicsLayer?>(null)
    override val motion get() = if (opening()) OpenMotion else CloseMotion
    override fun Modifier.transformEntry(scope: NavTransitionScope) = this
    override fun handlesCornerClip(scope: NavTransitionScope) = true
    override fun scrimFraction(scope: NavTransitionScope) = 0f
}

private class FlipFrame(val rotation: Float, growth: Float) {
    val curve = if (rotation in 0f..1f) sin(PI * rotation).toFloat() else 0f
    val expand = ((growth - 0.4f) / 0.6f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
}

@Composable
private fun rememberFlipFrame(): State<FlipFrame> {
    val nav = LocalNavTransitionScope.current
    return remember(nav) {
        computedStateOf {
            val depth = nav.relativeDepth + if (nav.entryKey == AppRoute.Changelog) 1f else 0f
            val growth = depth.coerceIn(0f, 1f)
            // 导航进度走完整的展开曲线，反解时间让翻转提前结束。拖动返回时两面共用手势进度。
            val rotation = when {
                nav.gesture != null -> growth
                nav.change == NavChange.Pop -> {
                    val elapsed = (1f - growth.pow(1f / 3f)) * Close.durationMillis
                    (1f - elapsed / 460f).coerceAtLeast(0f).pow(3)
                }
                else -> {
                    val elapsed = (1f - (1f - growth).pow(1f / 4.5f)) * Open.durationMillis
                    1f - (1f - elapsed / 600f).coerceAtLeast(0f).pow(4.5f)
                }
            }
            FlipFrame(rotation, growth)
        }
    }
}

@Composable
internal fun UpdateFlipBackground(flip: ChangelogFlip, dark: Boolean, content: @Composable (Modifier) -> Unit) {
    val frame by rememberFlipFrame()
    val dim = StatusColors.updateFlipDim(dark)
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
    }.drawWithContent {
        face.record { this@drawWithContent.drawContent() }
        if (frame.rotation <= 0f) drawLayer(face)
    }
    Box(
        Modifier.fillMaxSize().onGloballyPositioned {
            source.host = it
            source.update(flip)
        }.drawWithContent {
            drawContent()
            val progress = frame.rotation
            if (progress > 0f) drawRect(dim, alpha = progress)
        }.graphicsLayer {
            val progress = frame.rotation
            renderEffect = if (progress > 0f) mirror.effect(size, 1f - 0.1f * progress) else null
        }.graphicsLayer {
            val blur = 12.dp.toPx() * frame.rotation
            renderEffect = if (blur > 0.01f) BlurEffect(blur, blur, TileMode.Mirror) else null
        },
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
    val frame by rememberFlipFrame()
    val bounds = flip.bounds
    val face = flip.face
    val front = remember { FlipShader(BendShader) }
    val back = remember { FlipShader(BendShader) }
    val density = LocalDensity.current
    val radius = UiSpacing.updateCardCorner
    val targetRadius = if (screenCorner > radius) screenCorner else radius
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val p = frame
                if (bounds.isEmpty || p.expand >= 1f) {
                    alpha = 1f
                    scaleX = 1f
                    scaleY = 1f
                    rotationX = 0f
                    translationX = 0f
                    translationY = 0f
                    transformOrigin = TransformOrigin.Center
                    compositingStrategy = CompositingStrategy.Auto
                } else {
                    val scale = lerp(bounds.width / size.width, 1f, p.expand)
                    val visible = lerp(bounds.height, size.height, p.expand) / scale
                    alpha = if (p.rotation > 0.5f) 1f else 0f
                    cameraDistance = 40f * this.density
                    transformOrigin = TransformOrigin(0.5f, visible / (2f * size.height))
                    scaleX = scale
                    scaleY = scale
                    rotationX = 180f * (p.rotation - 1f)
                    translationX = (bounds.center.x - size.width / 2f) * (1f - p.expand)
                    translationY = lerp(bounds.center.y, size.height / 2f, p.expand) +
                        bounds.height * 0.5f * p.curve - visible / 2f
                    compositingStrategy = CompositingStrategy.Offscreen
                }
            }.graphicsLayer {
                val p = frame
                renderEffect = if (p.rotation > 0.5f && p.rotation < 1f) {
                    back.effect(size, -110.dp.toPx() * p.curve)
                } else null
            }.graphicsLayer {
                val growth = frame.expand
                clip = !bounds.isEmpty && growth < 1f
                if (clip) {
                    val scale = lerp(bounds.width / size.width, 1f, growth)
                    val height = lerp(bounds.height, size.height, growth) / scale
                    shape = RevealShape(height, (radius + (targetRadius - radius) * growth) / scale)
                }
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
                        val p = frame
                        alpha = if (p.rotation < 0.5f) 1f else 0f
                        cameraDistance = 40f * this.density
                        rotationX = 180f * p.rotation
                        translationY = bounds.height * 0.5f * p.curve
                        compositingStrategy = CompositingStrategy.Offscreen
                    }.graphicsLayer {
                        val p = frame
                        renderEffect = if (p.rotation > 0f && p.rotation < 0.5f) {
                            front.effect(size, 0.35f * p.curve)
                        } else null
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

    fun effect(size: Size, amount: Float): androidx.compose.ui.graphics.RenderEffect {
        shader.setFloatUniform("extent", size.width, size.height)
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
