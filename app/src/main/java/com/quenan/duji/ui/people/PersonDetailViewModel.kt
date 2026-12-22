package com.quenan.duji.ui

import androidx.lifecycle.viewModelScope
import com.quenan.duji.calendar.DayCalendar
import com.quenan.duji.data.day.DayOccurrences
import com.quenan.duji.data.day.DayTimeSource
import com.quenan.duji.data.people.Person
import com.quenan.duji.data.people.PersonRepository
import java.time.LocalDate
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
) : PersonActionViewModel(repository) {
    val state = combine(repository.observe(id), timeSource.observe()) { person, environment ->
        val days = person?.birthdayEpochDay?.let { epoch ->
            val date = LocalDate.ofEpochDay(epoch)
            val lunar = if (person.birthdayLunar) DayCalendar.lunar(date) else null
            val next = DayOccurrences.nextYearly(date, lunar, environment.today)
            next.toEpochDay() - environment.today.toEpochDay()
        }
        PersonDetailState(person, days)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
