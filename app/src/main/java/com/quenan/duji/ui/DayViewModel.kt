package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayListItem
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.day.DaySort
import com.quenan.duji.data.day.DaySortDirection
import com.quenan.duji.data.day.DaySortField
import com.quenan.duji.data.day.DayTimeSource
import com.quenan.duji.data.settings.SettingsRepository
import com.quenan.duji.data.settings.DayViewMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

internal enum class DaySaveState { IDLE, SAVING, SAVED, ERROR }

@OptIn(ExperimentalCoroutinesApi::class)
internal class DayViewModel(
    private val repository: DayRepository,
    timeSource: DayTimeSource,
    private val settings: SettingsRepository,
) : ViewModel() {
    val sort = settings.settings.map { it.daySort }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, DaySort())
    val viewMode = settings.settings.map { it.dayViewMode }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, DayViewMode.LIST)
    val days = sort.flatMapLatest { repository.observeDays(sort = it) }.cachedIn(viewModelScope)
    private val searchQuery = MutableStateFlow<String?>(null)

    val searchDays = combine(searchQuery, sort) { query, sort -> query to sort }.flatMapLatest { (query, sort) ->
        if (query == null) flowOf(PagingData.empty<DayListItem>()) else repository.observeDays(query, sort)
    }.cachedIn(viewModelScope)
    private val _environment = MutableStateFlow(DayEnvironment.current())
    val environment = _environment.asStateFlow()
    private val _saveState = MutableStateFlow(DaySaveState.IDLE)
    val saveState = _saveState.asStateFlow()
    private val _scheduleError = MutableStateFlow(false)
    val scheduleError = _scheduleError.asStateFlow()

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

    fun setSortField(field: DaySortField) {
        viewModelScope.launch { settings.setDaySortField(field) }
    }

    fun setSortDirection(direction: DaySortDirection) {
        viewModelScope.launch { settings.setDaySortDirection(direction) }
    }

    fun setViewMode(mode: DayViewMode) {
        viewModelScope.launch { settings.setDayViewMode(mode) }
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
