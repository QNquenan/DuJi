package com.quenan.duji.data.people

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

internal class PersonRepository(private val dao: PersonDao) {
    fun observeAll(): Flow<List<Person>> = dao.observeAll()

    fun observe(id: Long): Flow<Person?> = dao.observe(id)

    suspend fun create(draft: PersonDraft): Long = withContext(Dispatchers.Default) {
        val normalized = draft.copy(
            name = draft.name.trim(),
            phone = draft.phone.trim(),
            address = draft.address.trim(),
            appellation = draft.appellation.trim(),
            website = draft.website.trim(),
            relationship = draft.relationship.trim(),
            notes = draft.notes.trim(),
            favoriteFoods = draft.favoriteFoods.map(String::trim).filter(String::isNotEmpty),
            dietaryRestrictions = draft.dietaryRestrictions.map(String::trim).filter(String::isNotEmpty),
            hobbies = draft.hobbies.map(String::trim).filter(String::isNotEmpty),
        )
        require(normalized.name.isNotEmpty())
        dao.insert(Person(
            name = normalized.name,
            gender = normalized.gender,
            phone = normalized.phone,
            address = normalized.address,
            appellation = normalized.appellation,
            website = normalized.website,
            birthdayEpochDay = normalized.birthdayEpochDay,
            birthdayLunar = normalized.birthdayLunar,
            birthdayHideYear = normalized.birthdayHideYear,
            relationship = normalized.relationship,
            notes = normalized.notes,
            favoriteFoods = normalized.favoriteFoods.joinToString("\n"),
            dietaryRestrictions = normalized.dietaryRestrictions.joinToString("\n"),
            hobbies = normalized.hobbies.joinToString("\n"),
            createdAt = System.currentTimeMillis(),
        ))
    }
}
