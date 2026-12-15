package com.quenan.duji.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.toIntSize
import com.quenan.duji.data.day.DayEvent

@Composable
internal fun DayWallpaper(bitmap: Bitmap?, event: DayEvent, draft: DayAppearanceDraft?, glassTexture: GraphicsLayer) {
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
    val blurRadius = if (draft?.blur ?: event.backgroundBlur) draft?.blurRadius ?: event.backgroundBlurRadius else 0f
    val blurEffect = remember(blurRadius, density) {
        if (blurRadius > 0f) BlurEffect(blurRadius * density.density, blurRadius * density.density, TileMode.Clamp) else null
    }
    val effects = draft?.effects ?: event.appearance
    val glassBlurRadius = if (effects.glass) effects.blur * DayGlassBlurRadiusToSigma else 0f
    val glassBlurEffect = remember(blurEffect, glassBlurRadius) {
        if (glassBlurRadius > 0f) BlurEffect(blurEffect, glassBlurRadius, glassBlurRadius, TileMode.Clamp) else blurEffect
    }
    val zoom = draft?.scale ?: event.backgroundScale
    val offsetX = draft?.offsetX ?: event.backgroundOffsetX
    val offsetY = draft?.offsetY ?: event.backgroundOffsetY
    Box(
        modifier = Modifier.fillMaxSize().graphicsLayer {
            renderEffect = blurEffect
        }.drawWithCache {
            val transform = dayWallpaperTransform(image.width, image.height, size, zoom)
            val x = (offsetX * size.width).coerceIn(-transform.maxX, transform.maxX)
            val y = (offsetY * size.height).coerceIn(-transform.maxY, transform.maxY)
            // Blur in wallpaper coordinates so moving cards never resample a shifting downsample grid.
            glassTexture.renderEffect = glassBlurEffect
            glassTexture.record(this, layoutDirection, size.toIntSize()) {
                drawDayWallpaper(image, transform.scale, x, y, colorFilter)
            }
            onDrawBehind { drawDayWallpaper(image, transform.scale, x, y, colorFilter) }
        },
    )
}

private const val DayGlassBlurRadiusToSigma = 0.45f

private fun DrawScope.drawDayWallpaper(image: ImageBitmap, scale: Float, x: Float, y: Float, filter: ColorFilter?) {
    clipRect {
        withTransform({
            translate((size.width - image.width * scale) / 2f + x, (size.height - image.height * scale) / 2f + y)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawImage(image, colorFilter = filter)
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
