package io.github.samuellct.odalo.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import io.github.samuellct.odalo.data.local.entity.TripEntity
import io.github.samuellct.odalo.data.local.entity.TripPointEntity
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
