package io.github.samuellct.odalo.data.trip

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.model.Trip
import io.github.samuellct.odalo.domain.model.TripPoint
import io.github.samuellct.odalo.domain.model.TripState
import io.github.samuellct.odalo.domain.repository.SettingsRepository
import io.github.samuellct.odalo.domain.repository.TripRepository
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import io.github.samuellct.odalo.domain.trip.Fix
import io.github.samuellct.odalo.domain.trip.TripAction
import io.github.samuellct.odalo.domain.trip.TripEvent
import io.github.samuellct.odalo.domain.trip.TripRecorder
import io.github.samuellct.odalo.domain.trip.TripRecovery
import io.github.samuellct.odalo.domain.trip.TripRules
import io.github.samuellct.odalo.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/**
 * Foreground service of type location, alive while a trip is recorded or waits for the car to come
 * back: it shows the ongoing notification and keeps GPS on. Events (connection, fixes, time passing)
 * go one at a time through [TripRecorder]; its actions are written to the database as they come, so a
 * killed app loses no point. GPS runs only while the service runs.
 */
@AndroidEntryPoint
class TripRecordingService : Service() {
    @Inject lateinit var trips: TripRepository

    @Inject lateinit var vehicles: VehicleRepository

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var clock: Clock

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val events = Channel<TripEvent>(Channel.UNLIMITED)
    private lateinit var gps: TripGps

    private var recorder: TripRecorder? = null
    private var trip: Trip? = null
    private var saved = 0

    override fun onCreate() {
        super.onCreate()
        gps = TripGps(this) { events.trySend(TripEvent.Located(it)) }
        scope.launch {
            for (event in events) process(event)
        }
        scope.launch {
            while (isActive) {
                delay(TICK_MS)
                events.trySend(TripEvent.Tick(clock.instant()))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val at = Instant.ofEpochMilli(intent?.getLongExtra(EXTRA_AT, 0L) ?: 0L)
        when (intent?.action) {
            ACTION_CAR_CONNECTED -> if (enterForeground()) {
                gps.start()
                events.trySend(TripEvent.Connected(at))
            } else {
                stopSelf()
            }
            ACTION_CAR_DISCONNECTED -> events.trySend(TripEvent.Disconnected(at))
            // Restarted by the system without its intent: the next connection closes what was left.
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        gps.stop()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun process(event: TripEvent) {
        val current = recorder ?: if (event is TripEvent.Connected) prepare() else null
        if (current == null) {
            // No trip: a refused start or a lone disconnection ends the service; a tick changes nothing.
            if (event is TripEvent.Connected || event is TripEvent.Disconnected) stopRecording()
        } else {
            current.handle(event).forEach { apply(it) }
            if (current.state == TripRecorder.State.IDLE) {
                recorder = null
                stopRecording()
            }
        }
    }

    /** A new recorder with the current settings, after closing trips a killed recording left open. */
    private suspend fun prepare(): TripRecorder? {
        val rules = TripRules.from(settings.settings.first())
        trips.getByState(TripState.RECORDING).forEach { left ->
            val recovery = TripRecovery.of(left, trips.getPoints(left.id), rules.minDistanceM)
            when (recovery) {
                is TripRecovery.Close -> trips.update(recovery.trip)
                is TripRecovery.Delete -> trips.delete(recovery.trip)
            }
            Log.i(TRIP_LOG_TAG, "trip ${left.id} left open: ${recovery::class.simpleName}")
        }
        val vehicle = vehicles.observeAll().first().firstOrNull()
        if (vehicle == null) {
            Log.w(TRIP_LOG_TAG, "no vehicle: trip not recorded")
            return null
        }
        trip = Trip(
            vehicleId = vehicle.id,
            startedAt = Instant.EPOCH,
            endedAt = null,
            distanceM = 0,
            state = TripState.RECORDING,
        )
        return TripRecorder(rules).also { recorder = it }
    }

    private suspend fun apply(action: TripAction) {
        val current = trip ?: return
        when (action) {
            is TripAction.Open -> {
                val opened = current.copy(startedAt = action.startedAt)
                trip = opened.copy(id = trips.add(opened))
                saved = 0
                Log.i(TRIP_LOG_TAG, "trip ${trip?.id} opened")
            }
            is TripAction.Save -> {
                trips.addPoint(action.fix.toPoint(current.id))
                saved++
            }
            is TripAction.Finish -> {
                val finished = current.copy(
                    endedAt = action.endedAt,
                    distanceM = action.distanceM,
                    state = TripState.FINISHED,
                )
                trips.update(finished)
                Log.i(TRIP_LOG_TAG, "trip ${current.id} finished: ${action.distanceM} m, $saved points")
            }
            TripAction.Discard -> {
                trips.delete(current)
                Log.i(TRIP_LOG_TAG, "trip ${current.id} discarded: too short, $saved points")
            }
        }
    }

    /** False when Android refuses the foreground service; the reason goes to the log. */
    private fun enterForeground(): Boolean = try {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            recordingNotification(this),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
        )
        true
    } catch (e: SecurityException) {
        Log.w(TRIP_LOG_TAG, "foreground service refused: ${e.message}")
        false
    }

    private fun stopRecording() {
        gps.stop()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val ACTION_CAR_CONNECTED = "io.github.samuellct.odalo.action.CAR_CONNECTED"
        private const val ACTION_CAR_DISCONNECTED = "io.github.samuellct.odalo.action.CAR_DISCONNECTED"
        private const val EXTRA_AT = "at"
        private const val NOTIFICATION_ID = 2

        /** How often time is checked against the grace and stillness delays when no fix arrives. */
        private const val TICK_MS = 5_000L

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

private const val CHANNEL_ID = "trips"

/** The ongoing "trip in progress" notification; a tap opens the app. */
private fun recordingNotification(context: Context): Notification {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_trips),
            NotificationManager.IMPORTANCE_LOW,
        ),
    )
    val open = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE,
    )
    return NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_route)
        .setContentTitle(context.getString(R.string.notification_trip_recording))
        .setContentIntent(open)
        .setOngoing(true)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .build()
}

private fun Fix.toPoint(tripId: Long) = TripPoint(
    tripId = tripId,
    timestamp = at,
    latitude = latitude,
    longitude = longitude,
    accuracyM = accuracyM,
    speedMps = speedMps,
)
