package com.quenan.duji.data.update

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quenan.duji.BuildConfig
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val Context.updateStore by preferencesDataStore(name = "updates")
private val sourceKey = stringPreferencesKey("source")
private val betaKey = booleanPreferencesKey("beta")
private val automaticKey = booleanPreferencesKey("automatic")
private val remindKey = booleanPreferencesKey("remind")
private val ignoredKey = stringPreferencesKey("ignored")
private val cacheKey = stringPreferencesKey("release")

internal data class UpdateOptions(
    val source: UpdateSource = if (BuildConfig.GITEE_REPOSITORY.isBlank() &&
        BuildConfig.GITHUB_REPOSITORY.isNotBlank()) UpdateSource.GITHUB else UpdateSource.GITEE,
    val beta: Boolean = false,
    val automatic: Boolean = true,
    val remind: Boolean = true,
) {
    val effectiveSource get() = if (beta) UpdateSource.GITEE else source
    val cacheId get() = "$effectiveSource/${effectiveSource.repository}/$beta/${BuildConfig.VERSION_NAME}"
}

internal enum class UpdateStage { LOADING, IDLE, CHECKING, DOWNLOADING, READY, INSTALLING }
internal enum class UpdateMessage { NOT_CONFIGURED, FAILED, LATEST, MISSING_APK, DOWNLOAD_FAILED, INVALID_APK, SAVE_FAILED }

internal data class UpdateState(
    val options: UpdateOptions = UpdateOptions(),
    val stage: UpdateStage = UpdateStage.LOADING,
    val release: UpdateRelease? = null,
    val lastCheck: String = "",
    val ignored: String = "",
    val dismissed: String = "",
) {
    val busy get() = stage != UpdateStage.IDLE && stage != UpdateStage.READY
    val reminder get() = release?.takeIf {
        options.automatic && options.remind && !busy && it.tag != ignored && it.tag != dismissed
    }
}

