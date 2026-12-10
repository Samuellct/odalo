package io.github.samuellct.odalo.domain.repository

import io.github.samuellct.odalo.domain.model.FuelEntry
import kotlinx.coroutines.flow.Flow

interface FuelEntryRepository {
    /** Fill-ups of a vehicle in odometer order, then date-time order. */
    fun observeByVehicle(vehicleId: Long): Flow<List<FuelEntry>>

    fun observe(id: Long): Flow<FuelEntry?>

    suspend fun add(entry: FuelEntry): Long

    suspend fun update(entry: FuelEntry)

    suspend fun delete(entry: FuelEntry)
}
