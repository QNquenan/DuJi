package com.quenan.duji.ui

import android.icu.text.BreakIterator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.calendar.DayCalendar
import com.quenan.duji.data.day.DayOccurrences
import com.quenan.duji.data.day.DayTimeSource
import com.quenan.duji.data.files.PersonAvatarStore
import com.quenan.duji.data.people.Person
import com.quenan.duji.data.people.PersonDraft
import com.quenan.duji.data.people.PersonRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal enum class PersonSaveState { IDLE, SAVING, SAVED, ERROR }
internal enum class PersonItemAction { CREATE, EDIT, DELETE }
internal enum class PersonDeleteState { IDLE, DELETING, DELETED, ERROR }

internal data class PersonActionState(
    val action: PersonItemAction? = null,
    val person: Person? = null,
    val saveState: PersonSaveState = PersonSaveState.IDLE,
    val deleteState: PersonDeleteState = PersonDeleteState.IDLE,
) {
    val busy: Boolean get() = saveState == PersonSaveState.SAVING || deleteState == PersonDeleteState.DELETING
    val completed: Boolean get() = saveState == PersonSaveState.SAVED || deleteState == PersonDeleteState.DELETED
}

internal data class PersonListItem(val person: Person, val monogram: String, val daysUntilBirthday: Long?)

internal fun Person.daysUntilBirthday(today: LocalDate): Long? {
    val date = LocalDate.ofEpochDay(birthdayEpochDay ?: return null)
    val lunar = if (birthdayLunar) DayCalendar.lunar(date) else null
    return DayOccurrences.nextYearly(date, lunar, today).toEpochDay() - today.toEpochDay()
}

internal fun PersonRepository.observeProfiles(timeSource: DayTimeSource): Flow<List<PersonListItem>> =
    combine(observeAll(), timeSource.observe()) { profiles, environment ->
        val characters = BreakIterator.getCharacterInstance()
        profiles.map { person ->
            characters.setText(person.name)
            val monogram = person.name.take(characters.next().coerceAtLeast(0))
            PersonListItem(person, monogram, person.daysUntilBirthday(environment.today))
        }
    }.flowOn(Dispatchers.Default)

internal fun personListOrder(ascending: Boolean): Comparator<PersonListItem> {
    val byName = compareBy<PersonListItem, String>(String.CASE_INSENSITIVE_ORDER) { it.person.name }
    return compareByDescending<PersonListItem> { it.person.pinned }
        .then(if (ascending) byName else byName.reversed())
}

internal class PeopleViewModel(
    private val people: PersonRepository,
    timeSource: DayTimeSource,
    avatarStore: PersonAvatarStore,
) : PersonActionViewModel(people, avatarStore) {
    val pinAction = ItemPinAction(viewModelScope, people::setPinned)
    val profiles = people.observeProfiles(timeSource)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeProfile(id: Long): Flow<Person?> = people.observe(id)
}

internal abstract class PersonActionViewModel(
    private val people: PersonRepository,
    internal val avatarStore: PersonAvatarStore,
) : ViewModel() {
    private val _itemAction = MutableStateFlow(PersonActionState())
    val itemAction = _itemAction.asStateFlow()

    fun openAction(action: PersonItemAction, person: Person? = null) {
        if (_itemAction.value.action != null) return
        if (action != PersonItemAction.CREATE && person == null) return
        _itemAction.value = PersonActionState(action, person)
    }

    fun closeAction() {
        if (!_itemAction.value.busy) _itemAction.value = PersonActionState()
    }

    fun save(draft: PersonDraft) {
        val state = _itemAction.value
        if (state.busy || state.completed ||
            (state.action != PersonItemAction.CREATE && state.action != PersonItemAction.EDIT)) return
        _itemAction.value = state.copy(saveState = PersonSaveState.SAVING)
        viewModelScope.launch {
            val result = try {
                if (state.action == PersonItemAction.CREATE) people.create(draft)
                else check(people.update(checkNotNull(state.person).id, draft))
                PersonSaveState.SAVED
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                PersonSaveState.ERROR
            }
            _itemAction.value = state.copy(saveState = result)
        }
    }

    fun delete() {
        val state = _itemAction.value
        val person = state.person ?: return
        if (state.busy || state.completed || state.action != PersonItemAction.DELETE) return
        _itemAction.value = state.copy(deleteState = PersonDeleteState.DELETING)
        viewModelScope.launch {
            val result = try {
                check(people.delete(person.id))
                PersonDeleteState.DELETED
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                PersonDeleteState.ERROR
            }
            _itemAction.value = state.copy(deleteState = result)
        }
    }
}
