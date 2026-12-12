package io.github.samuellct.odalo.data.trip

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.MainActivity

/**
 * Foreground service of type location, alive while a trip is recorded: it shows the ongoing
 * notification and keeps GPS on. GPS runs only while the service runs.
 */
class TripRecordingService : Service() {
    private lateinit var fused: FusedLocationProviderClient
    private var tracking = false

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach { Log.d(TRIP_LOG_TAG, "fix accuracy ${it.accuracy} m") }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fused = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CAR_CONNECTED -> if (enterForeground()) startTracking() else stopSelf()
            ACTION_CAR_DISCONNECTED -> stopRecording()
            // Restarted by the system without its intent: nothing to resume.
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopTracking()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /** False when Android refuses the foreground service; the reason goes to the log. */
    private fun enterForeground(): Boolean = try {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
        )
        Log.i(TRIP_LOG_TAG, "recording service in the foreground")
        true
    } catch (e: SecurityException) {
        Log.w(TRIP_LOG_TAG, "foreground service refused: ${e.message}")
        false
    }

    private fun startTracking() {
        if (tracking) return
        val allowed = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed) {
            Log.w(TRIP_LOG_TAG, "no location permission: GPS not started")
            return
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, GPS_INTERVAL_MS)
            .setMinUpdateIntervalMillis(GPS_INTERVAL_MS)
            .build()
        fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
        tracking = true
        Log.i(TRIP_LOG_TAG, "GPS on, every $GPS_INTERVAL_MS ms")
    }

    private fun stopTracking() {
        if (!tracking) return
        fused.removeLocationUpdates(callback)
        tracking = false
        Log.i(TRIP_LOG_TAG, "GPS off")
    }

    private fun stopRecording() {
        stopTracking()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(): android.app.Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_trips),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_route)
            .setContentTitle(getString(R.string.notification_trip_recording))
            .setContentIntent(open)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        private const val ACTION_CAR_CONNECTED = "io.github.samuellct.odalo.action.CAR_CONNECTED"
        private const val ACTION_CAR_DISCONNECTED = "io.github.samuellct.odalo.action.CAR_DISCONNECTED"
        private const val EXTRA_AT = "at"
        private const val CHANNEL_ID = "trips"
        private const val NOTIFICATION_ID = 2

        /** GPS sampling interval while a trip is recorded. */
        const val GPS_INTERVAL_MS = 2_000L

        fun intent(context: Context, change: CarConnection, atEpochMs: Long): Intent =
            Intent(context, TripRecordingService::class.java)
                .setAction(
                    when (change) {
                        CarConnection.CONNECTED -> ACTION_CAR_CONNECTED
                        CarConnection.DISCONNECTED -> ACTION_CAR_DISCONNECTED
                    },
                )
                .putExtra(EXTRA_AT, atEpochMs)
    }
}
