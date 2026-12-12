package io.github.samuellct.odalo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.domain.model.Settings
import io.github.samuellct.odalo.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TripSettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    /** Null until first read. */
    val settings: StateFlow<Settings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Pass null to stop recording trips automatically. */
    fun chooseDevice(address: String?) {
        viewModelScope.launch { settingsRepository.setTriggerDeviceAddress(address) }
    }

    fun chooseGraceDelay(seconds: Int) {
        viewModelScope.launch { settingsRepository.setGraceDelaySeconds(seconds) }
    }

    fun chooseMinDistance(metres: Int) {
        viewModelScope.launch { settingsRepository.setMinTripDistanceM(metres) }
    }

    fun chooseStillnessTimeout(minutes: Int) {
        viewModelScope.launch { settingsRepository.setStillnessTimeoutMinutes(minutes) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
