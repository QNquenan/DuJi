package com.quenan.duji.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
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
    val blurRadius = draft?.blurRadius ?: event.backgroundBlurRadius
    val blurEffect = remember(blurRadius, density) {
        if (blurRadius > 0f) BlurEffect(blurRadius * density.density, blurRadius * density.density, TileMode.Clamp) else null
    }
    Canvas(
        modifier = Modifier.fillMaxSize().graphicsLayer {
            renderEffect = if (draft?.blur ?: event.backgroundBlur) blurEffect else null
        },
    ) {
        val transform = dayWallpaperTransform(image.width, image.height, size, draft?.scale ?: event.backgroundScale)
        val offsetX = ((draft?.offsetX ?: event.backgroundOffsetX) * size.width)
            .coerceIn(-transform.maxX, transform.maxX)
        val offsetY = ((draft?.offsetY ?: event.backgroundOffsetY) * size.height)
            .coerceIn(-transform.maxY, transform.maxY)
        clipRect {
            withTransform({
                translate((size.width - image.width * transform.scale) / 2f + offsetX,
                    (size.height - image.height * transform.scale) / 2f + offsetY)
                scale(transform.scale, transform.scale, pivot = Offset.Zero)
            }) {
                drawImage(image, colorFilter = colorFilter)
            }
        }
    }
}

internal data class DayWallpaperTransform(val scale: Float, val maxX: Float, val maxY: Float)

internal fun dayWallpaperTransform(imageWidth: Int, imageHeight: Int, viewport: Size, zoom: Float): DayWallpaperTransform {
    val scale = maxOf(viewport.width / imageWidth, viewport.height / imageHeight) * zoom.coerceIn(1f, 5f)
    return DayWallpaperTransform(scale,
        ((imageWidth * scale - viewport.width) / 2f).coerceAtLeast(0f),
        ((imageHeight * scale - viewport.height) / 2f).coerceAtLeast(0f))
}
