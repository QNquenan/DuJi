package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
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
import kotlin.math.sin
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.NextForward
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.symbol.toImageVector

private val reveal = CubicBezierEasing(0.18f, 0.86f, 0.28f, 1f)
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
    Box(Modifier.fillMaxSize()) {
        WelcomeGlow(finishing, intro = { intro.value })
        Text(
            text = stringResource(R.string.app_name),
            color = Color.White.copy(alpha = 0.94f),
            style = TextStyle(shadow = Shadow(StatusColors.onboardingMark, Offset(0f, 3f), 14f)),
            fontSize = if (compact) 38.sp else 52.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).graphicsLayer {
                val enter = reveal.transform(((intro.value - 300f) / 950f).coerceIn(0f, 1f))
                val exit = reveal.transform(((nav.relativeDepth - 0.1f) * 2.9f).coerceIn(0f, 1f))
                alpha = enter * (1f - exit)
                scaleX = 0.848f + 0.152f * enter + 0.1f * exit
                scaleY = scaleX
                translationY = nav.layoutSize.height * (center - 0.5f + (1f - enter) * 0.09f) - 199.dp.toPx() * exit
            },
        )
        if (welcome) {
            val buttonVisible by remember(nav, intro) {
                computedStateOf { intro.value >= 700f && nav.relativeDepth < 0.15f }
            }
            if (buttonVisible) GlassIconButton(
                onClick = { if (!nav.isRunning) onNext() },
                size = UiSpacing.onboardingStartSize,
                fill = StatusColors.onboardingGlass,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = onboardingStartBottom() - UiSpacing.onboardingStartSize / 2)
                    .graphicsLayer {
                        val enter = reveal.transform(((intro.value - 700f) / 700f).coerceIn(0f, 1f))
                        alpha = enter * (1f - nav.relativeDepth * 7f).coerceIn(0f, 1f)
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
private fun WelcomeGlow(finishing: Boolean, intro: () -> Float) {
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
        Modifier.fillMaxSize().layout { measurable, constraints ->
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
            val ripple = Brush.radialGradient(
                0f to Color.Transparent, 0.68f to Color.Transparent,
                0.84f to Color.White.copy(alpha = 0.65f), 1f to Color.Transparent,
                center = size.center, radius = radius,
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
                    val wave = ((elapsed - 150f) / 2000f).coerceIn(0f, 1f)
                    if (wave > 0f) scale(1.3f * wave * (2f - wave)) { drawRect(ripple, alpha = 1f - wave) }
                    val light = ((elapsed - 120f) / 850f).coerceIn(0f, 1f)
                    drawRect(Color.Black, alpha = (1f - light) * (1f - light))
                }
            }
        },
    )
}
