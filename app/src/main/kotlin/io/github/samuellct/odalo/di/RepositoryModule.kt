package io.github.samuellct.odalo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.samuellct.odalo.data.repository.RoomExpenseRepository
import io.github.samuellct.odalo.data.repository.RoomFuelEntryRepository
import io.github.samuellct.odalo.data.repository.RoomTripRepository
import io.github.samuellct.odalo.data.repository.RoomVehicleRepository
import io.github.samuellct.odalo.domain.repository.ExpenseRepository
import io.github.samuellct.odalo.domain.repository.FuelEntryRepository
import io.github.samuellct.odalo.domain.repository.TripRepository
import io.github.samuellct.odalo.domain.repository.VehicleRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindVehicleRepository(impl: RoomVehicleRepository): VehicleRepository

    @Binds
    abstract fun bindFuelEntryRepository(impl: RoomFuelEntryRepository): FuelEntryRepository

    @Binds
    abstract fun bindExpenseRepository(impl: RoomExpenseRepository): ExpenseRepository

    @Binds
    abstract fun bindTripRepository(impl: RoomTripRepository): TripRepository
}
