package com.quenan.duji.ui

import androidx.lifecycle.viewModelScope
import com.quenan.duji.data.day.DayTimeSource
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.data.people.Person
import com.quenan.duji.data.people.PersonRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

internal data class PersonDetailState(
    val person: Person?,
    val daysUntilBirthday: Long?,
)

internal class PersonDetailViewModel(
    id: Long,
    repository: PersonRepository,
    timeSource: DayTimeSource,
    avatarStore: PersonAvatarStore,
) : PersonActionViewModel(repository, avatarStore) {
    val state = combine(repository.observe(id), timeSource.observe()) { person, environment ->
        PersonDetailState(person, person?.daysUntilBirthday(environment.today))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
