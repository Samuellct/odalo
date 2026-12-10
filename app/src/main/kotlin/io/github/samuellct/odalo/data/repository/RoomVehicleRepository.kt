package io.github.samuellct.odalo.data.repository

import io.github.samuellct.odalo.data.local.dao.VehicleDao
import io.github.samuellct.odalo.domain.model.Vehicle
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomVehicleRepository @Inject constructor(
    private val dao: VehicleDao,
) : VehicleRepository {
    override fun observeAll(): Flow<List<Vehicle>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observe(id: Long): Flow<Vehicle?> = dao.observe(id).map { it?.toDomain() }

    override suspend fun add(vehicle: Vehicle): Long = dao.insert(vehicle.toEntity())

    override suspend fun update(vehicle: Vehicle) = dao.update(vehicle.toEntity())

    override suspend fun delete(vehicle: Vehicle) = dao.delete(vehicle.toEntity())
}
