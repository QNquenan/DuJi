package com.quenan.duji.ui

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.quenan.duji.data.day.DayAppearanceEffects
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun rememberDayControlsColor(bitmap: Bitmap?, brightness: Float, effects: DayAppearanceEffects): Color? {
    if (bitmap == null) return null
    val samples by key(bitmap) {
        produceState<IntArray?>(null, bitmap) {
            value = withContext(Dispatchers.Default) {
                IntArray(16 * 16) { index ->
                    val x = ((index % 16 + 0.5f) / 16 * bitmap.width).toInt().coerceAtMost(bitmap.width - 1)
                    val y = ((index / 16 + 0.5f) / 16 * bitmap.height).toInt().coerceAtMost(bitmap.height - 1)
                    bitmap.getPixel(x, y)
                }
            }
        }
    }
    val appIsLight = MiuixTheme.colorScheme.background.luminance() >= 0.5f
    val light = remember(samples, brightness, effects.theme, appIsLight) {
        when (effects.theme) {
            1 -> appIsLight
            2 -> true
            3 -> false
            else -> samples?.let { pixels ->
                val gain = (1f + brightness / 50f).coerceIn(0f, 2f)
                pixels.sumOf { pixel ->
                    0.299 * (((pixel shr 16) and 255) * gain).coerceAtMost(255f) +
                        0.587 * (((pixel shr 8) and 255) * gain).coerceAtMost(255f) +
                        0.114 * ((pixel and 255) * gain).coerceAtMost(255f)
                } / pixels.size >= 128.0
            } ?: appIsLight
        }
    }
    return if (light) Color.Black else Color.White
}

@Composable
internal fun DayDetailSystemBars(color: Color?) {
    val view = LocalView.current
    DisposableEffect(view, color) {
        val activity = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()
        val controller = activity?.let { WindowCompat.getInsetsController(it.window, view) }
        val status = controller?.isAppearanceLightStatusBars
        val navigation = controller?.isAppearanceLightNavigationBars
        if (color != null) {
            controller?.isAppearanceLightStatusBars = color == Color.Black
            controller?.isAppearanceLightNavigationBars = color == Color.Black
        }
        onDispose {
            if (status != null) controller.isAppearanceLightStatusBars = status
            if (navigation != null) controller.isAppearanceLightNavigationBars = navigation
        }
    }
}
