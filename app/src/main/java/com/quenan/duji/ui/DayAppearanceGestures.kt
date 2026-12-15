package com.quenan.duji.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerInputScope

internal suspend fun PointerInputScope.editDayWallpaper(draft: DayAppearanceDraft, previewScale: () -> Float) {
    try {
        awaitEachGesture {
            awaitFirstDown().consume()
            draft.adjusting = true
            do {
                val event = awaitPointerEvent()
                val image = draft.bitmap
                if (image != null && size.width > 0 && size.height > 0) {
                    val scale = (draft.scale * event.calculateZoom()).coerceIn(1f, 5f)
                    val transform = dayWallpaperTransform(image.width, image.height,
                        Size(size.width.toFloat(), size.height.toFloat()), scale)
                    val pan = event.calculatePan() / previewScale().coerceAtLeast(0.01f)
                    val maxX = transform.maxX / size.width
                    val maxY = transform.maxY / size.height
                    draft.scale = scale
                    draft.offsetX = (draft.offsetX + pan.x / size.width).coerceIn(-maxX, maxX)
                    draft.offsetY = (draft.offsetY + pan.y / size.height).coerceIn(-maxY, maxY)
                }
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
            draft.adjusting = false
        }
    } finally {
        draft.adjusting = false
    }
}
