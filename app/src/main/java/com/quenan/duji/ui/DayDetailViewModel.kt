package com.quenan.duji.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayEvent
import com.quenan.duji.data.day.DayOccurrences
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.day.DayTimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class DayDetailState(
    val event: DayEvent? = null,
    val environment: DayEnvironment = DayEnvironment.current(),
    val occurrenceEpochDay: Long = 0,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

internal enum class DayDeleteState { IDLE, DELETING, DELETED, ERROR }

@OptIn(ExperimentalCoroutinesApi::class)
internal class DayDetailViewModel(
    private val id: Long,
    private val repository: DayRepository,
    timeSource: DayTimeSource,
) : ViewModel() {
    private val reload = MutableStateFlow(0)
    val state = reload.flatMapLatest {
        combine(repository.observe(id), timeSource.observe()) { event, environment ->
            DayDetailState(
                event = event,
                environment = environment,
                occurrenceEpochDay = event?.let {
                    DayOccurrences.next(it.draft, it.lunarDate, environment.today).toEpochDay()
                } ?: 0,
                loading = false,
            )
        }.catch { error ->
            if (error is CancellationException) throw error
            emit(DayDetailState(loading = false, failed = true))
        }
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), DayDetailState(),
    )
    private val _saveState = MutableStateFlow(DaySaveState.IDLE)
    val saveState = _saveState.asStateFlow()
    private val _deleteState = MutableStateFlow(DayDeleteState.IDLE)
    val deleteState = _deleteState.asStateFlow()

    fun retry() { reload.value++ }

    fun resetSaveState() {
        if (_saveState.value != DaySaveState.SAVING) _saveState.value = DaySaveState.IDLE
    }

    fun update(draft: DayDraft) = save { repository.update(id, draft) }

    fun updateColor(color: Int?) = save { repository.updateColor(id, color) }

    private fun save(write: suspend () -> Boolean) {
        if (_saveState.value == DaySaveState.SAVING || _saveState.value == DaySaveState.SAVED ||
            _deleteState.value == DayDeleteState.DELETING || _deleteState.value == DayDeleteState.DELETED) return
        _saveState.value = DaySaveState.SAVING
        viewModelScope.launch {
            try {
                check(write())
                _saveState.value = DaySaveState.SAVED
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _saveState.value = DaySaveState.ERROR
            }
        }
    }

    fun delete() {
        if (_saveState.value == DaySaveState.SAVING || _deleteState.value == DayDeleteState.DELETING ||
            _deleteState.value == DayDeleteState.DELETED) return
        _deleteState.value = DayDeleteState.DELETING
        viewModelScope.launch {
            try {
                check(repository.delete(id))
                _deleteState.value = DayDeleteState.DELETED
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _deleteState.value = DayDeleteState.ERROR
            }
        }
    }
}
