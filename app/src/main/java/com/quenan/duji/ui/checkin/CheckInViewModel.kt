package com.quenan.duji.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.R
import com.quenan.duji.data.checkin.CheckInHistory
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.data.checkin.CheckInRepository
import com.quenan.duji.data.day.DayTimeSource
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class CheckInState(
    val items: List<CheckInItem>,
    val selectedIndex: Int,
    val today: LocalDate,
    val history: CheckInHistory = CheckInHistory(),
    val failed: Boolean = false,
) {
    val selected get() = items.getOrNull(selectedIndex)
    val checkedToday get() = today.toEpochDay() in history.days
}

internal enum class CheckInAction { CREATE, EDIT, DELETE }

internal data class CheckInDialogState(
    val action: CheckInAction,
    val item: CheckInItem?,
    val saving: Boolean = false,
    val completed: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class CheckInViewModel(
    private val repository: CheckInRepository,
    timeSource: DayTimeSource,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val selectedId = savedState.getMutableStateFlow<Long?>("checkInItemId", null)
    private val reload = MutableStateFlow(0)
    private val _dialog = MutableStateFlow<CheckInDialogState?>(null)
    val dialog = _dialog.asStateFlow()
    private val pinAction = ItemPinAction(viewModelScope, repository::setPinned)
    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = merge(_messages.receiveAsFlow(), pinAction.messages)
    private var recording = false

    val state = reload.flatMapLatest {
        combine(repository.observeItems(), selectedId, timeSource.observe()) { items, id, environment ->
            val index = items.indexOfFirst { it.id == id }.coerceAtLeast(0)
            CheckInState(items, index, environment.today)
        }.flatMapLatest { page ->
            val item = page.selected
            if (item == null) flowOf(page)
            else repository.observeHistory(item.id, page.today).map { page.copy(history = it) }
        }.catch {
            emit(CheckInState(emptyList(), 0, LocalDate.now(), failed = true))
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun retry() {
        reload.value++
    }

    fun select(id: Long) {
        selectedId.value = id
    }

    fun setPinned(id: Long, pinned: Boolean) {
        val current = state.value?.selected ?: return
        select(current.id)
        pinAction.setPinned(id, pinned)
    }

    fun reorder(items: List<CheckInItem>) {
        val current = state.value?.selected ?: return
        select(current.id)
        viewModelScope.launch(Dispatchers.Default) {
            try {
                repository.reorder(items)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                retry()
            }
        }
    }

    fun openDialog(action: CheckInAction, item: CheckInItem? = null) {
        if (_dialog.value != null || (action != CheckInAction.CREATE && item == null)) return
        _dialog.value = CheckInDialogState(action, item)
    }

    fun closeDialog() {
        if (_dialog.value?.saving != true) _dialog.value = null
    }

    fun submit(name: String = "") {
        val current = _dialog.value ?: return
        if (current.saving || current.completed) return
        _dialog.value = current.copy(saving = true)
        viewModelScope.launch {
            try {
                when (current.action) {
                    CheckInAction.CREATE -> select(repository.create(name))
                    CheckInAction.EDIT -> repository.rename(requireNotNull(current.item).id, name)
                    CheckInAction.DELETE -> repository.delete(requireNotNull(current.item).id)
                }
                _dialog.value = current.copy(completed = true)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _dialog.value = current
                _messages.send(if (current.action == CheckInAction.DELETE) R.string.day_delete_failed else R.string.day_save_failed)
            }
        }
    }

    fun checkIn(id: Long) {
        if (recording || _dialog.value != null) return
        recording = true
        viewModelScope.launch {
            try {
                _messages.send(if (repository.checkIn(id)) R.string.check_in_success else R.string.check_in_done)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _messages.send(R.string.check_in_failed)
            } finally {
                recording = false
            }
        }
    }
}
