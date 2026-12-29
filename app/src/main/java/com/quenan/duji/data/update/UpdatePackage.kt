package com.quenan.duji.data.update

import android.content.Context
import android.content.pm.PackageManager
import java.io.File
import java.io.IOException
import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class InvalidUpdatePackage : IOException()

internal class UpdatePackage(private val context: Context) {
    private val root = File(context.cacheDir, "updates")
    private val verified = File(root, "verified")

    fun file(release: UpdateRelease) = File(verified, "update-${release.tag}.apk")

    fun clean(keep: UpdateRelease?) {
        File(root, "download.part").delete()
        File(root, "download.apk").delete()
        val target = keep?.let(::file)
        verified.listFiles()?.forEach { if (it != target) it.delete() }
    }

    fun hasValidFile(release: UpdateRelease): Boolean {
        val apk = file(release)
        if (!apk.isFile) return false
        return try {
            verify(apk, release)
            true
        } catch (_: Exception) {
            apk.delete()
            false
        }
    }

    suspend fun download(source: UpdateSource, release: UpdateRelease, progress: (Int?) -> Unit) {
        require(URI(release.url).host.equals(source.host, ignoreCase = true))
        clean(null)
        if (!verified.isDirectory && !verified.mkdirs()) throw IOException()
        val partial = File(root, "download.part")
        val candidate = File(root, "download.apk")
        val job = currentCoroutineContext()
        try {
            readHttps(release.url) { input, length ->
                val total = release.size.takeIf { it > 0 } ?: length
                if (total > MAX_BYTES) throw InvalidUpdatePackage()
                partial.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytes = 0L
                    var percent = -1
                    while (true) {
                        job.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        bytes += count
                        if (bytes > MAX_BYTES || (total > 0 && bytes > total)) throw InvalidUpdatePackage()
                        output.write(buffer, 0, count)
                        if (total > 0) {
                            val next = (100 * bytes / total).toInt()
                            if (next != percent) progress(next)
                            percent = next
                        }
                    }
                    if (total > 0 && bytes != total) throw InvalidUpdatePackage()
                }
            }
            if (!partial.renameTo(candidate)) throw IOException()
            try {
                verify(candidate, release)
            } catch (_: Exception) {
                throw InvalidUpdatePackage()
            }
            job.ensureActive()
            if (!candidate.renameTo(file(release))) throw IOException()
        } finally {
            partial.delete()
            candidate.delete()
        }
    }

    private fun verify(apk: File, release: UpdateRelease) {
        require(apk.length() in 1..MAX_BYTES && (release.size <= 0 || apk.length() == release.size))
        if (release.sha256.isNotEmpty()) {
            val digest = MessageDigest.getInstance("SHA-256")
            apk.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            require(digest.digest().toHexString().equals(release.sha256, ignoreCase = true))
        }
        ZipFile(apk).use { require(it.getEntry("AndroidManifest.xml") != null) }
        val flags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        val pm = context.packageManager
        val candidate = requireNotNull(pm.getPackageArchiveInfo(apk.absolutePath, flags))
        val installed = pm.getPackageInfo(context.packageName, flags)
        require(candidate.packageName == installed.packageName && candidate.longVersionCode > installed.longVersionCode)
        require(ReleaseVersion.parse(candidate.versionName.orEmpty()) == ReleaseVersion.parse(release.tag))
        val current = requireNotNull(installed.signingInfo?.apkContentsSigners).toSet()
        val incoming = requireNotNull(candidate.signingInfo)
        require(current.isNotEmpty() && (incoming.apkContentsSigners.toSet() == current ||
            (current.size == 1 && !incoming.hasMultipleSigners() && current.single() in incoming.signingCertificateHistory)))
    }

    private companion object {
        const val MAX_BYTES = 256L * 1024 * 1024
    }
}
