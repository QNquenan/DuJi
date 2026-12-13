package com.quenan.duji.data.day

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.quenan.duji.calendar.DayCalendar
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class DayRepository(private val dao: DayDao) {
    private val writes = Mutex()
    private var refreshedFor: LocalDate? = null

    fun observeDays(query: String = ""): Flow<PagingData<DaySummary>> = Pager(
        config = PagingConfig(
            pageSize = 50,
            initialLoadSize = 50,
            prefetchDistance = 10,
            enablePlaceholders = false,
            maxSize = 200,
        ),
        pagingSourceFactory = { dao.pagingSource(query) },
    ).flow.map { page ->
        page.map { item ->
            withContext(Dispatchers.Default) {
                val date = LocalDate.ofEpochDay(item.nextOccurrenceEpochDay)
                DaySummary(item, date, if (item.isLunar) DayCalendar.lunar(date) else null)
            }
        }
    }

    suspend fun get(id: Long): DayEvent? = dao.get(id)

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
                .copy(id = id, createdAt = previous.createdAt)
            dao.update(replacement) == 1
        }
    }

    suspend fun delete(id: Long): Boolean = writes.withLock { dao.delete(id) == 1 }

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

    private fun event(draft: DayDraft, today: LocalDate, now: Long): DayEvent {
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
