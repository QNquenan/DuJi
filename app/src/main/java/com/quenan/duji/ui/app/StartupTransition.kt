package com.quenan.duji.ui

import android.animation.ValueAnimator
import android.os.SystemClock
import android.view.ViewTreeObserver
import android.view.animation.PathInterpolator
import android.window.SplashScreenView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.animation.doOnEnd
import kotlin.math.roundToInt

@Composable
internal fun KeepSplashScreen() {
    val view = LocalView.current
    DisposableEffect(view) {
        val deadline = SystemClock.uptimeMillis() + 1_000L
        val listener = ViewTreeObserver.OnPreDrawListener { SystemClock.uptimeMillis() >= deadline }
        view.viewTreeObserver.addOnPreDrawListener(listener)
        onDispose { view.viewTreeObserver.removeOnPreDrawListener(listener) }
    }
}

internal fun animateSplashExit(splash: SplashScreenView) {
    if (!ValueAnimator.areAnimatorsEnabled()) {
        splash.remove()
        return
    }
    val background = splash.background?.mutate()
    val icon = splash.iconView
    ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 220L
        interpolator = PathInterpolator(0.22f, 0f, 0.32f, 1f)
        addUpdateListener { animation ->
            val remaining = 1f - animation.animatedFraction
            background?.alpha = (255 * remaining).roundToInt()
            icon?.apply {
                alpha = remaining * remaining
                scaleX = 0.9f + 0.1f * remaining
                scaleY = scaleX
            }
        }
        doOnEnd { splash.remove() }
        start()
    }
}
