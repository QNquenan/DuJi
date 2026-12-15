package com.quenan.duji.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayEnvironment
import com.quenan.duji.data.day.DayEvent
import com.quenan.duji.data.day.DayOccurrences
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.day.DayTimeSource
import com.quenan.duji.data.files.DayBackgroundStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    private val backgrounds: DayBackgroundStore,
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
        viewModelScope, SharingStarted.Eagerly, DayDetailState(),
    )
    private val _saveState = MutableStateFlow(DaySaveState.IDLE)
    val saveState = _saveState.asStateFlow()
    private val _deleteState = MutableStateFlow(DayDeleteState.IDLE)
    val deleteState = _deleteState.asStateFlow()
    private var cachedBackground = DayBackground()
    val background = state.map { it.event?.backgroundPath }.distinctUntilChanged().mapLatest { path ->
        if (path == cachedBackground.path) cachedBackground else {
            val bitmap = try {
                path?.let { backgrounds.load(it) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
            DayBackground(path, bitmap).also { cachedBackground = it }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DayBackground(loading = true))
    private val _appearance = MutableStateFlow<DayAppearanceDraft?>(null)
    val appearance = _appearance.asStateFlow()

    fun openAppearance() {
        val event = state.value.event ?: return
        val image = background.value
        if (_appearance.value != null || image.loading || image.path != event.backgroundPath) return
        resetSaveState()
        _appearance.value = DayAppearanceDraft(event, image.bitmap)
    }

    fun closeAppearance() {
        _appearance.value = null
        resetSaveState()
    }

    fun pickBackground(uri: Uri) {
        val draft = _appearance.value ?: return
        if (draft.loading || draft.exiting || _saveState.value == DaySaveState.SAVING) return
        draft.loading = true
        draft.imageFailed = false
        viewModelScope.launch {
            try {
                val bitmap = backgrounds.decode(uri)
                if (_appearance.value === draft) draft.replaceImage(bitmap)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                draft.imageFailed = true
            } finally {
                draft.loading = false
            }
        }
    }

    fun applyAppearance() {
        val draft = _appearance.value ?: return
        if (draft.loading || draft.exiting || draft.adjusting) return
        val bitmap = draft.bitmap
        val color = draft.color
        val scale = draft.scale
        val offsetX = draft.offsetX
        val offsetY = draft.offsetY
        val brightness = draft.brightness
        val blur = draft.blur
        val blurRadius = draft.blurRadius
        val effects = draft.effects
        save {
            withContext(NonCancellable) {
                var newPath: String? = null
                var committed = false
                try {
                    val path = if (draft.imageChanged) bitmap?.let { backgrounds.save(it) }
                        .also { newPath = it } else draft.original.backgroundPath
                    check(repository.updateAppearance(id, color, path, scale, offsetX, offsetY, brightness, blur, blurRadius, effects))
                    committed = true
                    cachedBackground = DayBackground(path, bitmap)
                    if (draft.original.backgroundPath != path) {
                        draft.original.backgroundPath?.let { runCatching { backgrounds.delete(it) } }
                    }
                    true
                } finally {
                    if (!committed) newPath?.let { runCatching { backgrounds.delete(it) } }
                }
            }
        }
    }

    fun retry() { reload.value++ }

    fun resetSaveState() {
        if (_saveState.value != DaySaveState.SAVING) _saveState.value = DaySaveState.IDLE
    }

    fun update(draft: DayDraft) = save { repository.update(id, draft) }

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
                withContext(NonCancellable) {
                    val path = state.value.event?.backgroundPath
                    check(repository.delete(id))
                    path?.let { runCatching { backgrounds.delete(it) } }
                }
                _deleteState.value = DayDeleteState.DELETED
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _deleteState.value = DayDeleteState.ERROR
            }
        }
    }
}
