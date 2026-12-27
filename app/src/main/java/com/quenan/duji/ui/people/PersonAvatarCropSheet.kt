package com.quenan.duji.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import com.quenan.duji.R
import com.quenan.duji.ui.theme.UiSpacing
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun PersonAvatarCropSheet(
    show: Boolean,
    backdrop: Backdrop?,
    bitmap: Bitmap,
    saving: Boolean,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var viewport by remember(bitmap) { mutableStateOf(IntSize.Zero) }
    var zoom by remember(bitmap) { mutableFloatStateOf(1f) }
    var offsetX by remember(bitmap) { mutableFloatStateOf(0f) }
    var offsetY by remember(bitmap) { mutableFloatStateOf(0f) }
    val colors = MiuixTheme.colorScheme

    GlassDialog(
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.person_avatar_crop),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier.fillMaxWidth()
                    .aspectRatio(1f)
                    .squircleClip(22.dp)
                    .background(colors.surfaceContainer)
                    .onSizeChanged { viewport = it }
                    .pointerInput(bitmap, viewport) {
                        if (viewport == IntSize.Zero) return@pointerInput
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
                            val baseScale = max(
                                viewport.width / bitmap.width.toFloat(),
                                viewport.height / bitmap.height.toFloat(),
                            )
                            val imageSize = Size(
                                bitmap.width * baseScale * nextZoom,
                                bitmap.height * baseScale * nextZoom,
                            )
                            val nextOffset = clampOffset(
                                Offset(offsetX + pan.x, offsetY + pan.y),
                                viewport,
                                imageSize,
                            )
                            zoom = nextZoom
                            offsetX = nextOffset.x
                            offsetY = nextOffset.y
                        }
                    },
            ) {
                drawAvatar(image, bitmap, zoom, Offset(offsetX, offsetY))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = UiSpacing.itemGap),
            ) {
                GlassDialogButton(
                    onClick = onDismiss,
                    enabled = !saving,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                GlassDialogButton(
                    onClick = {
                        if (viewport != IntSize.Zero && !saving) {
                            onConfirm(cropAvatar(bitmap, viewport, zoom, Offset(offsetX, offsetY)))
                        }
                    },
                    enabled = !saving && viewport != IntSize.Zero,
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(if (saving) R.string.saving_person else R.string.confirm))
                }
            }
        }
    }
}

private fun DrawScope.drawAvatar(
    image: androidx.compose.ui.graphics.ImageBitmap,
    bitmap: Bitmap,
    zoom: Float,
    offset: Offset,
) {
    val baseScale = max(
        size.width / bitmap.width.toFloat(),
        size.height / bitmap.height.toFloat(),
    )
    val imageSize = Size(bitmap.width * baseScale * zoom, bitmap.height * baseScale * zoom)
    val topLeft = Offset(
        (size.width - imageSize.width) / 2f + offset.x,
        (size.height - imageSize.height) / 2f + offset.y,
    )
    drawImage(
        image,
        dstOffset = androidx.compose.ui.unit.IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
        dstSize = IntSize(imageSize.width.roundToInt(), imageSize.height.roundToInt()),
    )
}

private fun clampOffset(offset: Offset, viewport: IntSize, imageSize: Size): Offset {
    val maxX = ((imageSize.width - viewport.width) / 2f).coerceAtLeast(0f)
    val maxY = ((imageSize.height - viewport.height) / 2f).coerceAtLeast(0f)
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}

private fun cropAvatar(bitmap: Bitmap, viewport: IntSize, zoom: Float, offset: Offset): Bitmap {
    val baseScale = max(
        viewport.width / bitmap.width.toFloat(),
        viewport.height / bitmap.height.toFloat(),
    )
    val scale = baseScale * zoom
    val imageWidth = bitmap.width * scale
    val imageHeight = bitmap.height * scale
    val imageLeft = (viewport.width - imageWidth) / 2f + offset.x
    val imageTop = (viewport.height - imageHeight) / 2f + offset.y
    val cropSize = min(viewport.width / scale, viewport.height / scale)
        .roundToInt()
        .coerceIn(1, min(bitmap.width, bitmap.height))
    val left = ((-imageLeft) / scale).roundToInt().coerceIn(0, bitmap.width - cropSize)
    val top = ((-imageTop) / scale).roundToInt().coerceIn(0, bitmap.height - cropSize)
    return Bitmap.createBitmap(bitmap, left, top, cropSize, cropSize)
}
