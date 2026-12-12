package io.github.samuellct.odalo.domain.repository

import io.github.samuellct.odalo.domain.model.Trip
import io.github.samuellct.odalo.domain.model.TripPoint
import io.github.samuellct.odalo.domain.model.TripState
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    /** Trips of a vehicle, most recent first. */
    fun observeByVehicle(vehicleId: Long): Flow<List<Trip>>

    fun observe(id: Long): Flow<Trip?>

    /** Points of a trip in time order. */
    fun observePoints(tripId: Long): Flow<List<TripPoint>>

    /** Trips in [state], oldest first. */
    suspend fun getByState(state: TripState): List<Trip>

    /** Points of a trip in time order. */
    suspend fun getPoints(tripId: Long): List<TripPoint>

    suspend fun add(trip: Trip): Long

    suspend fun update(trip: Trip)

    /** Deletes the trip and its points. */
    suspend fun delete(trip: Trip)

    suspend fun addPoint(point: TripPoint): Long
}
