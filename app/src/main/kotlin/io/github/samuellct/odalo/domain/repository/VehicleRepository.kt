package io.github.samuellct.odalo.domain.repository

import io.github.samuellct.odalo.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    fun observeAll(): Flow<List<Vehicle>>

    fun observe(id: Long): Flow<Vehicle?>

    /** Inserts the vehicle and returns its new id. */
    suspend fun add(vehicle: Vehicle): Long

    suspend fun update(vehicle: Vehicle)

    /** Deletes the vehicle with all its fill-ups, expenses and trips. */
    suspend fun delete(vehicle: Vehicle)
}
