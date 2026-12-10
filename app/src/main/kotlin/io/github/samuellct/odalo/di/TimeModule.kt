package io.github.samuellct.odalo.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

/** "Now" comes from an injected clock so tests can pin the date and the time zone. */
@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    /** The phone's own time zone, read at each call, so a zone or summer time change is followed. */
    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
