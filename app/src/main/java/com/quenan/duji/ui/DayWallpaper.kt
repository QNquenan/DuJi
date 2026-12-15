package com.quenan.duji.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import com.quenan.duji.data.day.DayEvent

@Composable
internal fun DayWallpaper(bitmap: Bitmap?, event: DayEvent, draft: DayAppearanceDraft?) {
    val image = remember(bitmap) { bitmap?.asImageBitmap() } ?: return
    val brightness = draft?.brightness ?: event.backgroundBrightness
    val colorFilter = remember(brightness) {
        val gain = (1f + brightness / 50f).coerceIn(0f, 2f)
        if (brightness == 0f) null else ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            gain, 0f, 0f, 0f, 0f,
            0f, gain, 0f, 0f, 0f,
            0f, 0f, gain, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )))
    }
    val density = LocalDensity.current
    val blurEffect = remember(density) { BlurEffect(24f * density.density, 24f * density.density, TileMode.Clamp) }
    Image(
        bitmap = image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        colorFilter = colorFilter,
        modifier = Modifier.fillMaxSize().graphicsLayer {
            val zoom = draft?.scale ?: event.backgroundScale
            val cover = maxOf(size.width / image.width, size.height / image.height)
            val maxX = ((image.width * cover * zoom - size.width) / 2f).coerceAtLeast(0f)
            val maxY = ((image.height * cover * zoom - size.height) / 2f).coerceAtLeast(0f)
            scaleX = zoom
            scaleY = zoom
            renderEffect = if (draft?.blur ?: event.backgroundBlur) blurEffect else null
            translationX = ((draft?.offsetX ?: event.backgroundOffsetX) * size.width).coerceIn(-maxX, maxX)
            translationY = ((draft?.offsetY ?: event.backgroundOffsetY) * size.height).coerceIn(-maxY, maxY)
        },
    )
}
