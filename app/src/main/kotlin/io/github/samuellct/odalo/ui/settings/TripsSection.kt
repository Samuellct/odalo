package io.github.samuellct.odalo.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.data.trip.PairedDevices
import io.github.samuellct.odalo.data.trip.TripPermission
import io.github.samuellct.odalo.domain.model.Settings
import io.github.samuellct.odalo.ui.components.ListRowMinHeight
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.format.FrenchNumbers
import io.github.samuellct.odalo.ui.trips.rememberTripPermissionStatus

/** The trip setting a dialog is open for. */
private enum class TripChoice { DEVICE, GRACE, DISTANCE, STILLNESS }

/**
 * Automatic trips: the permissions line, which opens the setup screen, the car's Bluetooth device, and
 * the three delays and distances of the recording, each picked among four values. The device list
 * needs the nearby devices permission: without it, the device line opens the setup screen too.
 */
@Composable
internal fun TripsSection(
    onOpenSetup: () -> Unit,
    viewModel: TripSettingsViewModel = hiltViewModel(),
) {
    val status by rememberTripPermissionStatus()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf<TripChoice?>(null) }
    SettingsSection(stringResource(R.string.settings_section_trips)) {
        val missing = status.missing.size
        val missingText = pluralStringResource(R.plurals.trip_permissions_missing, missing, missing)
        SettingsRow(
            label = stringResource(R.string.trip_permissions),
            value = if (missing == 0) stringResource(R.string.trip_permissions_all_granted) else null,
            status = if (missing == 0) null else missingText,
            statusColor = MaterialTheme.colorScheme.error,
            onClick = onOpenSetup,
        )
        settings?.let { current ->
            TripSettingRows(
                settings = current,
                onPick = { choice ->
                    val allowed = choice != TripChoice.DEVICE || TripPermission.NEARBY_DEVICES in status.granted
                    if (allowed) picking = choice else onOpenSetup()
                },
            )
            picking?.let { choice ->
                TripChoiceDialog(choice, current, viewModel, onClose = { picking = null })
            }
        }
    }
}

@Composable
private fun TripSettingRows(settings: Settings, onPick: (TripChoice) -> Unit) {
    // Read at each composition: the permission or the pairings may have changed meanwhile.
    val paired = PairedDevices.list(LocalContext.current)
    val chosen = settings.triggerDeviceAddress
    SettingsRow(
        label = stringResource(R.string.trip_device),
        value = chosen?.let { address -> paired.firstOrNull { it.address == address }?.name ?: address }
            ?: stringResource(R.string.trip_device_none),
        onClick = { onPick(TripChoice.DEVICE) },
    )
    SettingsRow(
        label = stringResource(R.string.trip_grace_delay),
        value = seconds(settings.graceDelaySeconds),
        onClick = { onPick(TripChoice.GRACE) },
    )
    SettingsRow(
        label = stringResource(R.string.trip_min_distance),
        value = metres(settings.minTripDistanceM),
        onClick = { onPick(TripChoice.DISTANCE) },
    )
    SettingsRow(
        label = stringResource(R.string.trip_stillness_timeout),
        value = stringResource(R.string.unit_minutes, settings.stillnessTimeoutMinutes),
        onClick = { onPick(TripChoice.STILLNESS) },
    )
}

@Composable
private fun TripChoiceDialog(
    choice: TripChoice,
    settings: Settings,
    viewModel: TripSettingsViewModel,
    onClose: () -> Unit,
) {
    when (choice) {
        TripChoice.DEVICE -> ChoiceDialog(
            title = stringResource(R.string.trip_device),
            options = PairedDevices.list(LocalContext.current).map { it.address to it.name } +
                (null to stringResource(R.string.trip_device_none)),
            chosen = settings.triggerDeviceAddress,
            onChoose = viewModel::chooseDevice,
            onClose = onClose,
        )
        TripChoice.GRACE -> ChoiceDialog(
            title = stringResource(R.string.trip_grace_delay),
            options = GRACE_DELAYS_S.map { it to seconds(it) },
            chosen = settings.graceDelaySeconds,
            onChoose = viewModel::chooseGraceDelay,
            onClose = onClose,
        )
        TripChoice.DISTANCE -> ChoiceDialog(
            title = stringResource(R.string.trip_min_distance),
            options = MIN_DISTANCES_M.map { it to metres(it) },
            chosen = settings.minTripDistanceM,
            onChoose = viewModel::chooseMinDistance,
            onClose = onClose,
        )
        TripChoice.STILLNESS -> ChoiceDialog(
            title = stringResource(R.string.trip_stillness_timeout),
            options = STILLNESS_TIMEOUTS_MIN.map { it to stringResource(R.string.unit_minutes, it) },
            chosen = settings.stillnessTimeoutMinutes,
            onChoose = viewModel::chooseStillnessTimeout,
            onClose = onClose,
        )
    }
}

/** 30 s, 60 s, then whole minutes from 2 min. */
@Composable
private fun seconds(value: Int): String =
    if (value >= 2 * SECONDS_PER_MINUTE && value % SECONDS_PER_MINUTE == 0) {
        stringResource(R.string.unit_minutes, value / SECONDS_PER_MINUTE)
    } else {
        stringResource(R.string.unit_seconds, value)
    }

/** 1 000 m, with the French thousands separator. */
@Composable
private fun metres(value: Int): String = stringResource(R.string.unit_metres, FrenchNumbers.km(value))

/** A list of radio lines; choosing one saves it and closes. */
@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    chosen: T,
    onChoose: (T) -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(
                Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { (value, label) ->
                    ChoiceRow(label, selected = value == chosen) {
                        onChoose(value)
                        onClose()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ListRowMinHeight)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(SpaceMd))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

private const val SECONDS_PER_MINUTE = 60
private val GRACE_DELAYS_S = listOf(30, 60, 120, 300)
private val MIN_DISTANCES_M = listOf(200, 500, 1_000, 2_000)
private val STILLNESS_TIMEOUTS_MIN = listOf(5, 10, 15, 30)
