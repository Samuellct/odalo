package io.github.samuellct.odalo.ui.settings

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.data.backup.BackupManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Outcome of an action, shown once in a snackbar. */
enum class SettingsMessage {
    BACKUP_DONE,
    BACKUP_FAILED,
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val backupManager: BackupManager,
    private val clock: Clock,
) : ViewModel() {
    /** True while a backup, restore or export runs; the actions are disabled meanwhile. */
    var busy by mutableStateOf(false)
        private set

    var message by mutableStateOf<SettingsMessage?>(null)
        private set

    /** File name offered by the system "save as" screen. */
    fun suggestedBackupName(): String = "odalo-${LocalDate.now(clock)}.zip"

    fun backup(uri: Uri) = run(SettingsMessage.BACKUP_DONE, SettingsMessage.BACKUP_FAILED) {
        backupManager.backupTo(uri)
    }

    fun messageShown() {
        message = null
    }

    private fun run(
        success: SettingsMessage,
        failure: SettingsMessage,
        action: suspend () -> Unit,
    ) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            message = try {
                action()
                success
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Log.w(TAG, "settings action failed", e)
                failure
            } finally {
                busy = false
            }
        }
    }

    private companion object {
        const val TAG = "Odalo"
    }
}
