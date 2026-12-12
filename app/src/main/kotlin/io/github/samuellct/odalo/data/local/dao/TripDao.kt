package io.github.samuellct.odalo.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import io.github.samuellct.odalo.data.local.entity.TripEntity
import io.github.samuellct.odalo.data.local.entity.TripPointEntity
import io.github.samuellct.odalo.domain.model.TripState
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Query("SELECT * FROM trip WHERE vehicleId = :vehicleId ORDER BY startedAt DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<TripEntity>>

    /** Every trip of every vehicle, for the export. */
    @Query("SELECT * FROM trip ORDER BY startedAt, id")
    suspend fun getAll(): List<TripEntity>

    @Query("SELECT * FROM trip WHERE id = :id")
    fun observe(id: Long): Flow<TripEntity?>

    /** Trips in [state], oldest first: RECORDING ones left by a killed recording are closed from these. */
    @Query("SELECT * FROM trip WHERE state = :state ORDER BY startedAt, id")
    suspend fun getByState(state: TripState): List<TripEntity>

    @Query("SELECT * FROM trip_point WHERE tripId = :tripId ORDER BY timestamp, id")
    suspend fun getPoints(tripId: Long): List<TripPointEntity>

    @Query("SELECT * FROM trip_point WHERE tripId = :tripId ORDER BY timestamp")
    fun observePoints(tripId: Long): Flow<List<TripPointEntity>>

    @Insert
    suspend fun insert(trip: TripEntity): Long

    @Update
    suspend fun update(trip: TripEntity)

    @Delete
    suspend fun delete(trip: TripEntity)

    @Insert
    suspend fun insertPoint(point: TripPointEntity): Long
}
