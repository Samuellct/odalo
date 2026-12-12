package io.github.samuellct.odalo.domain.trip

import io.github.samuellct.odalo.domain.model.Trip
import io.github.samuellct.odalo.domain.model.TripPoint
import io.github.samuellct.odalo.domain.model.TripState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class TripRecoveryTest {
    private val t0: Instant = Instant.parse("2026-12-12T08:00:00Z")
    private val trip = Trip(
        id = 7,
        vehicleId = 1,
        startedAt = t0,
        endedAt = null,
        distanceM = 0,
        state = TripState.RECORDING,
    )

    @Test
    fun aTripLeftRecordingByACrashIsClosedOnItsLastPoint() {
        val points = (0..20).map { point(it, metresNorth = it * 50.0) }

        val recovered = TripRecovery.of(trip, points, minDistanceM = 500)

        val closed = trip.copy(endedAt = points.last().timestamp, distanceM = 1_000, state = TripState.FINISHED)
        assertEquals(TripRecovery.Close(closed), recovered)
    }

    @Test
    fun aTripLeftRecordingTooShortIsDeleted() {
        val points = (0..3).map { point(it, metresNorth = it * 50.0) }

        assertEquals(TripRecovery.Delete(trip), TripRecovery.of(trip, points, minDistanceM = 500))
    }

    private fun point(index: Int, metresNorth: Double) = TripPoint(
        tripId = trip.id,
        timestamp = t0.plusSeconds(2L * index),
        latitude = 47.39 + Math.toDegrees(metresNorth / TripGeometry.EARTH_RADIUS_M),
        longitude = 0.69,
        accuracyM = 8f,
        speedMps = null,
    )
}
