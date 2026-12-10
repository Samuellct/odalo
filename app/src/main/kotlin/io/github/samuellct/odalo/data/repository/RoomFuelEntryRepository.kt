package io.github.samuellct.odalo.data.repository

import io.github.samuellct.odalo.data.local.dao.FuelEntryDao
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.repository.FuelEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomFuelEntryRepository @Inject constructor(
    private val dao: FuelEntryDao,
) : FuelEntryRepository {
    override fun observeByVehicle(vehicleId: Long): Flow<List<FuelEntry>> =
        dao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override fun observe(id: Long): Flow<FuelEntry?> = dao.observe(id).map { it?.toDomain() }

    override suspend fun add(entry: FuelEntry): Long = dao.insert(entry.toEntity())

    override suspend fun update(entry: FuelEntry) = dao.update(entry.toEntity())

    override suspend fun delete(entry: FuelEntry) = dao.delete(entry.toEntity())
}
