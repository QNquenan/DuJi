package com.quenan.duji.ui

import android.animation.ValueAnimator
import android.content.res.Resources
import android.os.SystemClock
import android.view.ViewTreeObserver
import android.window.SplashScreen
import android.window.SplashScreenView
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.quenan.duji.R
import com.quenan.duji.data.settings.ThemeMode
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

@Composable
internal fun SyncSplashTheme(mode: ThemeMode) {
    val activity = LocalActivity.current ?: return
    SideEffect(activity, mode) {
        val theme = when (mode) {
            ThemeMode.LIGHT -> R.style.Theme_Duji_Light
            ThemeMode.DARK -> R.style.Theme_Duji_Dark
            ThemeMode.SYSTEM -> Resources.ID_NULL
        }
        activity.splashScreen.setSplashScreenTheme(theme)
    }
}

internal class StartupTransition : SplashScreen.OnExitAnimationListener {
    private var splash by mutableStateOf<SplashScreenView?>(null)

    override fun onSplashScreenExit(view: SplashScreenView) {
        if (ValueAnimator.areAnimatorsEnabled()) splash = view else view.remove()
    }

    @Composable
    fun Content(content: @Composable () -> Unit) {
        val view = splash
        val modifier = if (view == null) Modifier else blurUntilClear(view)
        Box(Modifier.fillMaxSize().then(modifier)) { content() }
    }

    @Composable
    private fun blurUntilClear(view: SplashScreenView): Modifier {
        val blur = remember(view) { Animatable(1f) }
        val radius = with(LocalDensity.current) { 12.dp.toPx() }
        LaunchedEffect(view) {
            val background = view.background?.mutate()
            val icon = view.iconView
            try {
                blur.animateTo(0f, tween(320, easing = FastOutSlowInEasing)) {
                    val opacity = ((value - 0.75f) * 4f).coerceIn(0f, 1f)
                    background?.alpha = (255 * opacity).roundToInt()
                    icon?.alpha = opacity
                }
            } finally {
                view.remove()
                splash = null
            }
        }
        return Modifier.onboardingBlur(radiusPx = radius, steps = 32) { blur.value }.graphicsLayer()
    }
}
