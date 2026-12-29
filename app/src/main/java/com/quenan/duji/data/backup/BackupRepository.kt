package com.quenan.duji.data.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.quenan.duji.data.DujiDatabase
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.files.PrivateFileStore
import com.quenan.duji.data.pomodoro.PomodoroStatsRepository
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class BackupPreview(
    val createdAt: Long?,
    val summary: BackupSummary,
    val legacy: LegacyBackupInfo?,
)

internal enum class ImportResult { IMPORTED, UNCHANGED, FOCUS_FAILED }

internal class BackupRepository(
    context: Context,
    private val database: DujiDatabase,
    private val days: DayRepository,
    files: PrivateFileStore,
    private val stats: PomodoroStatsRepository,
    private val onImported: suspend (Boolean, Boolean) -> Unit,
) {
    private val dao = database.backupDao()
    private val archive = BackupArchive(context, files, days)
    private val imports = Mutex()
    val summary = combine(dao.observeCounts(), stats.history) { counts, history ->
        BackupSummary(counts, history.size)
    }

    suspend fun export(uri: Uri, format: BackupFormat) = withContext(Dispatchers.IO) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        val focus = stats.snapshot()
        val data = database.withTransaction {
            BackupManifest(System.currentTimeMillis(), dao.days(), dao.people(), dao.items(), dao.records(), focus)
        }
        archive.export(uri, data, format)
    }

    suspend fun importBackup(
        uri: Uri,
        format: BackupFormat,
        confirm: suspend (BackupPreview) -> Boolean,
    ): ImportResult? = withContext(Dispatchers.IO) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        archive.read(uri, format) { data, zip ->
            if (!confirm(BackupPreview(data.createdAt, data.summary, data.legacy))) return@read null
            imports.withLock { merge(data, zip) }
        }
    }

    private suspend fun merge(data: BackupManifest, zip: ZipFile?): ImportResult {
        val legacy = data.legacy != null
        val existingDays = dao.dayIdentities().groupMatches {
            Triple(it.createdAt, it.name, it.targetEpochDay.takeIf { legacy })
        }
        val existingPeople = dao.personIdentities().groupMatches { it.createdAt to it.name }
        val dayIds = mutableMapOf<Long, Long>()
        val backgrounds = mutableMapOf<Long, String>()
        val avatars = mutableMapOf<Long, String>()
        val newDays = data.days.filter { day ->
            val key = Triple(day.createdAt, day.draft.name, day.draft.targetEpochDay.takeIf { legacy })
            val local = existingDays[key]?.removeFirstOrNull() ?: return@filter true
            dayIds[day.id] = local.id
            if (local.image == null && day.backgroundPath != null && local.targetEpochDay == day.draft.targetEpochDay) {
                backgrounds[local.id] = day.backgroundPath
            }
            false
        }
        val newPeople = data.people.filter { person ->
            val local = existingPeople[person.createdAt to person.name]?.removeFirstOrNull() ?: return@filter true
            if (local.image == null && person.avatarPath != null) avatars[local.id] = person.avatarPath
            false
        }
        val images = mutableMapOf<String, File>()
        fun imagePath(name: String) = "attachments/${images.getValue(name).name}"
        var committed = false
        try {
            val names = buildList {
                newDays.mapNotNullTo(this) { it.backgroundPath }
                newPeople.mapNotNullTo(this) { it.avatarPath }
                addAll(backgrounds.values)
                addAll(avatars.values)
            }
            for (name in names) {
                currentCoroutineContext().ensureActive()
                images[name] = archive.extractImage(requireNotNull(zip), name)
            }
            currentCoroutineContext().ensureActive()
            return withContext(NonCancellable) {
                val checkInsChanged = database.withTransaction {
                    val today = LocalDate.now()
                    for (day in newDays) {
                        val current = if (day.calculatedForEpochDay == today.toEpochDay()) day else {
                            val refreshed = days.event(day.draft, today, day.createdAt)
                            day.copy(
                                calculatedForEpochDay = refreshed.calculatedForEpochDay,
                                nextOccurrenceEpochDay = refreshed.nextOccurrenceEpochDay,
                            )
                        }
                        dayIds[day.id] = database.dayDao().insert(current.copy(
                            id = 0, backgroundPath = day.backgroundPath?.let(::imagePath),
                        ))
                    }
                    for (person in newPeople) {
                        database.personDao().insert(person.copy(
                            id = 0, linkedBirthdayId = person.linkedBirthdayId?.let(dayIds::getValue),
                            avatarPath = person.avatarPath?.let(::imagePath),
                        ))
                    }
                    for ((id, name) in backgrounds) check(dao.restoreBackground(id, imagePath(name)) == 1)
                    for ((id, name) in avatars) check(dao.restoreAvatar(id, imagePath(name)) == 1)
                    mergeCheckIns(data)
                }
                committed = true
                val focusDays = try {
                    stats.importMissing(data.focus)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                val imagesChanged = backgrounds.isNotEmpty() || avatars.isNotEmpty()
                if (imagesChanged || checkInsChanged) runCatching { onImported(imagesChanged, checkInsChanged) }
                when {
                    focusDays == null -> ImportResult.FOCUS_FAILED
                    newDays.isEmpty() && newPeople.isEmpty() && !imagesChanged && !checkInsChanged && focusDays == 0 ->
                        ImportResult.UNCHANGED
                    else -> ImportResult.IMPORTED
                }
            }
        } finally {
            if (!committed) images.values.forEach(File::delete)
        }
    }

    private suspend fun mergeCheckIns(data: BackupManifest): Boolean {
        if (data.items.isEmpty()) return false
        val existing = dao.items().groupMatches { it.name }
        var changed = false
        val itemIds = data.items.associate { item ->
            val id = existing[item.name]?.removeFirstOrNull()?.id
                ?: database.checkInDao().insert(item.copy(id = 0)).also { changed = true }
            item.id to id
        }
        for (batch in data.records.asSequence().chunked(500)) {
            val records = batch.map { it.copy(itemId = itemIds.getValue(it.itemId)) }
            if (dao.insertRecords(records).any { it != -1L }) changed = true
        }
        return changed
    }
}

private fun <T, K> List<T>.groupMatches(key: (T) -> K): Map<K, ArrayDeque<T>> {
    val groups = mutableMapOf<K, ArrayDeque<T>>()
    for (row in this) groups.getOrPut(key(row)) { ArrayDeque(1) }.add(row)
    return groups
}
