package io.github.samuellct.odalo.ui.period

import io.github.samuellct.odalo.domain.model.AnalysisPeriod
import io.github.samuellct.odalo.domain.period.AnalysisWindows
import io.github.samuellct.odalo.domain.repository.SettingsRepository
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.LocalDate
import java.time.MonthDay
import javax.inject.Inject

/** The analysis period chosen in the settings, with the vehicle's insurance anniversary. */
data class PeriodSetting(
    val chosen: AnalysisPeriod,
    val insuranceAnniversary: LocalDate?,
) {
    /** The insurance year needs an anniversary date on the vehicle. */
    val insuranceAvailable: Boolean get() = insuranceAnniversary != null

    /** The windows actually applied: without an anniversary, calendar years. */
    val windows: AnalysisWindows get() = AnalysisWindows.of(chosen, insuranceAnniversary)

    /**
     * Changes whenever the windows do (another kind of period, another anniversary day), so a
     * screen showing an earlier period can go back to the current one.
     */
    val windowsKey: String
        get() = when (windows.period) {
            AnalysisPeriod.CALENDAR_YEAR -> "calendar"
            AnalysisPeriod.INSURANCE_YEAR -> "insurance:" + insuranceAnniversary?.let(MonthDay::from)
        }
}

/** Follows the period setting and the vehicle, for every screen that cuts data by period. */
class AnalysisPeriodSource @Inject constructor(
    settingsRepository: SettingsRepository,
    vehicleRepository: VehicleRepository,
) {
    val setting: Flow<PeriodSetting> = combine(
        settingsRepository.settings,
        vehicleRepository.observeAll(),
    ) { settings, vehicles ->
        PeriodSetting(settings.analysisPeriod, vehicles.minByOrNull { it.id }?.insuranceAnniversary)
    }.distinctUntilChanged()
}
