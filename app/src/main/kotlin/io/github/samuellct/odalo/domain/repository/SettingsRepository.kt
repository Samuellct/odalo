package io.github.samuellct.odalo.domain.repository

import io.github.samuellct.odalo.domain.model.AnalysisPeriod
import io.github.samuellct.odalo.domain.model.Settings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<Settings>

    /** Pass null to forget the trigger device. */
    suspend fun setTriggerDeviceAddress(address: String?)

    suspend fun setGraceDelaySeconds(seconds: Int)

    suspend fun setMinTripDistanceM(metres: Int)

    suspend fun setStillnessTimeoutMinutes(minutes: Int)

    suspend fun setAnalysisPeriod(period: AnalysisPeriod)
}
