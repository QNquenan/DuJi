package com.quenan.duji.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quenan.duji.R
import com.quenan.duji.data.backup.BackupFormat
import com.quenan.duji.data.backup.BackupPreview
import com.quenan.duji.data.backup.BackupRepository
import com.quenan.duji.data.backup.BackupSummary
import com.quenan.duji.data.backup.BackupTooLarge
import com.quenan.duji.data.backup.ImportResult
import com.quenan.duji.data.backup.InvalidBackup
import com.quenan.duji.data.backup.NoLegacyRecords
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal sealed interface TransferState {
    data object Idle : TransferState
    data object Reading : TransferState
    data object Importing : TransferState
    data object Exporting : TransferState
    class Preview(val backup: BackupPreview) : TransferState {
        val decision = CompletableDeferred<Boolean>()
    }
}

internal data class LocalBackupState(val summary: BackupSummary? = null, val failed: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
internal class ImportExportViewModel(private val repository: BackupRepository) : ViewModel() {
    private val refresh = MutableStateFlow(0)
    val local = refresh.flatMapLatest {
        repository.summary.map { LocalBackupState(it) }.catch { emit(LocalBackupState(failed = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalBackupState())
    private val transfer = MutableStateFlow<TransferState>(TransferState.Idle)
    val state = transfer.asStateFlow()
    private val feedback = Channel<Int>(Channel.BUFFERED)
    val messages = feedback.receiveAsFlow()

    fun retry() {
        refresh.value++
    }

    fun export(uri: Uri, format: BackupFormat) = runTransfer(TransferState.Exporting) {
        repository.export(uri, format)
        R.string.backup_exported
    }

    fun read(uri: Uri, format: BackupFormat) = runTransfer(TransferState.Reading) {
        val result = repository.importBackup(uri, format) { backup ->
            val preview = TransferState.Preview(backup)
            transfer.value = preview
            preview.decision.await().also { if (it) transfer.value = TransferState.Importing }
        }
        when (result) {
            ImportResult.IMPORTED -> R.string.backup_imported
            ImportResult.UNCHANGED -> R.string.backup_unchanged
            ImportResult.FOCUS_FAILED -> R.string.backup_focus_failed
            null -> null
        }
    }

    private fun runTransfer(initial: TransferState, operation: suspend () -> Int?) {
        if (!transfer.compareAndSet(TransferState.Idle, initial)) return
        viewModelScope.launch {
            val message = try {
                operation()
            } catch (error: CancellationException) {
                throw error
            } catch (_: BackupTooLarge) {
                R.string.backup_too_large
            } catch (_: NoLegacyRecords) {
                R.string.backup_legacy_empty
            } catch (_: InvalidBackup) {
                R.string.backup_invalid
            } catch (_: Exception) {
                when (transfer.value) {
                    TransferState.Exporting -> R.string.backup_export_failed
                    TransferState.Reading -> R.string.backup_read_failed
                    else -> R.string.backup_import_failed
                }
            } finally {
                transfer.value = TransferState.Idle
            }
            if (message != null) feedback.send(message)
        }
    }
}
