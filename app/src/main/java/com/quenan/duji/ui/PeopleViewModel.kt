package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayRepeat
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.people.Person
import com.quenan.duji.data.people.PersonDraft
import com.quenan.duji.data.people.PersonRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal enum class PersonSaveState { IDLE, SAVING, SAVED, ERROR }

internal class PeopleViewModel(
    private val people: PersonRepository,
    private val days: DayRepository,
) : ViewModel() {
    val profiles: StateFlow<List<Person>> = people.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun observeProfile(id: Long): Flow<Person?> = people.observe(id)

    private var saveState = PersonSaveState.IDLE

    fun create(draft: PersonDraft, onResult: (PersonSaveState) -> Unit) {
        if (saveState == PersonSaveState.SAVING) return
        saveState = PersonSaveState.SAVING
        onResult(saveState)
        viewModelScope.launch {
            saveState = runCatching {
                people.create(draft)
                if (draft.linkBirthday && draft.birthdayEpochDay != null) {
                    days.create(DayDraft(
                        name = draft.name.trim(),
                        targetEpochDay = draft.birthdayEpochDay,
                        isLunar = draft.birthdayLunar,
                        repeatRule = DayRepeat.BIRTHDAY,
                        customCycleDays = null,
                        pinned = false,
                        hideYear = draft.birthdayHideYear,
                        emoji = "🎂",
                        includeStartDay = false,
                        reminderLeadDays = 0,
                        reminderMinutes = 9 * 60,
                        preciseTime = false,
                        color = null,
                    ))
                }
                PersonSaveState.SAVED
            }.getOrElse { PersonSaveState.ERROR }
            onResult(saveState)
        }
    }
}