internal class UpdateRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val transfers = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val store = context.updateStore
    private val packages = UpdatePackage(context)
    private val mutableState = MutableStateFlow(UpdateState())
    private val messages = MutableSharedFlow<UpdateMessage>(extraBufferCapacity = 1)
    private val percent = MutableStateFlow<Int?>(null)
    val state = mutableState.asStateFlow()
    val events = messages.asSharedFlow()
    val progress = percent.asStateFlow()
    private var current: UpdateState
        get() = mutableState.value
        set(value) { mutableState.value = value }

    private val loaded = scope.async {
        val prefs = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.first()
        val options = UpdateOptions(
            source = UpdateSource.entries.firstOrNull { it.name == prefs[sourceKey] } ?: UpdateOptions().source,
            beta = prefs[betaKey] ?: false,
            automatic = prefs[automaticKey] ?: true,
            remind = prefs[remindKey] ?: true,
        )
        current = withContext(Dispatchers.IO) {
            val cache = runCatching { JSONObject(prefs[cacheKey].orEmpty()) }.getOrNull()
                ?.takeIf { it.optString("id") == options.cacheId }
            val release = cache?.takeIf { it.has("tag") }?.let {
                val version = ReleaseVersion.parse(it.optString("tag")) ?: return@let null
                if (version <= requireNotNull(ReleaseVersion.parse(BuildConfig.VERSION_NAME))) return@let null
                UpdateRelease(
                    it.getString("tag"), it.optString("published"), it.optString("notes").lines().filter(String::isNotBlank),
                    it.optString("url"), it.optLong("size", 0), it.optString("sha256"),
                )
            }
            packages.clean(release)
            val ready = release != null && packages.hasValidFile(release)
            UpdateState(
                options, if (ready) UpdateStage.READY else UpdateStage.IDLE, release,
                cache?.optString("checked").orEmpty(), prefs[ignoredKey].orEmpty(),
            )
        }
    }

    fun configure(change: (UpdateOptions) -> UpdateOptions) {
        if (current.busy) return
        val options = change(current.options)
        if (options == current.options) return
        val reset = options.cacheId != current.options.cacheId
        current = if (reset) UpdateState(options, UpdateStage.IDLE, ignored = current.ignored)
            else current.copy(options = options)
        scope.launch {
            try {
                store.edit {
                    it[sourceKey] = options.source.name
                    it[betaKey] = options.beta
                    it[automaticKey] = options.automatic
                    it[remindKey] = options.remind
                    if (reset) it.remove(cacheKey)
                }
            } catch (_: IOException) {
                messages.tryEmit(UpdateMessage.SAVE_FAILED)
            }
        }
        if (options.automatic) check()
    }

    fun dismiss(tag: String, ignore: Boolean = false) {
        current = current.copy(dismissed = tag, ignored = if (ignore) tag else current.ignored)
        if (ignore) scope.launch {
            try {
                store.edit { it[ignoredKey] = tag }
            } catch (_: IOException) {
                messages.tryEmit(UpdateMessage.SAVE_FAILED)
            }
        }
    }

    private suspend fun cache(release: UpdateRelease?, date: String) {
        val json = JSONObject().put("id", current.options.cacheId).put("checked", date)
        if (release != null) {
            json.put("tag", release.tag).put("published", release.date).put("notes", release.notes.joinToString("\n"))
                .put("url", release.url).put("size", release.size).put("sha256", release.sha256)
        }
        store.edit { it[cacheKey] = json.toString() }
    }

    fun cancelTransfers() {
        transfers.coroutineContext.cancelChildren()
    }

    fun check(manual: Boolean = false) {
        transfers.launch {
            loaded.await()
            val before = current
            val options = before.options
            val today = LocalDate.now().toString()
            if (before.busy || (!manual && (!options.automatic || before.lastCheck == today))) return@launch
            if (options.effectiveSource.repository.isBlank()) {
                if (manual) messages.tryEmit(UpdateMessage.NOT_CONFIGURED)
                return@launch
            }
            current = before.copy(stage = UpdateStage.CHECKING)
            try {
                val release = withContext(Dispatchers.IO) { latestRelease(options.effectiveSource, options.beta) }
                cache(release, today)
                val ready = withContext(Dispatchers.IO) {
                    packages.clean(release)
                    release != null && packages.hasValidFile(release)
                }
                current = current.copy(
                    stage = if (ready) UpdateStage.READY else UpdateStage.IDLE,
                    release = release, lastCheck = today,
                    dismissed = if (manual && release != null) release.tag else current.dismissed,
                )
                if (manual && release == null) messages.tryEmit(UpdateMessage.LATEST)
            } catch (e: Exception) {
                current = current.copy(stage = before.stage)
                if (e is CancellationException) throw e
                if (manual) messages.tryEmit(UpdateMessage.FAILED)
            }
        }
    }

    fun download() {
        val target = current.release ?: return
        if (current.stage != UpdateStage.IDLE) return
        val options = current.options
        percent.value = null
        current = current.copy(stage = UpdateStage.DOWNLOADING, dismissed = target.tag)
        transfers.launch {
            try {
                val release = if (target.url.isNotBlank()) target else withContext(Dispatchers.IO) {
                    latestRelease(options.effectiveSource, options.beta)
                }
                if (release == null || release.tag != target.tag || release.url.isBlank()) {
                    messages.tryEmit(UpdateMessage.MISSING_APK)
                    return@launch
                }
                if (release != target) {
                    cache(release, current.lastCheck)
                    current = current.copy(release = release)
                }
                withContext(Dispatchers.IO) {
                    if (!packages.hasValidFile(release)) packages.download(options.effectiveSource, release) {
                        percent.value = it
                    }
                }
                current = current.copy(stage = UpdateStage.READY)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                messages.tryEmit(if (e is InvalidUpdatePackage) UpdateMessage.INVALID_APK else UpdateMessage.DOWNLOAD_FAILED)
            } finally {
                if (current.stage == UpdateStage.DOWNLOADING) current = current.copy(stage = UpdateStage.IDLE)
            }
        }
    }

    suspend fun testDownload(progress: (Int?) -> Unit): UpdateMessage? {
        loaded.await()
        val options = current.options
        val source = options.effectiveSource
        if (source.repository.isBlank()) return UpdateMessage.NOT_CONFIGURED
        return withContext(Dispatchers.IO) {
            try {
                val release = latestRelease(source, options.beta, downloadTest = true)
                    ?: return@withContext UpdateMessage.MISSING_APK
                progress(null)
                packages.testDownload(source, release, progress)
                null
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e is InvalidUpdatePackage) UpdateMessage.INVALID_APK else UpdateMessage.DOWNLOAD_FAILED
            }
        }
    }

    suspend fun install(launchInstaller: (File) -> Unit) {
        val release = current.release ?: return
        if (current.stage != UpdateStage.READY) return
        current = current.copy(stage = UpdateStage.INSTALLING, dismissed = release.tag)
        try {
            if (!withContext(Dispatchers.IO) { packages.hasValidFile(release) }) {
                current = current.copy(stage = UpdateStage.IDLE)
                messages.tryEmit(UpdateMessage.INVALID_APK)
                return
            }
            val apk = packages.file(release)
            val installed = withContext(Dispatchers.IO) {
                runCatching { tryAuthorizedInstall(context, apk) }.getOrDefault(false)
            }
            if (!installed) launchInstaller(apk)
        } finally {
            if (current.stage == UpdateStage.INSTALLING) current = current.copy(stage = UpdateStage.READY)
        }
    }
}
