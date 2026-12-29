package com.quenan.duji.data.backup

import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.files.PrivateFileStore
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private const val ManifestName = "duji.json"
private const val MaxArchive = 512L * 1024 * 1024
private const val MaxManifest = 64L * 1024 * 1024
private const val MaxImage = 16L * 1024 * 1024

internal class BackupTooLarge : IOException()
internal class InvalidBackup(cause: Exception) : IOException(cause)

internal class BackupArchive(
    private val context: Context,
    private val files: PrivateFileStore,
    private val days: DayRepository,
) {
    private val resolver get() = context.contentResolver

    suspend fun export(uri: Uri, data: BackupManifest, format: BackupFormat) = temporaryFile { file ->
        when (format) {
            BackupFormat.JSON -> file.outputStream().use { data.write(it, format) }
            BackupFormat.ZIP -> writeZip(file, data)
        }
        if (file.length() > format.maxSize) throw BackupTooLarge()
        val output = resolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot open destination")
        output.use { file.inputStream().use { input -> input.copyTo(it) } }
        Unit
    }

    private suspend fun writeZip(file: File, data: BackupManifest) {
        var total = 0L
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            val manifest = ZipEntry(ManifestName)
            zip.putNextEntry(manifest)
            data.write(zip, BackupFormat.ZIP)
            zip.closeEntry()
            total += manifest.size
            if (total > MaxManifest) throw BackupTooLarge()
            zip.setLevel(Deflater.NO_COMPRESSION)
            for ((name, path) in data.images) {
                currentCoroutineContext().ensureActive()
                val source = files.resolve(path) ?: throw IOException("Missing image")
                val size = source.length()
                total += size
                if (size == 0L) throw IOException("Empty image")
                if (size > MaxImage || total > MaxArchive) throw BackupTooLarge()
                zip.putNextEntry(ZipEntry(name))
                source.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    suspend fun <T> read(
        uri: Uri,
        format: BackupFormat,
        block: suspend (BackupManifest, ZipFile?) -> T,
    ): T = temporaryFile { file ->
        val input = resolver.openInputStream(uri) ?: throw IOException("Cannot open backup")
        input.use {
            val source = LimitedInput(it, format.maxSize, currentCoroutineContext())
            file.outputStream().use { output -> source.copyTo(output) }
        }
        if (format == BackupFormat.JSON) {
            val manifest = parseBackup {
                file.inputStream().use { readManifest(it, days, format) }
                    .also { require(it.images.isEmpty()) }
            }
            return@temporaryFile block(manifest, null)
        }
        val archive = try {
            ZipFile(file)
        } catch (error: IOException) {
            throw InvalidBackup(error)
        }
        archive.use { zip ->
            val manifest = parseBackup {
                val data = zip.readChecked(ManifestName, MaxManifest) { readManifest(it, days, format) }
                val expected = data.images.keys.toMutableSet()
                expected.add(ManifestName)
                var total = 0L
                for (entry in zip.entries()) {
                    require(expected.remove(entry.name))
                    require(entry.size > 0)
                    val limit = if (entry.name == ManifestName) MaxManifest else MaxImage
                    if (entry.size > limit) throw BackupTooLarge()
                    total += entry.size
                    if (total > MaxArchive) throw BackupTooLarge()
                }
                require(expected.isEmpty())
                data
            }
            block(manifest, zip)
        }
    }

    suspend fun extractImage(zip: ZipFile, name: String): File {
        val file = files.newImageFile()
        try {
            zip.readChecked(name, MaxImage) { input -> file.outputStream().use { input.copyTo(it) } }
            val maxSide = if (name.startsWith("people/")) 512 else 1920
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                require(info.mimeType == "image/webp" && !info.isAnimated)
                require(maxOf(info.size.width, info.size.height) <= maxSide)
                decoder.setTargetSampleSize(4)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }.recycle()
            return file
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    private suspend inline fun <T> temporaryFile(block: (File) -> T): T {
        val file = File.createTempFile("duji-", ".tmp", context.cacheDir)
        return try {
            block(file)
        } finally {
            file.delete()
        }
    }
}

private val BackupFormat.maxSize get() = if (this == BackupFormat.JSON) MaxManifest else MaxArchive

private inline fun <T> parseBackup(read: () -> T): T = try {
    read()
} catch (error: Exception) {
    when (error) {
        is CancellationException, is BackupTooLarge, is NoLegacyRecords -> throw error
        else -> throw InvalidBackup(error)
    }
}

private suspend inline fun <T> ZipFile.readChecked(name: String, limit: Long, read: (InputStream) -> T): T {
    val entry = requireNotNull(getEntry(name))
    require(entry.size > 0)
    if (entry.size > limit) throw BackupTooLarge()
    val limited = LimitedInput(getInputStream(entry), entry.size, currentCoroutineContext())
    return CheckedInputStream(limited, CRC32()).use { input ->
        val result = read(input)
        require(input.read() == -1 && limited.remaining == 0L && input.checksum.value == entry.crc)
        result
    }
}

private class LimitedInput(input: InputStream, limit: Long, private val context: CoroutineContext) : FilterInputStream(input) {
    var remaining = limit
        private set

    override fun read(): Int = super.read().also {
        context.ensureActive()
        if (it != -1 && --remaining < 0) throw BackupTooLarge()
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, length).also {
            context.ensureActive()
            if (it > 0) {
                remaining -= it
                if (remaining < 0) throw BackupTooLarge()
            }
        }
}
