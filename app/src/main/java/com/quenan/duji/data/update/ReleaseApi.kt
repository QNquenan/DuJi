package com.quenan.duji.data.update

import com.quenan.duji.BuildConfig
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject

internal enum class UpdateSource(val repository: String, private val api: String, val host: String) {
    GITEE(BuildConfig.GITEE_REPOSITORY, "https://gitee.com/api/v5/repos", "gitee.com"),
    GITHUB(BuildConfig.GITHUB_REPOSITORY, "https://api.github.com/repos", "github.com");

    val releasesUrl get() = "$api/$repository/releases?page=1&per_page=10&direction=desc"
}

internal data class ReleaseVersion(
    val major: Int, val minor: Int, val patch: Int, val beta: Int?, val date: Int,
) : Comparable<ReleaseVersion> {
    override fun compareTo(other: ReleaseVersion) = compareValuesBy(
        this, other, { it.major }, { it.minor }, { it.patch }, { it.beta ?: 0 }, { it.date },
    )

    companion object {
        private val tag = Regex("""[vV]?([0-9]+)\.([0-9]+)\.([0-9]+)(?:\.([0-9]+))?(?:-([0-9]{6}|[0-9]{8}))?(?:\+[a-zA-Z0-9.-]+)?""")

        fun parse(value: String): ReleaseVersion? {
            val match = tag.matchEntire(value.trim()) ?: return null
            val (major, minor, patch, beta, suffix) = match.destructured
            val date = when (suffix.length) {
                0 -> 0
                6 -> 20000000 + suffix.toInt()
                else -> suffix.toInt()
            }
            if (suffix.isNotEmpty() && runCatching {
                    LocalDate.of(date / 10000, date / 100 % 100, date % 100)
                }.isFailure) return null
            return ReleaseVersion(
                major.toIntOrNull() ?: return null,
                minor.toIntOrNull() ?: return null,
                patch.toIntOrNull() ?: return null,
                if (beta.isEmpty()) null else beta.toIntOrNull() ?: return null,
                date,
            )
        }
    }
}

internal data class UpdateRelease(
    val tag: String,
    val date: String,
    val notes: List<String>,
    val url: String,
    val size: Long,
    val sha256: String,
)

private val bullet = Regex("""^(?:[-*+•]|[0-9]+[.)])\s+""")
private val digestPattern = Regex("[0-9a-fA-F]{64}")

private fun JSONObject.apkAsset(): JSONObject? {
    val assets = optJSONArray("assets") ?: return null
    return (0 until assets.length()).asSequence().map(assets::getJSONObject)
        .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
}

internal suspend fun latestRelease(source: UpdateSource, beta: Boolean, downloadTest: Boolean = false): UpdateRelease? {
    require(source.repository.isNotEmpty())
    val releases = readHttps(source.releasesUrl) { input, _ ->
        val bytes = input.readNBytes(2_097_153)
        if (bytes.size > 2_097_152) throw IOException()
        JSONArray(bytes.toString(Charsets.UTF_8))
    }
    var newest = if (downloadTest) null else requireNotNull(ReleaseVersion.parse(BuildConfig.VERSION_NAME))
    var selected: JSONObject? = null
    for (index in 0 until releases.length()) {
        val item = releases.getJSONObject(index)
        if (item.optBoolean("draft")) continue
        val version = ReleaseVersion.parse(item.getString("tag_name")) ?: continue
        if (!beta && (version.beta != null || item.optBoolean("prerelease"))) continue
        if (downloadTest && item.apkAsset()?.optString("browser_download_url").isNullOrBlank()) continue
        if (newest == null || version > newest) {
            newest = version
            selected = item
        }
    }
    val release = selected ?: return null
    val apk = release.apkAsset()
    val hash = apk?.optString("digest")?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
        ?.substringAfter(':') ?: apk?.takeUnless { it.isNull("sha256") }?.optString("sha256").orEmpty()
    if (hash.isNotEmpty() && !digestPattern.matches(hash)) throw IOException()
    val date = runCatching {
        OffsetDateTime.parse(release.optString("created_at")).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate().toString()
    }.getOrDefault("")
    val notes = if (release.isNull("body")) emptyList() else release.optString("body").lineSequence()
        .map { it.trim().trimStart('#').trim().replaceFirst(bullet, "").replace("**", "") }
        .filter(String::isNotBlank).take(100).map { it.take(512) }.toList()
    return UpdateRelease(
        tag = release.getString("tag_name").trim(),
        date = date,
        notes = notes,
        url = apk?.takeUnless { it.isNull("browser_download_url") }?.optString("browser_download_url").orEmpty(),
        size = apk?.optLong("size", 0L) ?: 0L,
        sha256 = hash,
    )
}

internal suspend fun <T> readHttps(url: String, read: (InputStream, Long) -> T): T {
    var uri = URI(url)
    repeat(6) {
        currentCoroutineContext().ensureActive()
        if (uri.scheme != "https" || uri.host == null || uri.userInfo != null) throw IOException()
        val connection = uri.toURL().openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.setRequestProperty("User-Agent", "Duji/${BuildConfig.VERSION_NAME}")
            val status = connection.responseCode
            currentCoroutineContext().ensureActive()
            when (status) {
                200 -> return connection.inputStream.use { read(it, connection.contentLengthLong) }
                301, 302, 303, 307, 308 -> uri = uri.resolve(connection.getHeaderField("Location") ?: throw IOException())
                else -> throw IOException("HTTP $status")
            }
        } finally {
            connection.disconnect()
        }
    }
    throw IOException()
}
