package io.github.samuellct.odalo.data.trip

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import io.github.samuellct.odalo.domain.trip.Fix
import java.time.Instant

/** GPS of the recording: high accuracy at a fixed interval while on, nothing at all while off. */
internal class TripGps(context: Context, private val onFix: (Fix) -> Unit) {
    private val appContext = context.applicationContext
    private val fused = LocationServices.getFusedLocationProviderClient(appContext)
    private var on = false

    /** Fixes received since GPS was switched on, for the log. */
    var received = 0
        private set

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach {
                if (received++ == 0) Log.d(TRIP_LOG_TAG, "first fix: accuracy ${it.accuracy} m, mock ${it.isMock}")
                onFix(it.toFix())
            }
        }
    }

    fun start() {
        if (on) return
        val allowed = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed) {
            Log.w(TRIP_LOG_TAG, "no location permission: GPS not started")
            return
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVAL_MS)
            .setMinUpdateIntervalMillis(INTERVAL_MS)
            .build()
        fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
        on = true
        received = 0
        Log.i(TRIP_LOG_TAG, "GPS on, every $INTERVAL_MS ms")
    }

    fun stop() {
        if (!on) return
        fused.removeLocationUpdates(callback)
        on = false
        Log.i(TRIP_LOG_TAG, "GPS off after $received fixes")
    }

    companion object {
        /** GPS sampling interval while a trip is recorded. */
        const val INTERVAL_MS = 2_000L
    }
}

private fun Location.toFix() = Fix(
    at = Instant.ofEpochMilli(time),
    latitude = latitude,
    longitude = longitude,
    accuracyM = accuracy,
    speedMps = if (hasSpeed()) speed else null,
)
