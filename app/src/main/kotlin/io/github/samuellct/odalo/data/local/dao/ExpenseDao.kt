package io.github.samuellct.odalo.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import io.github.samuellct.odalo.data.local.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expense WHERE vehicleId = :vehicleId ORDER BY date DESC, id DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<ExpenseEntity>>

    /** Every expense of every vehicle, for the export. */
    @Query("SELECT * FROM expense ORDER BY date, id")
    suspend fun getAll(): List<ExpenseEntity>

    @Query("SELECT * FROM expense WHERE id = :id")
    fun observe(id: Long): Flow<ExpenseEntity?>

    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)
}
