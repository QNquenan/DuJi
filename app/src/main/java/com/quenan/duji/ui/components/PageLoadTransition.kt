package com.quenan.duji.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val RowFadeMillis = 180
private const val RowDelayMillis = 28
private const val MaxRowDelayMillis = 280

internal class PageLoadTransition {
    private val opacity = Animatable(1f)
    private var spinnerPlaced = false
    var rowFade by mutableStateOf<PageRowFade?>(null)
        private set
    val showingSpinner: Boolean get() = rowFade == null

    @Composable
    fun Spinner() {
        CircularProgressIndicator(
            modifier = Modifier.onPlaced { spinnerPlaced = true }.graphicsLayer { alpha = opacity.value },
        )
    }

    suspend fun finish() {
        if (!spinnerPlaced) return
        opacity.animateTo(0f, tween(100))
        val fade = PageRowFade()
        rowFade = fade
        fade.play()
    }
}

internal class PageRowFade {
    private val elapsed = Animatable(0f)

    suspend fun play() {
        val duration = RowFadeMillis + MaxRowDelayMillis
        elapsed.animateTo(duration.toFloat(), tween(duration, easing = LinearEasing))
    }

    @Composable
    fun modifier(list: LazyListState): Modifier {
        val surface = MiuixTheme.colorScheme.surface
        return Modifier.drawWithContent {
            drawContent()
            val layout = list.layoutInfo
            val rows = layout.visibleItemsInfo
            val time = elapsed.value
            for (index in rows.indices) {
                val row = rows[index]
                val start = (index * RowDelayMillis).coerceAtMost(MaxRowDelayMillis)
                val remaining = 1f - ((time - start) / RowFadeMillis).coerceIn(0f, 1f)
                if (remaining == 0f) continue
                drawRect(
                    color = surface,
                    topLeft = Offset(0f, (row.offset - layout.viewportStartOffset).toFloat()),
                    size = Size(size.width, row.size.toFloat()),
                    alpha = remaining,
                )
            }
        }.graphicsLayer()
    }
}

@Composable
internal fun rememberRowFadeOnChange(key: Any?): PageRowFade? {
    if (key == null) return null
    var previousKey by remember { mutableStateOf(key) }
    var pending by remember(key) {
        mutableStateOf(if (previousKey == key) null else PageRowFade())
    }
    val fade = pending ?: return null
    LaunchedEffect(fade) {
        previousKey = key
        fade.play()
        pending = null
    }
    return fade
}

@Composable
internal fun rememberPageLoadTransition(loading: Boolean): PageLoadTransition? {
    var pending by remember { mutableStateOf<PageLoadTransition?>(null) }
    if (loading) {
        val transition = remember { PageLoadTransition() }
        SideEffect(transition) { pending = transition }
        return transition
    }
    val transition = pending ?: return null
    LaunchedEffect(transition) {
        transition.finish()
        pending = null
    }
    return transition
}
