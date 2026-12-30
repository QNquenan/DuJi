package com.quenan.duji.ui

import android.graphics.RuntimeShader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.NextForward
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.symbol.toImageVector

private const val introMillis = 2150f

@Composable
internal fun onboardingStartBottom(): Dp = (LocalConfiguration.current.screenHeightDp * 0.31f).dp
    .coerceIn(UiSpacing.onboardingStartSize / 2, UiSpacing.onboardingStartBottom)

@Composable
internal fun OnboardingHero(
    welcome: Boolean,
    playIntro: Boolean = false,
    finishing: Boolean = false,
    onNext: () -> Unit,
) {
    val nav = LocalNavTransitionScope.current
    val intro = remember(playIntro) { Animatable(if (playIntro) 0f else introMillis) }
    if (playIntro) {
        LaunchedEffect(Unit) {
            intro.animateTo(introMillis, tween(introMillis.toInt(), easing = LinearEasing))
        }
    }
    val compact = LocalConfiguration.current.screenHeightDp < 500
    val center = if (compact) 0.3f else 0.41f
    val captionGap = if (compact) UiSpacing.onboardingBar else UiSpacing.onboardingCaptionOffset
    val backdrop = rememberBlurBackdrop()
    val markMaterial = rememberMarkMaterial(backdrop)
    val blurSteps = remember { arrayOfNulls<RenderEffect>(21) }
    Box(Modifier.fillMaxSize()) {
        WelcomeGlow(backdrop, finishing, intro = { intro.value })
        Text(
            text = stringResource(R.string.app_name),
            color = StatusColors.onboardingMark,
            fontSize = if (compact) 38.sp else 52.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).graphicsLayer {
                val enter = markSpring.atMillis(intro.value - 300f).coerceAtMost(1f)
                val depth = nav.relativeDepth.coerceIn(0f, 1f)
                val elapsed = depth * LanguageMillis
                val back = nav.returning
                val fade = if (back) depth else portalCurve.transform(elapsed.segment(83f, 280f))
                val zoom = if (back) depth else portalCurve.transform(elapsed.segment(233f, 330f))
                val lift = if (back) depth else liftSpring.atMillis(elapsed - 83f)
                alpha = enter * (1f - fade)
                scaleX = 0.848f + 0.152f * enter + 0.1f * zoom
                scaleY = scaleX
                translationY = nav.layoutSize.height * (center - 0.5f + (1f - enter) * 0.09f) - 199.dp.toPx() * lift
                val blur = if (back) depth else portalCurve.transform(elapsed.segment(167f, 250f))
                val step = (blur * blurSteps.lastIndex).roundToInt()
                renderEffect = if (step == 0 || alpha <= 0f) null else blurSteps[step] ?: run {
                    val radius = 80f * step / blurSteps.lastIndex
                    BlurEffect(null, radius, radius, TileMode.Decal).also { blurSteps[step] = it }
                }
            }.then(markMaterial),
        )
        if (welcome) {
            val buttonVisible by remember(nav, intro) {
                computedStateOf { intro.value >= 700f && nav.relativeDepth < 0.28f }
            }
            if (buttonVisible) GlassIconButton(
                onClick = { if (!nav.isRunning) onNext() },
                size = UiSpacing.onboardingStartSize,
                backdrop = backdrop,
                fill = StatusColors.onboardingGlass,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = onboardingStartBottom() - UiSpacing.onboardingStartSize / 2)
                    .graphicsLayer {
                        val enter = buttonSpring.atMillis(intro.value - 700f).coerceAtMost(1f)
                        val depth = nav.relativeDepth
                        val handoff = if (nav.returning) 1f - depth.segment(0f, 0.28f)
                        else 1f - depth.segment(0f, 0.08f)
                        translationY = if (nav.returning) -92.dp.toPx() * (1f - sin(handoff * 1.5707964f)) else 0f
                        alpha = enter * handoff
                        scaleX = 0.8f + 0.2f * enter
                        scaleY = scaleX
                    },
            ) {
                Icon(
                    imageVector = remember { MiuixIcons.Symbol.NextForward.toImageVector() },
                    contentDescription = stringResource(R.string.onboarding_continue),
                    tint = StatusColors.onboardingArrow,
                    modifier = Modifier.size(UiSpacing.onboardingStartSize / 2),
                )
            }
        } else {
            Text(
                text = stringResource(R.string.onboarding_ready),
                modifier = Modifier.align(Alignment.Center).padding(horizontal = onboardingInset()).graphicsLayer {
                    translationY = nav.layoutSize.height * (center - 0.5f) + captionGap.toPx() + size.height / 2
                },
                fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center,
                color = StatusColors.onboardingSummary,
            )
            OnboardingButton(
                onClick = onNext, finish = true,
                modifier = Modifier.align(Alignment.BottomCenter).horizontalCutoutPadding().navigationBarsPadding(),
            )
        }
    }
}

