package io.github.samuellct.odalo.domain.trip

import io.github.samuellct.odalo.domain.model.Trip
import io.github.samuellct.odalo.domain.model.TripPoint
import io.github.samuellct.odalo.domain.model.TripState
import kotlin.math.roundToInt

/**
 * A trip still marked as recording when no recording runs: the app was killed mid-trip. Its points
 * were saved as they came, so it is closed on its last point; too short, it is deleted.
 */
sealed interface TripRecovery {
    data class Close(val trip: Trip) : TripRecovery

    data class Delete(val trip: Trip) : TripRecovery

    companion object {
        fun of(trip: Trip, points: List<TripPoint>, minDistanceM: Int): TripRecovery {
            val distance = TripGeometry.distanceM(points.map { it.latitude to it.longitude })
            if (distance < minDistanceM) return Delete(trip)
            return Close(
                trip.copy(
                    endedAt = points.lastOrNull()?.timestamp ?: trip.startedAt,
                    distanceM = distance.roundToInt(),
                    state = TripState.FINISHED,
                ),
            )
        }
    }
}
