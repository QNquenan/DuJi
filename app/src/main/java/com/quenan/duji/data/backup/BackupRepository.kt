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

internal data class BackupPreview(val createdAt: Long, val summary: BackupSummary)

internal enum class ImportResult { IMPORTED, UNCHANGED, FOCUS_FAILED }

internal class BackupRepository(
    context: Context,
    private val database: DujiDatabase,
    private val days: DayRepository,
    files: PrivateFileStore,
    private val stats: PomodoroStatsRepository,
    private val onCheckInsImported: suspend () -> Unit,
) {
    private val dao = database.backupDao()
    private val archive = BackupArchive(context, files, days)
    private val imports = Mutex()
    val summary = combine(dao.observeCounts(), stats.history) { counts, history ->
        BackupSummary(counts, history.size)
    }

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        val focus = stats.snapshot()
        val data = database.withTransaction {
            BackupManifest(System.currentTimeMillis(), dao.days(), dao.people(), dao.items(), dao.records(), focus)
        }
        archive.export(uri, data)
    }

    suspend fun importBackup(
        uri: Uri,
        confirm: suspend (BackupPreview) -> Boolean,
    ): ImportResult? = withContext(Dispatchers.IO) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        archive.read(uri) { data, zip ->
            if (!confirm(BackupPreview(data.createdAt, data.summary))) return@read null
            imports.withLock { merge(data, zip) }
        }
    }

    private suspend fun merge(data: BackupManifest, zip: ZipFile): ImportResult {
        val existingDays = dao.dayIdentities().groupIds({ it.createdAt to it.name }, { it.id })
        val existingPeople = dao.personIdentities().groupIds({ it.createdAt to it.name }, { it.id })
        val dayIds = mutableMapOf<Long, Long>()
        val newDays = data.days.filter { day ->
            val id = existingDays[day.createdAt to day.draft.name]?.removeFirstOrNull()
            if (id != null) dayIds[day.id] = id
            id == null
        }
        val newPeople = data.people.filter { existingPeople[it.createdAt to it.name]?.removeFirstOrNull() == null }
        val images = mutableMapOf<String, File>()
        var committed = false
        try {
            val names = newDays.mapNotNull { it.backgroundPath } + newPeople.mapNotNull { it.avatarPath }
            for (name in names) {
                currentCoroutineContext().ensureActive()
                images[name] = archive.extractImage(zip, name)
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
                            id = 0, backgroundPath = day.backgroundPath?.let { "attachments/${images.getValue(it).name}" },
                        ))
                    }
                    for (person in newPeople) {
                        database.personDao().insert(person.copy(
                            id = 0, linkedBirthdayId = person.linkedBirthdayId?.let(dayIds::getValue),
                            avatarPath = person.avatarPath?.let { "attachments/${images.getValue(it).name}" },
                        ))
                    }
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
                if (checkInsChanged) runCatching { onCheckInsImported() }
                when {
                    focusDays == null -> ImportResult.FOCUS_FAILED
                    newDays.isEmpty() && newPeople.isEmpty() && !checkInsChanged && focusDays == 0 ->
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
        val existing = dao.items().groupIds({ it.name }, { it.id })
        var changed = false
        val itemIds = data.items.associate { item ->
            val id = existing[item.name]?.removeFirstOrNull()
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

private fun <T, K> List<T>.groupIds(key: (T) -> K, id: (T) -> Long): Map<K, ArrayDeque<Long>> {
    val groups = mutableMapOf<K, ArrayDeque<Long>>()
    for (row in this) groups.getOrPut(key(row)) { ArrayDeque(1) }.add(id(row))
    return groups
}
