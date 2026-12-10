package io.github.samuellct.odalo.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.samuellct.odalo.domain.model.AnalysisPeriod
import io.github.samuellct.odalo.domain.model.Settings
import io.github.samuellct.odalo.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    override val settings: Flow<Settings> = dataStore.data.map { prefs ->
        val defaults = Settings()
        Settings(
            triggerDeviceAddress = prefs[TRIGGER_DEVICE_ADDRESS],
            graceDelaySeconds = prefs[GRACE_DELAY_SECONDS] ?: defaults.graceDelaySeconds,
            minTripDistanceM = prefs[MIN_TRIP_DISTANCE_M] ?: defaults.minTripDistanceM,
            stillnessTimeoutMinutes = prefs[STILLNESS_TIMEOUT_MINUTES] ?: defaults.stillnessTimeoutMinutes,
            analysisPeriod = prefs[ANALYSIS_PERIOD]
                ?.let { name -> AnalysisPeriod.entries.firstOrNull { it.name == name } }
                ?: defaults.analysisPeriod,
        )
    }

    override suspend fun setTriggerDeviceAddress(address: String?) {
        dataStore.edit { prefs ->
            if (address == null) prefs.remove(TRIGGER_DEVICE_ADDRESS) else prefs[TRIGGER_DEVICE_ADDRESS] = address
        }
    }

    override suspend fun setGraceDelaySeconds(seconds: Int) {
        dataStore.edit { it[GRACE_DELAY_SECONDS] = seconds }
    }

    override suspend fun setMinTripDistanceM(metres: Int) {
        dataStore.edit { it[MIN_TRIP_DISTANCE_M] = metres }
    }

    override suspend fun setStillnessTimeoutMinutes(minutes: Int) {
        dataStore.edit { it[STILLNESS_TIMEOUT_MINUTES] = minutes }
    }

    override suspend fun setAnalysisPeriod(period: AnalysisPeriod) {
        dataStore.edit { it[ANALYSIS_PERIOD] = period.name }
    }

    private companion object {
        val TRIGGER_DEVICE_ADDRESS = stringPreferencesKey("trigger_device_address")
        val GRACE_DELAY_SECONDS = intPreferencesKey("grace_delay_seconds")
        val MIN_TRIP_DISTANCE_M = intPreferencesKey("min_trip_distance_m")
        val STILLNESS_TIMEOUT_MINUTES = intPreferencesKey("stillness_timeout_minutes")
        val ANALYSIS_PERIOD = stringPreferencesKey("analysis_period")
    }
}
