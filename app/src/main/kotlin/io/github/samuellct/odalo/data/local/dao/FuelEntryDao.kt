package io.github.samuellct.odalo.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import io.github.samuellct.odalo.data.local.entity.FuelEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelEntryDao {
    @Query("SELECT * FROM fuel_entry WHERE vehicleId = :vehicleId ORDER BY odometerKm, dateTime")
    fun observeByVehicle(vehicleId: Long): Flow<List<FuelEntryEntity>>

    /** Every fill-up of every vehicle, for the export. */
    @Query("SELECT * FROM fuel_entry ORDER BY vehicleId, dateTime, id")
    suspend fun getAll(): List<FuelEntryEntity>

    @Query("SELECT * FROM fuel_entry WHERE id = :id")
    fun observe(id: Long): Flow<FuelEntryEntity?>

    @Insert
    suspend fun insert(entry: FuelEntryEntity): Long

    @Update
    suspend fun update(entry: FuelEntryEntity)

    @Delete
    suspend fun delete(entry: FuelEntryEntity)
}
