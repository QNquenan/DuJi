package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.data.people.Person
import com.quenan.duji.data.people.PersonRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

internal class PersonDetailViewModel(
    id: Long,
    repository: PersonRepository,
) : ViewModel() {
    val profile: StateFlow<Person?> = repository.observe(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
