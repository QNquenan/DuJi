package com.quenan.duji.data.people

import androidx.room.withTransaction
import com.quenan.duji.data.DujiDatabase
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayRepeat
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.files.PersonAvatarStore
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

internal class PersonRepository(
    private val database: DujiDatabase,
    private val days: DayRepository,
    private val avatars: PersonAvatarStore,
    private val onChanged: suspend (id: Long, birthdayId: Long?) -> Unit,
) {
    private val dao = database.personDao()

    fun observeAll(): Flow<List<Person>> = dao.observeAll()

    fun observe(id: Long): Flow<Person?> = dao.observe(id)

    suspend fun get(id: Long) = dao.get(id)

    suspend fun create(draft: PersonDraft): Long = withContext(Dispatchers.Default) {
        database.withTransaction {
            dao.insert(person(draft).copy(linkedBirthdayId = saveBirthday(null, draft)))
        }
    }

    suspend fun update(id: Long, draft: PersonDraft): Boolean = withContext(Dispatchers.Default) {
        val updated = database.withTransaction {
            val previous = dao.get(id) ?: return@withTransaction null
            val replacement = person(draft).copy(
                id = id, createdAt = previous.createdAt,
                linkedBirthdayId = saveBirthday(previous.linkedBirthdayId, draft),
                pinned = previous.pinned,
            )
            check(dao.update(replacement) == 1)
            if (previous.avatarPath != replacement.avatarPath) {
                previous.avatarPath?.let { runCatching { avatars.delete(it) } }
            }
            replacement
        } ?: return@withContext false
        onChanged(id, updated.linkedBirthdayId)
        true
    }

    suspend fun setPinned(id: Long, pinned: Boolean): Boolean = dao.setPinned(id, pinned) == 1

    suspend fun delete(id: Long): Boolean {
        val person = dao.get(id) ?: return false
        if (dao.delete(id) != 1) return false
        onChanged(id, null)
        person.avatarPath?.let { runCatching { avatars.delete(it) } }
        return true
    }

    private suspend fun saveBirthday(id: Long?, draft: PersonDraft): Long? {
        val date = draft.birthdayEpochDay ?: return null
        if (!draft.linkBirthday) return null
        val dayDao = database.dayDao()
        val previous = id?.let { dayDao.get(it) }
        val birthday = days.event(
            DayDraft(
                name = draft.name.trim(), targetEpochDay = date, isLunar = draft.birthdayLunar,
                repeatRule = DayRepeat.BIRTHDAY, customCycleDays = null, pinned = previous?.draft?.pinned ?: false,
                hideYear = draft.birthdayHideYear, emoji = previous?.draft?.emoji ?: "🎂",
                includeStartDay = previous?.draft?.includeStartDay ?: false,
                reminderLeadDays = previous?.draft?.reminderLeadDays ?: 0,
                reminderMinutes = previous?.draft?.reminderMinutes ?: 9 * 60,
                preciseTime = previous?.draft?.preciseTime ?: false,
                color = previous?.draft?.color, nameBackgroundColor = previous?.draft?.nameBackgroundColor,
            ),
            LocalDate.now(), System.currentTimeMillis(),
        )
        if (previous == null) return dayDao.insert(birthday)
        check(dayDao.update(previous.copy(
            draft = birthday.draft, lunarDate = birthday.lunarDate,
            nextOccurrenceEpochDay = birthday.nextOccurrenceEpochDay,
            calculatedForEpochDay = birthday.calculatedForEpochDay, updatedAt = birthday.updatedAt,
        )) == 1)
        return previous.id
    }

    private fun person(draft: PersonDraft): Person {
        val normalized = draft.copy(name = draft.name.trim())
        require(normalized.name.isNotEmpty())
        return Person(
            name = normalized.name,
            gender = normalized.gender,
            color = normalized.color,
            avatarPath = normalized.avatarPath,
            phone = normalized.phone.trim(),
            address = normalized.address.trim(),
            appellation = normalized.appellation.trim(),
            website = normalized.website.trim(),
            birthdayEpochDay = normalized.birthdayEpochDay,
            birthdayLunar = normalized.birthdayLunar,
            birthdayHideYear = normalized.birthdayHideYear,
            relationship = normalized.relationship.trim(),
            notes = normalized.notes.trim(),
            favoriteFoods = normalized.favoriteFoods.normalizedLines(),
            dietaryRestrictions = normalized.dietaryRestrictions.normalizedLines(),
            hobbies = normalized.hobbies.normalizedLines(),
            createdAt = System.currentTimeMillis(),
        )
    }
}

private fun List<String>.normalizedLines(): String = map(String::trim).filter(String::isNotEmpty).joinToString("\n")
