package io.github.samuellct.odalo.ui.trips

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.ListRowMinHeight
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm

/** The Trips tab. Until the trip list exists, it only says when trips cannot be recorded. */
@Composable
fun TripsScreen(onOpenSetup: () -> Unit) {
    val status by rememberTripPermissionStatus()
    Column(Modifier.fillMaxSize()) {
        if (!status.complete) {
            MissingPermissionsLine(count = status.missing.size, onClick = onOpenSetup)
        }
    }
}

/** Warning line at the top of the tab, leading to the setup screen. */
@Composable
private fun MissingPermissionsLine(count: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ListRowMinHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = ScreenMargin, vertical = SpaceSm),
    ) {
        Icon(
            painterResource(R.drawable.ic_warning),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.width(SpaceMd))
        Text(
            pluralStringResource(R.plurals.trip_permissions_missing, count, count),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Hairline()
}
