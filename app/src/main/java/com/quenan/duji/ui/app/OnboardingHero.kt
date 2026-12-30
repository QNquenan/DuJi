package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quenan.duji.R
import com.quenan.duji.ui.theme.StatusColors
import com.quenan.duji.ui.theme.UiSpacing
import kotlin.math.sin
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.NextForward
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.symbol.toImageVector

private const val introMillis = 2150f

@Composable
internal fun onboardingStartBottom(): Dp = (LocalConfiguration.current.screenHeightDp * 0.31f).dp
    .coerceIn(UiSpacing.onboardingStartSize / 2, UiSpacing.onboardingStartBottom)

internal fun NavTransitionScope.buttonVisibility(): Float {
    val t = relativeDepth.coerceIn(0f, 1f)
    if (returning) return 1f - t.segment(0f, 0.28f)
    return buttonFade(t)
}

internal fun buttonFade(progress: Float): Float {
    val remaining = 1f - progress.segment(0f, 0.08f)
    return remaining * remaining * remaining * remaining
}

internal fun NavTransitionScope.buttonDrop(): Dp =
    if (returning) (-92).dp * (1f - sin(buttonVisibility() * 1.5707964f)) else 0.dp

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
        LaunchedEffect(intro) {
            intro.animateTo(introMillis, tween(introMillis.toInt(), easing = LinearEasing))
        }
    }
    val compact = LocalConfiguration.current.screenHeightDp < 500
    val center = if (compact) 0.3f else 0.41f
    val backdrop = rememberBlurBackdrop()
    val startBottom = onboardingStartBottom()
    Box(Modifier.fillMaxSize()) {
        OnboardingArtwork(backdrop, welcome, finishing, center, startBottom, intro = { intro.value })
        if (welcome) {
            val buttonVisible by remember(nav, intro) {
                computedStateOf { intro.value >= 700f && nav.buttonVisibility() > 0f }
            }
            val circle = remember { GlassShape(UiSpacing.onboardingStartSize / 2) }
            if (buttonVisible) GlassIconButton(
                onClick = { if (!nav.isRunning) onNext() },
                size = UiSpacing.onboardingStartSize,
                backdrop = backdrop,
                fill = StatusColors.onboardingGlass,
                shape = circle,
                shadow = null,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = startBottom - UiSpacing.onboardingStartSize / 2)
                    .graphicsLayer {
                        val enter = buttonSpring.atMillis(intro.value - 700f).coerceAtMost(1f)
                        shape = circle
                        clip = true
                        translationY = nav.buttonDrop().toPx()
                        alpha = enter * nav.buttonVisibility()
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
            val captionGap = if (compact) UiSpacing.onboardingBar else UiSpacing.onboardingCaptionOffset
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
