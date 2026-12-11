package io.github.samuellct.odalo.ui.settings

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.data.backup.AutoBackup
import io.github.samuellct.odalo.data.backup.AutoBackupStatus
import io.github.samuellct.odalo.data.backup.BackupManager
import io.github.samuellct.odalo.data.backup.BackupManifest
import io.github.samuellct.odalo.data.backup.InvalidBackupException
import io.github.samuellct.odalo.data.backup.NewerBackupException
import io.github.samuellct.odalo.data.export.CsvExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Outcome of an action, shown once in a snackbar. */
enum class SettingsMessage {
    BACKUP_DONE,
    BACKUP_FAILED,
    RESTORE_INVALID,
    RESTORE_NEWER,
    RESTORE_FAILED,
    AUTO_BACKUP_FAILED,
    EXPORT_DONE,
    EXPORT_FAILED,
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val backupManager: BackupManager,
    private val autoBackup: AutoBackup,
    private val csvExporter: CsvExporter,
    private val clock: Clock,
) : ViewModel() {
    /** Null until first read. */
    val autoBackupStatus: StateFlow<AutoBackupStatus?> =
        autoBackup.status.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** True while a backup, restore or export runs; the actions are disabled meanwhile. */
    var busy by mutableStateOf(false)
        private set

    /** True while the CSV export runs, so its own section shows the progress. */
    var exporting by mutableStateOf(false)
        private set

    var message by mutableStateOf<SettingsMessage?>(null)
        private set

    /** A checked backup waiting for the user to confirm that it replaces the current data. */
    var restoreCandidate by mutableStateOf<BackupManifest?>(null)
        private set

    /** File name offered by the system "save as" screen. */
    fun suggestedBackupName(): String = "odalo-${LocalDate.now(clock)}.zip"

    fun backup(uri: Uri) = run(failure = { SettingsMessage.BACKUP_FAILED }) {
        backupManager.backupTo(uri)
        message = SettingsMessage.BACKUP_DONE
    }

    fun prepareRestore(uri: Uri) = run(failure = ::restoreFailure) {
        restoreCandidate = backupManager.prepareRestore(uri)
    }

    /** Confirms the restore, then calls [restart]: the data is swapped when the app starts again. */
    fun confirmRestore(restart: () -> Unit) = run(failure = { SettingsMessage.RESTORE_FAILED }) {
        restoreCandidate = null
        backupManager.confirmRestore()
        restart()
    }

    fun enableAutoBackup(folder: Uri) = run(failure = { SettingsMessage.AUTO_BACKUP_FAILED }) {
        autoBackup.enable(folder)
    }

    fun disableAutoBackup() = run(failure = { SettingsMessage.AUTO_BACKUP_FAILED }) {
        autoBackup.disable()
    }

    fun exportCsv(folder: Uri) = run(failure = { SettingsMessage.EXPORT_FAILED }) {
        exporting = true
        try {
            csvExporter.exportTo(folder)
            message = SettingsMessage.EXPORT_DONE
        } finally {
            exporting = false
        }
    }

    fun cancelRestore() {
        restoreCandidate = null
        viewModelScope.launch { backupManager.discardRestore() }
    }

    fun messageShown() {
        message = null
    }

    private fun run(
        failure: (Exception) -> SettingsMessage,
        action: suspend () -> Unit,
    ) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Log.w(TAG, "settings action failed", e)
                message = failure(e)
            } finally {
                busy = false
            }
        }
    }

    private companion object {
        const val TAG = "Odalo"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun restoreFailure(e: Exception): SettingsMessage = when (e) {
    is NewerBackupException -> SettingsMessage.RESTORE_NEWER
    is InvalidBackupException -> SettingsMessage.RESTORE_INVALID
    else -> SettingsMessage.RESTORE_FAILED
}
