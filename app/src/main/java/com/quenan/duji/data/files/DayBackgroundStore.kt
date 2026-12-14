package com.quenan.duji.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal class DayBackgroundStore(context: Context, private val files: PrivateFileStore) {
    private val appContext = context.applicationContext

    suspend fun decode(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        decode(ImageDecoder.createSource(appContext.contentResolver, uri))
    }

    suspend fun load(path: String): Bitmap? = withContext(Dispatchers.IO) {
        files.resolve(path)?.let { decode(ImageDecoder.createSource(it)) }
    }

    suspend fun save(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val directory = File(appContext.filesDir, "attachments")
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create background directory")
        val file = File(directory, "${UUID.randomUUID()}.webp")
        try {
            file.outputStream().use {
                if (!bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 90, it)) throw IOException("Cannot save background")
            }
            "attachments/${file.name}"
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    suspend fun delete(path: String) = files.delete(path)

    private fun decode(source: ImageDecoder.Source): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val ratio = (1920f / maxOf(info.size.width, info.size.height)).coerceAtMost(1f)
            decoder.setTargetSize(
                (info.size.width * ratio).roundToInt().coerceAtLeast(1),
                (info.size.height * ratio).roundToInt().coerceAtLeast(1),
            )
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }.apply { prepareToDraw() }
}
