package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.day.DayTimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal enum class DaySaveState { IDLE, SAVING, SAVED, ERROR }

internal class DayViewModel(
    private val repository: DayRepository,
    timeSource: DayTimeSource,
) : ViewModel() {
    val days = repository.observeDays().cachedIn(viewModelScope)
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
