package io.github.samuellct.odalo.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.samuellct.odalo.data.trip.CarConnectionHandler
import io.github.samuellct.odalo.data.trip.ServiceCarConnectionHandler

@Module
@InstallIn(SingletonComponent::class)
abstract class TripModule {
    @Binds
    abstract fun bindCarConnectionHandler(impl: ServiceCarConnectionHandler): CarConnectionHandler
}
