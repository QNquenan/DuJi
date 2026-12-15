package com.quenan.duji.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quenan.duji.data.day.DayEvent

@Stable
internal class DayAppearanceDraft(val original: DayEvent, initialBitmap: Bitmap?) {
    var effects by mutableStateOf(original.appearance)
    var color by mutableStateOf(original.draft.color)
    var bitmap by mutableStateOf(initialBitmap)
    var scale by mutableFloatStateOf(original.backgroundScale)
    var offsetX by mutableFloatStateOf(original.backgroundOffsetX)
    var offsetY by mutableFloatStateOf(original.backgroundOffsetY)
    var brightness by mutableFloatStateOf(original.backgroundBrightness)
    var blur by mutableStateOf(original.backgroundBlur)
    var blurRadius by mutableFloatStateOf(original.backgroundBlurRadius)
    var imageChanged = false
    var loading by mutableStateOf(false)
    var imageFailed by mutableStateOf(false)
    var exiting by mutableStateOf(false)
    var adjusting by mutableStateOf(false)

    fun replaceImage(image: Bitmap?) {
        bitmap = image
        if (image != null) effects = effects.copy(glass = true)
        imageChanged = true
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }
}

internal data class DayBackground(val path: String? = null, val bitmap: Bitmap? = null, val loading: Boolean = false)