@Composable
private fun rememberMarkMaterial(backdrop: LayerBackdrop?): Modifier {
    if (backdrop == null) return Modifier
    val density = LocalDensity.current.density
    return remember(backdrop, density) {
        val edge = RuntimeShader(MarkEdgeShader).apply { setFloatUniform("inset", density * 0.75f) }
        val effect = android.graphics.RenderEffect.createRuntimeShaderEffect(edge, "glyph").asComposeRenderEffect()
        Modifier.graphicsLayer { renderEffect = effect }.textureBlur(
            backdrop = backdrop,
            shape = RectangleShape,
            blurRadius = 18f,
            colors = BlurColors(
                listOf(
                    BlendColorEntry(StatusColors.onboardingMarkShade, BlurBlendMode.Luminosity),
                    BlendColorEntry(StatusColors.onboardingMarkLight, BlurBlendMode.Overlay),
                    BlendColorEntry(StatusColors.onboardingMarkGlow, BlurBlendMode.Plus),
                    BlendColorEntry(Color.White.copy(alpha = 0.14f), BlurBlendMode.Plus),
                ),
                saturation = 1.35f,
            ),
            contentBlendMode = BlendMode.DstIn,
        )
    }
}

private const val MarkEdgeShader = """
    uniform shader glyph;
    uniform float inset;
    half4 main(float2 p) {
        half4 ink = glyph.eval(p);
        float2 offset = float2(0.65, 1.0) * inset;
        half top = 1.0 - glyph.eval(p - offset).a;
        half bottom = 1.0 - glyph.eval(p + offset).a;
        half rim = 1.0 - min(glyph.eval(p - offset * 2.0).a, glyph.eval(p + offset * 2.0).a);
        half3 tint = ink.rgb * (1.0 - rim * 0.16);
        return half4(mix(tint, half3(ink.a), max(top, bottom * 0.8)), ink.a);
    }
"""

@Composable
private fun WelcomeGlow(backdrop: LayerBackdrop?, finishing: Boolean, intro: () -> Float) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var seconds by remember { mutableFloatStateOf(0f) }
    if (!finishing) {
        LaunchedEffect(lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val start = withFrameNanos { it }
                val offset = seconds
                while (isActive) {
                    withFrameNanos { seconds = offset + (it - start) / 1_000_000_000f }
                }
            }
        }
    }

    // 只缩小流光图层，文字和玻璃按钮始终按屏幕分辨率绘制。
    Spacer(
        Modifier.fillMaxSize().pageBackdrop(backdrop).layout { measurable, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val layer = measurable.measure(Constraints.fixed((width / 4).coerceAtLeast(1), (height / 4).coerceAtLeast(1)))
            layout(width, height) {
                layer.placeWithLayer(0, 0) {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = width.toFloat() / layer.width
                    scaleY = height.toFloat() / layer.height
                    compositingStrategy = CompositingStrategy.Offscreen
                }
            }
        }.drawWithCache {
            val radius = size.maxDimension * 0.62f
            fun light(color: Color) = Brush.radialGradient(
                listOf(color, color.copy(alpha = 0f)), center = Offset.Zero, radius = radius,
            )
            val primary = StatusColors.onboardingGlow.map(::light)
            val secondary = StatusColors.onboardingHighlight.map(::light)
            val edge = Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.55f), 0.4f to Color.Transparent, 1f to Color.White,
            )
            val waveRadius = size.center.getDistance()
            val veil = Brush.radialGradient(
                0f to Color.Transparent, 0.5f to Color.Transparent, 1f to Color.Black,
                center = size.center, radius = waveRadius,
            )
            val ripple = Brush.radialGradient(
                0f to Color.Transparent, 0.68f to Color.Transparent,
                0.84f to Color.White.copy(alpha = 0.65f), 1f to Color.Transparent,
                center = size.center, radius = waveRadius,
            )
            onDrawBehind {
                drawRect(StatusColors.onboardingBackground[1])
                val time = seconds
                for (index in 0..3) {
                    val phase = time / 3.75f + index * 0.19f
                    val step = phase.toInt()
                    val t = phase - step
                    val blend = t * t * (3f - 2f * t)
                    val colors = if (index % 2 == 0) primary else secondary
                    val x = (if (index < 2) 0.12f else 0.88f) + sin(time * 0.57f + index) * 0.24f
                    val y = (if (index % 2 == 0) 0.24f else 0.72f) + cos(time * 0.43f + index) * 0.17f
                    translate(x * size.width, y * size.height) {
                        drawCircle(colors[step % colors.size], radius, Offset.Zero, alpha = 0.86f * (1f - blend))
                        drawCircle(colors[(step + 1) % colors.size], radius, Offset.Zero, alpha = 0.86f * blend)
                    }
                }
                drawRect(edge)
                val elapsed = intro()
                if (elapsed < introMillis) {
                    val wave = elapsed.segment(150f, 2000f)
                    if (wave > 0f) {
                        scale(1.45f * wave * (2f - wave)) {
                            drawCircle(ripple, waveRadius, alpha = wave * (2f - wave) * 0.8f)
                        }
                    }
                    val reveal = elapsed.segment(120f, 1000f)
                    if (reveal < 1f) {
                        val spread = 0.12f + 1.9f * reveal * (2f - reveal)
                        scale(spread) { drawCircle(veil, waveRadius / spread) }
                    }
                    val light = elapsed.segment(120f, 850f)
                    drawRect(Color.Black, alpha = (1f - light) * (1f - light))
                }
            }
        },
    )
}
