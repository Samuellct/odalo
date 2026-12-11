package io.github.samuellct.odalo.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.components.BackTopBar
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.RowMinHeight
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SectionLabel
import io.github.samuellct.odalo.ui.components.SpaceLg
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm

/** Settings, one titled section per topic. The sections are filled as their features arrive. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val messageText = viewModel.message?.let { stringResource(it.textRes()) }
    LaunchedEffect(viewModel.message) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            viewModel.messageShown()
        }
    }
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ZIP_MIME)) { uri ->
        uri?.let(viewModel::backup)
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
            SettingsSection(stringResource(R.string.settings_section_backup)) {
                SettingsRow(
                    label = stringResource(R.string.action_backup_now),
                    enabled = !viewModel.busy,
                    onClick = { saveBackup.launch(viewModel.suggestedBackupName()) },
                )
            }
            SettingsSection(stringResource(R.string.settings_section_period))
            SettingsSection(stringResource(R.string.settings_section_trips))
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit = {},
) {
    SectionLabel(title)
    Spacer(Modifier.height(SpaceSm))
    content()
    Spacer(Modifier.height(SpaceMd))
    Hairline()
    Spacer(Modifier.height(SpaceLg))
}

/** A tappable settings line: its label, and under it the current value or state when there is one. */
@Composable
private fun SettingsRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
) {
    val alpha = if (enabled) 1f else DISABLED_ALPHA
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = alpha),
        )
        value?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = valueColor.copy(alpha = alpha))
        }
    }
}

private fun SettingsMessage.textRes(): Int = when (this) {
    SettingsMessage.BACKUP_DONE -> R.string.message_backup_done
    SettingsMessage.BACKUP_FAILED -> R.string.message_backup_failed
}

private const val ZIP_MIME = "application/zip"
private const val DISABLED_ALPHA = 0.38f
