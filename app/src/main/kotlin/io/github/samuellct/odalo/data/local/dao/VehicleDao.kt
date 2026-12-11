package io.github.samuellct.odalo.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import io.github.samuellct.odalo.data.local.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicle ORDER BY id")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicle ORDER BY id")
    suspend fun getAll(): List<VehicleEntity>

    @Query("SELECT * FROM vehicle WHERE id = :id")
    fun observe(id: Long): Flow<VehicleEntity?>

    @Insert
    suspend fun insert(vehicle: VehicleEntity): Long

    @Update
    suspend fun update(vehicle: VehicleEntity)

    @Delete
    suspend fun delete(vehicle: VehicleEntity)
}
