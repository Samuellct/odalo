package io.github.samuellct.odalo.ui.fuel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.domain.repository.FuelEntryRepository
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import io.github.samuellct.odalo.ui.format.FrenchFormat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import javax.inject.Inject

/** The fill-ups of the vehicle, recomputed whenever one is added, edited or deleted. */
@HiltViewModel
class FuelListViewModel @Inject constructor(
    vehicleRepository: VehicleRepository,
    fuelRepository: FuelEntryRepository,
    clock: Clock,
) : ViewModel() {
    /** Null until the first read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val items: StateFlow<List<FuelListItem>?> = vehicleRepository.observeAll()
        .map { vehicles -> vehicles.minByOrNull { it.id } }
        .filterNotNull()
        .flatMapLatest { vehicle -> fuelRepository.observeByVehicle(vehicle.id) }
        .map { entries -> fuelListItems(entries, FrenchFormat.currentYear(clock)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
