package io.github.samuellct.odalo.data.local

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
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
abstract class AppDatabase : RoomDatabase()
