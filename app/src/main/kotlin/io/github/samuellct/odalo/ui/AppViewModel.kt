package io.github.samuellct.odalo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.domain.model.Vehicle
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** What the app shows at the top level: nothing yet, the first vehicle form, or the tabs. */
sealed interface AppState {
    data object Loading : AppState

    data object NoVehicle : AppState

    data class Ready(val vehicle: Vehicle) : AppState
}

@HiltViewModel
class AppViewModel @Inject constructor(
    vehicleRepository: VehicleRepository,
) : ViewModel() {
    /** The app follows a single vehicle: the first one created. */
    val state: StateFlow<AppState> = vehicleRepository.observeAll()
        .map { vehicles -> vehicles.minByOrNull { it.id }?.let { AppState.Ready(it) } ?: AppState.NoVehicle }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppState.Loading)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
