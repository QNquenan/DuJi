package com.quenan.duji.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal class PersonAvatarStore(context: Context, private val files: PrivateFileStore) {
    private val appContext = context.applicationContext
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 16).coerceIn(1, 16L * 1024 * 1024).toInt(),
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }
    private val decodeLock = Mutex()

    suspend fun decode(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        decode(ImageDecoder.createSource(appContext.contentResolver, uri))
    }

    suspend fun importImage(uri: Uri): String = save(decode(uri))

    suspend fun load(path: String): Bitmap? = cache.get(path) ?: decodeLock.withLock {
        cache.get(path) ?: withContext(Dispatchers.IO) {
            files.resolve(path)?.let {
                decode(ImageDecoder.createSource(it)).also { bitmap -> cache.put(path, bitmap) }
            }
        }
    }

    suspend fun delete(path: String) {
        files.delete(path)
        cache.remove(path)
    }

    suspend fun save(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val directory = File(appContext.filesDir, "attachments")
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create avatar directory")
        val file = File(directory, "${UUID.randomUUID()}.webp")
        try {
            file.outputStream().use {
                if (!bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 88, it)) {
                    throw IOException("Cannot save avatar")
                }
            }
            "attachments/${file.name}".also { cache.put(it, bitmap) }
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    private fun decode(source: ImageDecoder.Source): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val ratio = (AVATAR_SIZE / maxOf(info.size.width, info.size.height).toFloat()).coerceAtMost(1f)
            decoder.setTargetSize(
                (info.size.width * ratio).roundToInt().coerceAtLeast(1),
                (info.size.height * ratio).roundToInt().coerceAtLeast(1),
            )
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }.apply { prepareToDraw() }

    private companion object {
        const val AVATAR_SIZE = 512f
    }
}
