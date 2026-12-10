package io.github.samuellct.odalo.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.samuellct.odalo.domain.model.AnalysisPeriod
import io.github.samuellct.odalo.domain.model.Settings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.repository() = DataStoreSettingsRepository(
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tmp.newFile("settings.preferences_pb").also { it.delete() }
        },
    )

    @Test
    fun emptyStoreGivesDefaults() = runTest {
        val settings = repository().settings.first()

        assertEquals(null, settings.triggerDeviceAddress)
        assertEquals(60, settings.graceDelaySeconds)
        assertEquals(500, settings.minTripDistanceM)
        assertEquals(15, settings.stillnessTimeoutMinutes)
        assertEquals(AnalysisPeriod.CALENDAR_YEAR, settings.analysisPeriod)
        assertEquals(Settings(), settings)
    }

    @Test
    fun writtenValuesAreReadBack() = runTest {
        val repository = repository()

        repository.setTriggerDeviceAddress("00:11:22:33:44:55")
        repository.setGraceDelaySeconds(90)
        repository.setMinTripDistanceM(800)
        repository.setStillnessTimeoutMinutes(20)
        repository.setAnalysisPeriod(AnalysisPeriod.INSURANCE_YEAR)

        assertEquals(
            Settings("00:11:22:33:44:55", 90, 800, 20, AnalysisPeriod.INSURANCE_YEAR),
            repository.settings.first(),
        )

        repository.setTriggerDeviceAddress(null)
        assertEquals(null, repository.settings.first().triggerDeviceAddress)
    }
}
