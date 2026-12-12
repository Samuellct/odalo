package io.github.samuellct.odalo.ui.trips

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.data.trip.TripPermission
import io.github.samuellct.odalo.data.trip.TripPermissionStatus
import io.github.samuellct.odalo.data.trip.TripPermissions
import io.github.samuellct.odalo.ui.components.BackTopBar
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.ListRowMinHeight
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SpaceLg
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.settings.SettingsRowText

/**
 * What automatic trips need, one line per permission in the order Android lets them be granted,
 * each with its state and a button to the screen that grants it. The state is read again every time
 * the screen comes back, since the permissions are changed in system screens.
 */
@Composable
fun TripSetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val status by rememberTripPermissionStatus()
    val ask = rememberPermissionRequests()

    Scaffold(
        topBar = { BackTopBar(title = stringResource(R.string.title_trip_setup), onBack = onBack) },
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
            TripPermission.entries.forEach { permission ->
                val granted = permission in status.granted
                val state = if (granted) R.string.trip_permission_granted else R.string.trip_permission_missing
                PermissionRow(
                    label = stringResource(permission.label()),
                    state = stringResource(state),
                    missing = !granted,
                    action = if (granted) null else stringResource(R.string.action_allow),
                    actionEnabled = status.canAsk(permission),
                    onAction = { ask(permission) },
                )
                Hairline()
            }
            // One UI keeps its own list of apps it never puts to sleep; no public API reads it. The app's
            // info page leads to its Battery page ("Unrestricted"): the settings action of that page
            // closes at once on the S21.
            PermissionRow(
                label = stringResource(R.string.trip_permission_never_sleeping),
                state = stringResource(R.string.trip_permission_to_check),
                missing = false,
                action = stringResource(R.string.action_open),
                onAction = { openAppDetails(context) },
            )
        }
    }
}

/** The trip permissions, read again each time the calling screen resumes. */
@Composable
fun rememberTripPermissionStatus(): State<TripPermissionStatus> {
    val context = LocalContext.current
    val status = remember { mutableStateOf(TripPermissions.status(context)) }
    LifecycleResumeEffect(Unit) {
        status.value = TripPermissions.status(context)
        onPauseOrDispose {}
    }
    return status
}

private fun TripPermission.label(): Int = when (this) {
    TripPermission.NEARBY_DEVICES -> R.string.trip_permission_nearby
    TripPermission.LOCATION -> R.string.trip_permission_location
    TripPermission.BACKGROUND_LOCATION -> R.string.trip_permission_background
    TripPermission.NOTIFICATIONS -> R.string.trip_permission_notifications
    TripPermission.BATTERY -> R.string.trip_permission_battery
}

/**
 * Asks for one permission. When Android no longer shows its dialog (refused twice), it answers at once:
 * the app's own settings page opens instead, where the permission can still be switched on. A slower
 * refusal means the dialog was shown and closed, and nothing else opens.
 */
@Composable
private fun rememberPermissionRequests(): (TripPermission) -> Unit {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val askedAt = remember { longArrayOf(0L) }
    fun fallback(permission: String, open: () -> Unit): (Boolean) -> Unit = { granted ->
        val noDialog = SystemClock.elapsedRealtime() - askedAt[0] < NO_DIALOG_MS
        if (!granted && noDialog && activity?.shouldShowRequestPermissionRationale(permission) != true) open()
    }
    val nearby = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        fallback(Manifest.permission.BLUETOOTH_CONNECT) { openAppDetails(context) },
    )
    val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        fallback(Manifest.permission.ACCESS_FINE_LOCATION) { openAppDetails(context) }(
            it[Manifest.permission.ACCESS_FINE_LOCATION] == true,
        )
    }
    // Android shows no dialog for this one: it opens the app's location page, with "Allow all the time".
    val background = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        fallback(Manifest.permission.ACCESS_BACKGROUND_LOCATION) { openAppDetails(context) },
    )
    val notifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        fallback(Manifest.permission.POST_NOTIFICATIONS) { openNotificationSettings(context) },
    )
    return { permission ->
        askedAt[0] = SystemClock.elapsedRealtime()
        when (permission) {
            TripPermission.NEARBY_DEVICES -> nearby.launch(Manifest.permission.BLUETOOTH_CONNECT)
            TripPermission.LOCATION -> location.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
            TripPermission.BACKGROUND_LOCATION -> background.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            TripPermission.NOTIFICATIONS -> notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            TripPermission.BATTERY -> askBatteryExemption(context)
        }
    }
}

/** System dialog that turns battery optimisation off for the app; the app is not on Google Play. */
@SuppressLint("BatteryLife")
private fun askBatteryExemption(context: Context) {
    context.open(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri()),
    )
}

private fun openAppDetails(context: Context) {
    context.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
}

private fun openNotificationSettings(context: Context) {
    context.open(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
    )
}

/** Starts a system screen, falling back to the app's info page when this phone has no such screen. */
private fun Context.open(intent: Intent) {
    if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        if (intent.action != Settings.ACTION_APPLICATION_DETAILS_SETTINGS) openAppDetails(this)
    }
}

/** Android answers a refusal this fast only when it did not show its dialog. */
private const val NO_DIALOG_MS = 500L

/** One permission: its name, its state under it (in the error colour when missing), and its button. */
@Composable
private fun PermissionRow(
    label: String,
    state: String,
    missing: Boolean,
    action: String?,
    onAction: () -> Unit,
    actionEnabled: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ListRowMinHeight)
            .padding(vertical = SpaceSm),
    ) {
        SettingsRowText(
            label = label,
            value = null,
            status = state,
            statusColor = if (missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            alpha = 1f,
            modifier = Modifier.weight(1f),
        )
        action?.let {
            Spacer(Modifier.width(SpaceMd))
            // Read with the permission's name, so the button makes sense on its own in TalkBack.
            TextButton(
                onClick = onAction,
                enabled = actionEnabled,
                modifier = Modifier.semantics { contentDescription = "$it, $label" },
            ) {
                Text(it)
            }
        }
    }
}
