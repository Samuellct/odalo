package io.github.samuellct.odalo.data.local

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.DeleteColumn
import androidx.room3.RoomDatabase
import androidx.room3.migration.AutoMigrationSpec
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
    version = AppDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2, spec = AppDatabase.DropFuelEntryPhoto::class),
    ],
)
@ColumnTypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao

    abstract fun fuelEntryDao(): FuelEntryDao

    abstract fun expenseDao(): ExpenseDao

    abstract fun tripDao(): TripDao

    /** Version 2: fill-ups no longer keep a receipt photo. */
    @DeleteColumn(tableName = "fuel_entry", columnName = "photoPath")
    class DropFuelEntryPhoto : AutoMigrationSpec

    companion object {
        const val FILE_NAME = "odalo.db"

        /** Schema version; a backup from a higher version cannot be restored. */
        const val VERSION = 2

        /** Every table, parents first. */
        val TABLES = listOf("vehicle", "fuel_entry", "expense", "trip", "trip_point")
    }
}
