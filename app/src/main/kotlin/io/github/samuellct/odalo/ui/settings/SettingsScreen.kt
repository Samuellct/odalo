package io.github.samuellct.odalo.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.data.backup.AutoBackupFailure
import io.github.samuellct.odalo.data.backup.AutoBackupStatus
import io.github.samuellct.odalo.ui.components.BackTopBar
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.ListRowMinHeight
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SectionLabel
import io.github.samuellct.odalo.ui.components.SpaceLg
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.components.SpaceXs
import io.github.samuellct.odalo.ui.format.FrenchFormat
import java.time.Instant
import java.time.ZoneId

/** Settings, one titled section per topic. The sections are filled as their features arrive. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    SettingsMessages(viewModel, snackbar)
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ZIP_MIME)) { uri ->
        uri?.let(viewModel::backup)
    }
    val restore = rememberRestoreFlow(viewModel)
    val pickFolder = rememberAutoBackupFolderPicker(viewModel)
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(viewModel::exportCsv)
    }

    Scaffold(
        topBar = { BackTopBar(title = stringResource(R.string.title_settings), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin),
        ) {
            Spacer(Modifier.height(SpaceLg))
            BackupSection(
                viewModel = viewModel,
                onBackup = { saveBackup.launch(viewModel.suggestedBackupName()) },
                onRestore = restore,
                onPickFolder = pickFolder,
            )
            SettingsSection(stringResource(R.string.settings_section_export), busy = viewModel.exporting) {
                SettingsRow(
                    label = stringResource(R.string.action_export_csv),
                    enabled = !viewModel.busy,
                    onClick = { exportCsv.launch(null) },
                )
            }
            SettingsSection(stringResource(R.string.settings_section_period))
            SettingsSection(stringResource(R.string.settings_section_trips))
        }
    }
}

/** Manual backup, restore and the weekly backup switch. */
@Composable
private fun BackupSection(
    viewModel: SettingsViewModel,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onPickFolder: () -> Unit,
) {
    val autoBackup by viewModel.autoBackupStatus.collectAsStateWithLifecycle()
    SettingsSection(
        stringResource(R.string.settings_section_backup),
        busy = viewModel.busy && !viewModel.exporting,
    ) {
        SettingsRow(
            label = stringResource(R.string.action_backup_now),
            enabled = !viewModel.busy,
            onClick = onBackup,
        )
        SettingsRow(
            label = stringResource(R.string.action_restore),
            enabled = !viewModel.busy,
            onClick = onRestore,
        )
        autoBackup?.let { status ->
            AutoBackupRow(
                status = status,
                enabled = !viewModel.busy,
                onPickFolder = onPickFolder,
                onStop = viewModel::disableAutoBackup,
            )
        }
    }
}

/**
 * Opens the folder picker; the chosen folder gets the weekly backup. The notification permission is
 * asked then, since a failed backup is reported only by a notification.
 */
@Composable
private fun rememberAutoBackupFolderPicker(viewModel: SettingsViewModel): () -> Unit {
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            viewModel.enableAutoBackup(uri)
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    return { pickFolder.launch(null) }
}

/**
 * The weekly backup: its folder and last result, with a switch. Turning it on picks the folder,
 * turning it off stops it; tapping the line while it is on picks another folder.
 */
@Composable
private fun AutoBackupRow(
    status: AutoBackupStatus,
    enabled: Boolean,
    onPickFolder: () -> Unit,
    onStop: () -> Unit,
) {
    val result = when {
        status.folderName == null -> null
        status.failure != null -> autoBackupFailureText(status.failure, status.failedAt)
        status.lastSuccess != null -> stringResource(R.string.auto_backup_last, dateTime(status.lastSuccess))
        else -> null
    }
    SettingsRow(
        label = stringResource(R.string.auto_backup),
        value = status.folderName?.let { stringResource(R.string.auto_backup_folder, it) }
            ?: stringResource(R.string.auto_backup_off),
        status = result,
        statusColor = if (status.failure != null) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        enabled = enabled,
        onClick = onPickFolder,
        trailing = {
            Switch(
                checked = status.folderName != null,
                onCheckedChange = { on -> if (on) onPickFolder() else onStop() },
                enabled = enabled,
            )
        },
    )
}

@Composable
private fun autoBackupFailureText(
    failure: AutoBackupFailure,
    at: Instant?,
): String = when {
    at == null -> stringResource(R.string.auto_backup_unreachable)
    failure == AutoBackupFailure.FOLDER -> stringResource(R.string.auto_backup_failed_folder, dateTime(at))
    else -> stringResource(R.string.auto_backup_failed_write, dateTime(at))
}

/** 11/12/2026 15:33, in the phone's time zone. */
private fun dateTime(instant: Instant): String {
    val local = instant.atZone(ZoneId.systemDefault())
    return FrenchFormat.date(local.toLocalDate()) + " " + FrenchFormat.time(local.toLocalTime())
}

/** A titled group of lines. While [busy], a thin progress bar runs under the title. */
@Composable
private fun SettingsSection(
    title: String,
    busy: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    SectionLabel(title)
    Spacer(Modifier.height(SpaceXs))
    // The bar's height is always kept, so the lines do not move when it appears.
    Box(
        Modifier
            .fillMaxWidth()
            .height(SpaceXs),
    ) {
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    content()
    Spacer(Modifier.height(SpaceMd))
    Hairline()
    Spacer(Modifier.height(SpaceLg))
}

/**
 * A tappable settings line: its label, under it the current value or state when there is one, and an
 * optional control at the end.
 */
@Composable
private fun SettingsRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    status: String? = null,
    statusColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val alpha = if (enabled) 1f else DISABLED_ALPHA
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ListRowMinHeight)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = SpaceSm),
    ) {
        SettingsRowText(label, value, status, statusColor, alpha, Modifier.weight(1f))
        trailing?.let {
            Spacer(Modifier.width(SpaceMd))
            it()
        }
    }
}

@Composable
private fun SettingsRowText(
    label: String,
    value: String?,
    status: String?,
    statusColor: Color,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.Center, modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = alpha),
        )
        value?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
            )
        }
        status?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = statusColor.copy(alpha = alpha))
        }
    }
}

private const val DISABLED_ALPHA = 0.38f
