package com.quenan.duji.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.quenan.duji.data.day.DayEvent

@Composable
internal fun DayWallpaper(bitmap: Bitmap?, event: DayEvent, draft: DayAppearanceDraft?) {
    val image = remember(bitmap) { bitmap?.asImageBitmap() } ?: return
    Image(
        bitmap = image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().graphicsLayer {
            val zoom = draft?.scale ?: event.backgroundScale
            val cover = maxOf(size.width / image.width, size.height / image.height)
            val maxX = ((image.width * cover * zoom - size.width) / 2f).coerceAtLeast(0f)
            val maxY = ((image.height * cover * zoom - size.height) / 2f).coerceAtLeast(0f)
            scaleX = zoom
            scaleY = zoom
            translationX = ((draft?.offsetX ?: event.backgroundOffsetX) * size.width).coerceIn(-maxX, maxX)
            translationY = ((draft?.offsetY ?: event.backgroundOffsetY) * size.height).coerceIn(-maxY, maxY)
        },
    )
}
