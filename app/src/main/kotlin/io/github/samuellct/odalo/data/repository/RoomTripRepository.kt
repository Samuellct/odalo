package io.github.samuellct.odalo.data.repository

import io.github.samuellct.odalo.data.local.dao.TripDao
import io.github.samuellct.odalo.domain.model.Trip
import io.github.samuellct.odalo.domain.model.TripPoint
import io.github.samuellct.odalo.domain.model.TripState
import io.github.samuellct.odalo.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomTripRepository @Inject constructor(
    private val dao: TripDao,
) : TripRepository {
    override fun observeByVehicle(vehicleId: Long): Flow<List<Trip>> =
        dao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override fun observe(id: Long): Flow<Trip?> = dao.observe(id).map { it?.toDomain() }

    override fun observePoints(tripId: Long): Flow<List<TripPoint>> =
        dao.observePoints(tripId).map { list -> list.map { it.toDomain() } }

    override suspend fun getByState(state: TripState): List<Trip> = dao.getByState(state).map { it.toDomain() }

    override suspend fun getPoints(tripId: Long): List<TripPoint> = dao.getPoints(tripId).map { it.toDomain() }

    override suspend fun add(trip: Trip): Long = dao.insert(trip.toEntity())

    override suspend fun update(trip: Trip) = dao.update(trip.toEntity())

    override suspend fun delete(trip: Trip) = dao.delete(trip.toEntity())

    override suspend fun addPoint(point: TripPoint): Long = dao.insertPoint(point.toEntity())
}
