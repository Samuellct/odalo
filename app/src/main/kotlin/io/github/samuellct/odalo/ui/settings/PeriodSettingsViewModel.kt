package io.github.samuellct.odalo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.domain.model.AnalysisPeriod
import io.github.samuellct.odalo.domain.period.AnalysisWindows
import io.github.samuellct.odalo.domain.repository.SettingsRepository
import io.github.samuellct.odalo.ui.format.FrenchFormat
import io.github.samuellct.odalo.ui.period.AnalysisPeriodSource
import io.github.samuellct.odalo.ui.period.PeriodSetting
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class PeriodSettingsViewModel @Inject constructor(
    periodSource: AnalysisPeriodSource,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    /** Null until first read. */
    val setting: StateFlow<PeriodSetting?> =
        periodSource.setting.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** The window [period] gives today, or null when it cannot apply (no anniversary date). */
    fun currentWindow(period: AnalysisPeriod, setting: PeriodSetting): String? {
        if (period == AnalysisPeriod.INSURANCE_YEAR && !setting.insuranceAvailable) return null
        val windows = AnalysisWindows.of(period, setting.insuranceAnniversary)
        return FrenchFormat.window(windows.containing(LocalDate.now(clock)))
    }

    fun choose(period: AnalysisPeriod) {
        viewModelScope.launch { settingsRepository.setAnalysisPeriod(period) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
