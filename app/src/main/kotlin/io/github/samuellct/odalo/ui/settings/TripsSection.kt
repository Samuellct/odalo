package io.github.samuellct.odalo.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.trips.rememberTripPermissionStatus

/** Automatic trips: the permissions line, which opens the setup screen. */
@Composable
internal fun TripsSection(onOpenSetup: () -> Unit) {
    val status by rememberTripPermissionStatus()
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
    }
}
