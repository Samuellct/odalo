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
import io.github.samuellct.odalo.data.trip.PairedDevice
import io.github.samuellct.odalo.data.trip.PairedDevices
import io.github.samuellct.odalo.data.trip.TripPermission
import io.github.samuellct.odalo.ui.components.ListRowMinHeight
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.trips.rememberTripPermissionStatus

/**
 * Automatic trips: the permissions line, which opens the setup screen, and the car's Bluetooth device.
 * The device list needs the nearby devices permission: without it, the device line opens the setup
 * screen too.
 */
@Composable
internal fun TripsSection(
    onOpenSetup: () -> Unit,
    viewModel: TripSettingsViewModel = hiltViewModel(),
) {
    val status by rememberTripPermissionStatus()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }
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
            // Read at each composition: the permission or the pairings may have changed meanwhile.
            val paired = PairedDevices.list(context)
            val chosen = current.triggerDeviceAddress
            SettingsRow(
                label = stringResource(R.string.trip_device),
                value = chosen?.let { address -> paired.firstOrNull { it.address == address }?.name ?: address }
                    ?: stringResource(R.string.trip_device_none),
                onClick = {
                    if (TripPermission.NEARBY_DEVICES in status.granted) picking = true else onOpenSetup()
                },
            )
            if (picking) {
                DeviceDialog(
                    devices = paired,
                    chosen = chosen,
                    onChoose = {
                        viewModel.chooseDevice(it)
                        picking = false
                    },
                    onDismiss = { picking = false },
                )
            }
        }
    }
}

/** The paired devices, plus "none" to stop automatic trips. Choosing a line saves it and closes. */
@Composable
private fun DeviceDialog(
    devices: List<PairedDevice>,
    chosen: String?,
    onChoose: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.trip_device)) },
        text = {
            Column(
                Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState()),
            ) {
                devices.forEach { device ->
                    DeviceRow(device.name, selected = device.address == chosen) { onChoose(device.address) }
                }
                DeviceRow(stringResource(R.string.trip_device_none), selected = chosen == null) { onChoose(null) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun DeviceRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ListRowMinHeight)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(SpaceMd))
        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
