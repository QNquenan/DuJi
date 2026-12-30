package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayEvent
import com.quenan.duji.data.day.DayListItem
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.day.DaySort
import com.quenan.duji.data.day.DaySortDirection
import com.quenan.duji.data.day.DaySortField
import com.quenan.duji.data.day.DayTimeSource
import com.quenan.duji.data.files.DayBackgroundStore
import com.quenan.duji.data.settings.SettingsRepository
import com.quenan.duji.data.settings.DayViewMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class DaySaveState { IDLE, SAVING, SAVED, ERROR }
internal enum class DayItemAction { EDIT, DELETE }

internal data class SortedDay(val item: DayListItem, val sort: DaySort)

internal data class DayItemActionState(
    val action: DayItemAction? = null,
    val event: DayEvent? = null,
    val loading: Boolean = false,
    val loadFailed: Boolean = false,
    val saveState: DaySaveState = DaySaveState.IDLE,
    val deleteState: DayDeleteState = DayDeleteState.IDLE,
) {
    val busy: Boolean get() = loading || saveState == DaySaveState.SAVING || deleteState == DayDeleteState.DELETING
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class DayViewModel(
    private val repository: DayRepository,
    timeSource: DayTimeSource,
    private val settings: SettingsRepository,
    private val backgrounds: DayBackgroundStore,
) : ViewModel() {
    val pinAction = ItemPinAction(viewModelScope, repository::setPinned)
    val sort = settings.settings.map { it.daySort }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, DaySort())
    val viewMode = settings.settings.map { it.dayViewMode }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, DayViewMode.LIST)
    val days = sort.flatMapLatest { observeSortedDays(it) }.cachedIn(viewModelScope)
    private val searchQuery = MutableStateFlow<String?>(null)

    val searchDays = combine(searchQuery, sort) { query, sort -> query to sort }.flatMapLatest { (query, sort) ->
        if (query == null) flowOf(PagingData.empty<SortedDay>()) else observeSortedDays(sort, query)
    }.cachedIn(viewModelScope)
    private val _environment = MutableStateFlow(DayEnvironment.current())
    val environment = _environment.asStateFlow()
    private val _saveState = MutableStateFlow(DaySaveState.IDLE)
    val saveState = _saveState.asStateFlow()
    private val _scheduleError = MutableStateFlow(false)
    val scheduleError = _scheduleError.asStateFlow()
    private val _itemAction = MutableStateFlow(DayItemActionState())
    val itemAction = _itemAction.asStateFlow()

    init {
        viewModelScope.launch {
            timeSource.observe().collect { refresh(it) }
        }
    }

    fun refresh() {
        viewModelScope.launch { refresh(DayEnvironment.current()) }
    }

    fun search(query: String?) {
        searchQuery.value = query?.trim()
    }

    private fun observeSortedDays(sort: DaySort, query: String = "") =
        repository.observeDays(query, sort).map { page -> page.map { SortedDay(it, sort) } }

    fun setSortField(field: DaySortField) {
        viewModelScope.launch { settings.setDaySortField(field) }
    }

    fun setSortDirection(direction: DaySortDirection) {
        viewModelScope.launch { settings.setDaySortDirection(direction) }
    }

    fun setViewMode(mode: DayViewMode) {
        viewModelScope.launch { settings.setDayViewMode(mode) }
    }

    fun openItemAction(id: Long, action: DayItemAction) {
        if (_itemAction.value.action != null) return
        _itemAction.value = DayItemActionState(action = action, loading = true)
        viewModelScope.launch {
            try {
                val event = checkNotNull(repository.get(id))
                _itemAction.value = DayItemActionState(action = action, event = event)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _itemAction.value = DayItemActionState(action = action, loadFailed = true)
            }
        }
    }

    fun closeItemAction() {
        if (!_itemAction.value.busy) _itemAction.value = DayItemActionState()
    }

    fun updateItem(draft: DayDraft) {
        val state = _itemAction.value
        val event = state.event ?: return
        if (state.busy || state.action != DayItemAction.EDIT || state.saveState == DaySaveState.SAVED) return
        _itemAction.value = state.copy(saveState = DaySaveState.SAVING)
        viewModelScope.launch {
            try {
                check(repository.update(event.id, draft))
                _itemAction.value = state.copy(saveState = DaySaveState.SAVED)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _itemAction.value = state.copy(saveState = DaySaveState.ERROR)
            }
        }
    }

    fun deleteItem() {
        val state = _itemAction.value
        val event = state.event ?: return
        if (state.busy || state.action != DayItemAction.DELETE || state.deleteState == DayDeleteState.DELETED) return
        _itemAction.value = state.copy(deleteState = DayDeleteState.DELETING)
        viewModelScope.launch {
            try {
                withContext(NonCancellable) {
                    check(repository.delete(event.id))
                    event.backgroundPath?.let { runCatching { backgrounds.delete(it) } }
                }
                _itemAction.value = state.copy(deleteState = DayDeleteState.DELETED)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _itemAction.value = state.copy(deleteState = DayDeleteState.ERROR)
            }
        }
    }

    private suspend fun refresh(environment: DayEnvironment) {
        _environment.value = environment
        try {
            repository.refreshOccurrences(environment.today)
            _scheduleError.value = false
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _scheduleError.value = true
        }
    }

    fun create(draft: DayDraft) {
        if (_saveState.value == DaySaveState.SAVING || _saveState.value == DaySaveState.SAVED) return
        _saveState.value = DaySaveState.SAVING
        viewModelScope.launch {
            try {
                repository.create(draft)
                _saveState.value = DaySaveState.SAVED
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _saveState.value = DaySaveState.ERROR
            }
        }
    }

    fun resetSaveState() {
        if (_saveState.value != DaySaveState.SAVING) _saveState.value = DaySaveState.IDLE
    }
}
