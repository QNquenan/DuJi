package com.quenan.duji.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerInputScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal suspend fun PointerInputScope.editDayWallpaper(draft: DayAppearanceDraft) = coroutineScope {
    var rebound: Job? = null
    try {
        awaitEachGesture {
            awaitFirstDown().consume()
            rebound?.cancel()
            draft.adjusting = true
            var gestureScale = draft.scale
            do {
                val event = awaitPointerEvent()
                val image = draft.bitmap
                if (image != null && size.width > 0 && size.height > 0) {
                    gestureScale = (gestureScale * event.calculateZoom()).coerceIn(0.2f, 5f)
                    val scale = if (gestureScale < 1f) 1f + (gestureScale - 1f) * 0.3f else gestureScale
                    val pan = event.calculatePan()
                    val cover = maxOf(size.width.toFloat() / image.width, size.height.toFloat() / image.height)
                    val maxX = ((image.width * cover * scale / size.width - 1f) / 2f).coerceAtLeast(0f)
                    val maxY = ((image.height * cover * scale / size.height - 1f) / 2f).coerceAtLeast(0f)
                    draft.scale = scale
                    draft.offsetX = (draft.offsetX + pan.x / size.width).coerceIn(-maxX, maxX)
                    draft.offsetY = (draft.offsetY + pan.y / size.height).coerceIn(-maxY, maxY)
                }
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
            if (draft.scale < 1f) {
                rebound = launch {
                    animate(draft.scale, 1f, animationSpec = tween(350, easing = CubicBezierEasing(0.34f, 1.1f, 0.3f, 1f))) { value, _ ->
                        draft.scale = value
                    }
                    draft.adjusting = false
                }
            } else draft.adjusting = false
        }
    } finally {
        draft.scale = draft.scale.coerceIn(1f, 5f)
        draft.adjusting = false
    }
}
