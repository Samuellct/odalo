package io.github.samuellct.odalo.domain.model

import java.time.Instant

/** A recorded trip. Distance in metres. */
data class Trip(
    val id: Long = 0,
    val vehicleId: Long,
    val startedAt: Instant,
    val endedAt: Instant?,
    val distanceM: Int,
    val state: TripState,
)

/** A GPS fix of a trip. Accuracy in metres, speed in metres per second. */
data class TripPoint(
    val id: Long = 0,
    val tripId: Long,
    val timestamp: Instant,
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val speedMps: Float?,
)
