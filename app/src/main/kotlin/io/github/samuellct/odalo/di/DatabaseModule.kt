package io.github.samuellct.odalo.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.samuellct.odalo.data.local.AppDatabase
import io.github.samuellct.odalo.data.local.dao.ExpenseDao
import io.github.samuellct.odalo.data.local.dao.FuelEntryDao
import io.github.samuellct.odalo.data.local.dao.TripDao
import io.github.samuellct.odalo.data.local.dao.VehicleDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.FILE_NAME)
            .setDriver(AndroidSQLiteDriver())
            .build()

    @Provides
    fun provideVehicleDao(db: AppDatabase): VehicleDao = db.vehicleDao()

    @Provides
    fun provideFuelEntryDao(db: AppDatabase): FuelEntryDao = db.fuelEntryDao()

    @Provides
    fun provideExpenseDao(db: AppDatabase): ExpenseDao = db.expenseDao()

    @Provides
    fun provideTripDao(db: AppDatabase): TripDao = db.tripDao()
}
