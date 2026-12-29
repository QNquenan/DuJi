package com.quenan.duji.data.day

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.room.RoomRawQuery
import com.quenan.duji.calendar.DayCalendar
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class DayRepository(private val dao: DayDao, private val onChanged: suspend (Long) -> Unit) {
    private val writes = Mutex()
    private var refreshedFor: LocalDate? = null

    private fun listQuery(query: String, sort: DaySort): RoomRawQuery {
        val column = when (sort.field) {
            DaySortField.NAME -> "name COLLATE LOCALIZED"
            DaySortField.DATE -> "nextOccurrenceEpochDay"
        }
        val direction = when (sort.direction) {
            DaySortDirection.ASCENDING -> "ASC"
            DaySortDirection.DESCENDING -> "DESC"
        }
        return RoomRawQuery(
            sql = """
                SELECT id, name, nextOccurrenceEpochDay, isLunar, hideYear, pinned,
                       emoji, includeStartDay, preciseTime, color, nameBackgroundColor
                FROM day_events
                WHERE ? = '' OR instr(lower(name), lower(?)) > 0
                ORDER BY pinned DESC, $column $direction, id DESC
            """.trimIndent(),
            onBindStatement = {
                it.bindText(1, query)
                it.bindText(2, query)
            },
        )
    }

    fun observeDays(query: String = "", sort: DaySort = DaySort()): Flow<PagingData<DayListItem>> {
        val sql = listQuery(query, sort)
        return Pager(
            config = PagingConfig(
                pageSize = 50,
                initialLoadSize = 50,
                prefetchDistance = 10,
                enablePlaceholders = false,
                maxSize = 200,
            ),
            pagingSourceFactory = { dao.pagingSource(sql) },
        ).flow
    }

    suspend fun get(id: Long): DayEvent? = dao.get(id)

    fun observeChoices(sort: DaySort) = dao.observeChoices(listQuery("", sort))

    fun observe(id: Long): Flow<DayEvent?> = dao.observe(id)

    suspend fun updateAppearance(
        id: Long, color: Int?, path: String?, scale: Float, offsetX: Float, offsetY: Float,
        brightness: Float, blur: Boolean, blurRadius: Float, appearance: DayAppearanceEffects,
    ): Boolean = writes.withLock {
        require(scale.isFinite() && scale in 1f..5f && offsetX.isFinite() && offsetY.isFinite())
        require(brightness.isFinite() && brightness in -50f..50f)
        require(blurRadius.isFinite() && blurRadius in 0f..80f)
        appearance.validate()
        val previous = dao.get(id) ?: return@withLock false
        dao.update(previous.copy(
            draft = previous.draft.copy(color = color), backgroundPath = path,
            backgroundScale = scale, backgroundOffsetX = offsetX, backgroundOffsetY = offsetY,
            backgroundBrightness = brightness, backgroundBlur = blur, backgroundBlurRadius = blurRadius,
            appearance = appearance,
            updatedAt = System.currentTimeMillis(),
        )) == 1
    }.also { if (it) onChanged(id) }

    suspend fun create(draft: DayDraft): Long = writes.withLock {
        withContext(Dispatchers.Default) {
            val now = System.currentTimeMillis()
            dao.insert(event(draft, LocalDate.now(), now))
        }
    }

    suspend fun update(id: Long, draft: DayDraft): Boolean = writes.withLock {
        withContext(Dispatchers.Default) {
            val previous = dao.get(id) ?: return@withContext false
            val replacement = event(draft, LocalDate.now(), System.currentTimeMillis())
                .copy(
                    id = id, createdAt = previous.createdAt,
                    backgroundPath = previous.backgroundPath, backgroundScale = previous.backgroundScale,
                    backgroundOffsetX = previous.backgroundOffsetX, backgroundOffsetY = previous.backgroundOffsetY,
                    backgroundBrightness = previous.backgroundBrightness, backgroundBlur = previous.backgroundBlur,
                    backgroundBlurRadius = previous.backgroundBlurRadius,
                    appearance = previous.appearance,
                )
            dao.update(replacement) == 1
        }
    }.also { if (it) onChanged(id) }

    suspend fun setPinned(id: Long, pinned: Boolean): Boolean = writes.withLock {
        dao.setPinned(id, pinned, System.currentTimeMillis()) == 1
    }

    suspend fun delete(id: Long): Boolean = writes.withLock { dao.delete(id) == 1 }
        .also { if (it) onChanged(id) }

    suspend fun refreshOccurrences(today: LocalDate) = writes.withLock {
        if (refreshedFor == today) return@withLock
        withContext(Dispatchers.Default) {
            val epochDay = today.toEpochDay()
            suspend fun refresh(load: suspend (Long, Int) -> List<DayEvent>) {
                while (true) {
                    val events = load(epochDay, 256)
                    if (events.isEmpty()) break
                    dao.updateSchedules(events.map {
                        DayScheduleUpdate(
                            id = it.id,
                            nextOccurrenceEpochDay = DayOccurrences.next(it.draft, it.lunarDate, today).toEpochDay(),
                            calculatedForEpochDay = epochDay,
                        )
                    })
                }
            }
            refresh(dao::expired)
            refresh(dao::afterClockRollback)
            refreshedFor = today
        }
    }

    internal fun event(draft: DayDraft, today: LocalDate, now: Long): DayEvent {
        require(draft.name.isNotBlank())
        val target = LocalDate.ofEpochDay(draft.targetEpochDay)
        if (draft.repeatRule != DayRepeat.CUSTOM) require(target in DayCalendar.minimum..DayCalendar.maximum)
        require(draft.reminderMinutes in 0..1439)
        require(draft.reminderLeadDays in setOf(0, 1, 7))
        if (draft.repeatRule == DayRepeat.CUSTOM) require((draft.customCycleDays ?: 0) > 0)
        val normalized = draft.copy(
            name = draft.name.trim(),
            emoji = draft.emoji?.trim()?.takeIf { it.isNotEmpty() },
            customCycleDays = draft.customCycleDays.takeIf { draft.repeatRule == DayRepeat.CUSTOM },
            hideYear = draft.repeatRule == DayRepeat.MONTHLY ||
                (draft.hideYear && draft.repeatRule == DayRepeat.BIRTHDAY),
        )
        val lunar = if (normalized.isLunar) DayCalendar.lunar(target) else null
        return DayEvent(
            draft = normalized,
            lunarDate = lunar,
            nextOccurrenceEpochDay = DayOccurrences.next(normalized, lunar, today).toEpochDay(),
            calculatedForEpochDay = today.toEpochDay(),
            createdAt = now,
            updatedAt = now,
        )
    }
}
