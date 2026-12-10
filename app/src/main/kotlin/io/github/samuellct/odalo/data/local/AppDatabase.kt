package io.github.samuellct.odalo.data.local

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import io.github.samuellct.odalo.data.local.dao.ExpenseDao
import io.github.samuellct.odalo.data.local.dao.FuelEntryDao
import io.github.samuellct.odalo.data.local.dao.TripDao
import io.github.samuellct.odalo.data.local.dao.VehicleDao
import io.github.samuellct.odalo.data.local.entity.ExpenseEntity
import io.github.samuellct.odalo.data.local.entity.FuelEntryEntity
import io.github.samuellct.odalo.data.local.entity.TripEntity
import io.github.samuellct.odalo.data.local.entity.TripPointEntity
import io.github.samuellct.odalo.data.local.entity.VehicleEntity

@Database(
    entities = [
        VehicleEntity::class,
        FuelEntryEntity::class,
        ExpenseEntity::class,
        TripEntity::class,
        TripPointEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@ColumnTypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao

    abstract fun fuelEntryDao(): FuelEntryDao

    abstract fun expenseDao(): ExpenseDao

    abstract fun tripDao(): TripDao

    companion object {
        const val FILE_NAME = "odalo.db"
    }
}
