package io.github.samuellct.odalo.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.data.backup.BackupManifest
import io.github.samuellct.odalo.data.backup.PendingRestore
import io.github.samuellct.odalo.ui.format.FrenchFormat
import io.github.samuellct.odalo.ui.restartApp
import java.time.ZoneId

/**
 * The restore path, shared by the settings and the first-launch screen: pick a file, check it,
 * confirm, restart on the restored data. Returns the action that opens the file picker.
 */
@Composable
fun rememberRestoreFlow(viewModel: SettingsViewModel): () -> Unit {
    val context = LocalContext.current
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::prepareRestore)
    }
    viewModel.restoreCandidate?.let { manifest ->
        RestoreDialog(
            manifest = manifest,
            onConfirm = { viewModel.confirmRestore { restartApp(context) } },
            onDismiss = viewModel::cancelRestore,
        )
    }
    return { openBackup.launch(BACKUP_MIME_TYPES) }
}

/** Shows each outcome message of [viewModel] once in [snackbar]. */
@Composable
fun SettingsMessages(
    viewModel: SettingsViewModel,
    snackbar: SnackbarHostState,
) {
    val text = viewModel.message?.let { stringResource(it.textRes()) }
    LaunchedEffect(viewModel.message) {
        if (text != null) {
            snackbar.showSnackbar(text)
            viewModel.messageShown()
        }
    }
}

/** Reports, once, the restore that ran when the app started; on the first screen shown after it. */
@Composable
fun RestoreResultMessage(snackbar: SnackbarHostState) {
    val restored = stringResource(R.string.message_restore_done)
    val failed = stringResource(R.string.message_restore_failed)
    LaunchedEffect(Unit) {
        val result = PendingRestore.lastResult ?: return@LaunchedEffect
        PendingRestore.lastResult = null
        snackbar.showSnackbar(if (result == PendingRestore.Result.RESTORED) restored else failed)
    }
}

/** Asks before a checked backup replaces the data; shows when the backup was made. */
@Composable
private fun RestoreDialog(
    manifest: BackupManifest,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val made = manifest.createdAt.atZoneSameInstant(ZoneId.systemDefault())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_restore_title)) },
        text = {
            Text(
                stringResource(
                    R.string.dialog_restore_text,
                    FrenchFormat.date(made.toLocalDate()),
                    FrenchFormat.time(made.toLocalTime()),
                ),
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_replace)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private fun SettingsMessage.textRes(): Int = when (this) {
    SettingsMessage.BACKUP_DONE -> R.string.message_backup_done
    SettingsMessage.BACKUP_FAILED -> R.string.message_backup_failed
    SettingsMessage.RESTORE_INVALID -> R.string.message_restore_invalid
    SettingsMessage.RESTORE_NEWER -> R.string.message_restore_newer
    SettingsMessage.RESTORE_FAILED -> R.string.message_restore_failed
    SettingsMessage.AUTO_BACKUP_FAILED -> R.string.message_auto_backup_failed
    SettingsMessage.EXPORT_DONE -> R.string.message_export_done
    SettingsMessage.EXPORT_FAILED -> R.string.message_export_failed
}

const val ZIP_MIME = "application/zip"

/** File managers label ZIP files differently; the content is checked anyway. */
private val BACKUP_MIME_TYPES = arrayOf(ZIP_MIME, "application/x-zip-compressed", "application/octet-stream")
