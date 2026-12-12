package io.github.samuellct.odalo.data.trip

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.core.content.ContextCompat

/** What automatic trips need from the system, in the order the setup screen asks for it. */
enum class TripPermission {
    /** Bluetooth connection events and the paired device list. */
    NEARBY_DEVICES,

    /** Precise location while the app is in use. */
    LOCATION,

    /** Location from the background, so the service can start with the app closed. */
    BACKGROUND_LOCATION,

    /** The notification shown while a trip is recorded. */
    NOTIFICATIONS,

    /** Battery optimisation off: lets a Bluetooth broadcast start the service from the background. */
    BATTERY,
}

/** Which [TripPermission]s are granted right now. */
data class TripPermissionStatus(val granted: Set<TripPermission>) {
    val missing: List<TripPermission> get() = TripPermission.entries.filterNot { it in granted }

    val complete: Boolean get() = missing.isEmpty()

    /** Background location can only be asked for once location while in use is granted. */
    fun canAsk(permission: TripPermission): Boolean =
        permission != TripPermission.BACKGROUND_LOCATION || TripPermission.LOCATION in granted
}

object TripPermissions {
    fun status(context: Context): TripPermissionStatus {
        val power = context.getSystemService(PowerManager::class.java)
        val granted = TripPermission.entries.filterTo(mutableSetOf()) { permission ->
            when (permission) {
                TripPermission.NEARBY_DEVICES -> context.has(Manifest.permission.BLUETOOTH_CONNECT)
                TripPermission.LOCATION -> context.has(Manifest.permission.ACCESS_FINE_LOCATION)
                TripPermission.BACKGROUND_LOCATION -> context.has(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                TripPermission.NOTIFICATIONS -> context.has(Manifest.permission.POST_NOTIFICATIONS)
                TripPermission.BATTERY -> power.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        return TripPermissionStatus(granted)
    }

    private fun Context.has(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}
