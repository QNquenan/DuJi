package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.data.people.Person
import com.quenan.duji.data.people.PersonDraft
import com.quenan.duji.data.people.PersonRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

internal class PeopleViewModel(private val people: PersonRepository) : PersonActionViewModel(people) {
    val profiles: StateFlow<List<Person>> = people.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun observeProfile(id: Long): Flow<Person?> = people.observe(id)
}

internal abstract class PersonActionViewModel(private val people: PersonRepository) : ViewModel() {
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
