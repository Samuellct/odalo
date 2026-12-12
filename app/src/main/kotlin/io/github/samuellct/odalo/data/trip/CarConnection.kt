package io.github.samuellct.odalo.data.trip

import android.app.ForegroundServiceStartNotAllowedException
import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

/** A change of the car's connection to the phone. */
enum class CarConnection {
    CONNECTED,
    DISCONNECTED,
}

/**
 * Receives the car's connection changes, whatever noticed them: the Bluetooth broadcast today, a
 * Companion Device Manager presence callback if the broadcast proves unreliable. The recording only
 * depends on this interface.
 */
fun interface CarConnectionHandler {
    fun onCarConnection(change: CarConnection, at: Instant)
}

/** True when the device that connected or disconnected is the one chosen in the settings. */
fun isTriggerDevice(deviceAddress: String?, chosenAddress: String?): Boolean =
    deviceAddress != null && chosenAddress != null && deviceAddress.equals(chosenAddress, ignoreCase = true)

/**
 * Hands the change to [TripRecordingService]. A connection starts it in the foreground, which Android
 * allows from the background only with battery optimisation off. A disconnection reaches it only while
 * it runs: otherwise there is no trip to end.
 */
class ServiceCarConnectionHandler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : CarConnectionHandler {
    override fun onCarConnection(change: CarConnection, at: Instant) {
        Log.i(TRIP_LOG_TAG, "car $change at $at")
        val intent = TripRecordingService.intent(context, change, at.toEpochMilli())
        try {
            when (change) {
                CarConnection.CONNECTED -> context.startForegroundService(intent)
                CarConnection.DISCONNECTED -> context.startService(intent)
            }
        } catch (e: ForegroundServiceStartNotAllowedException) {
            Log.w(TRIP_LOG_TAG, "recording service not allowed to start: ${e.message}")
        } catch (_: IllegalStateException) {
            Log.i(TRIP_LOG_TAG, "no recording in progress")
        }
    }
}

/** Log tag of everything about automatic trips: `adb logcat -s OdaloTrips`. */
const val TRIP_LOG_TAG = "OdaloTrips"
