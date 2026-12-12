package io.github.samuellct.odalo.data.trip

import android.util.Log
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

/** Only writes the change to the log, until the recording service handles it. */
class LoggingCarConnectionHandler @Inject constructor() : CarConnectionHandler {
    override fun onCarConnection(change: CarConnection, at: Instant) {
        Log.i(TRIP_LOG_TAG, "car $change at $at")
    }
}

/** Log tag of everything about automatic trips: `adb logcat -s OdaloTrips`. */
const val TRIP_LOG_TAG = "OdaloTrips"
