package com.quenan.duji.data.files

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal class PrivateFileStore(context: Context) {
    private val appContext = context.applicationContext
    private val directory: File get() = File(appContext.filesDir, "attachments")

    fun newImageFile(): File {
        val root = directory
        if (!root.isDirectory && !root.mkdirs()) throw IOException("Cannot create attachments directory")
        return File(root, "${UUID.randomUUID()}.webp")
    }

    suspend fun importFrom(source: Uri): String = withContext(Dispatchers.IO) {
        val root = directory
        if (!root.isDirectory && !root.mkdirs()) throw IOException("Cannot create attachments directory")
        val file = File(root, UUID.randomUUID().toString())
        try {
            val input = appContext.contentResolver.openInputStream(source)
                ?: throw IOException("Cannot open attachment")
            input.use { stream -> file.outputStream().use { stream.copyTo(it) } }
            currentCoroutineContext().ensureActive()
            "attachments/${file.name}"
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    suspend fun resolve(relativePath: String): File? = withContext(Dispatchers.IO) {
        resolvePath(relativePath).takeIf { it.isFile }
    }

    suspend fun delete(relativePath: String) = withContext(Dispatchers.IO) {
        val file = resolvePath(relativePath)
        if (file.exists() && !file.delete()) throw IOException("Cannot delete attachment")
    }

    private fun resolvePath(relativePath: String): File {
        val root = directory.canonicalFile
        val file = File(appContext.filesDir, relativePath).canonicalFile
        require(file.parentFile == root) { "Invalid attachment path" }
        return file
    }
}
