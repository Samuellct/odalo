package io.github.samuellct.odalo.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.domain.repository.ExpenseRepository
import io.github.samuellct.odalo.domain.repository.FuelEntryRepository
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import io.github.samuellct.odalo.domain.stats.Dashboard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import javax.inject.Inject

/** The home screen's statistics over the last twelve months, recomputed when data or the day changes. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    vehicleRepository: VehicleRepository,
    fuelEntryRepository: FuelEntryRepository,
    expenseRepository: ExpenseRepository,
    clock: Clock,
) : ViewModel() {
    /** Null until the first read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val dashboard: StateFlow<Dashboard?> = vehicleRepository.observeAll()
        .map { vehicles -> vehicles.minByOrNull { it.id }?.id }
        .filterNotNull()
        .distinctUntilChanged()
        .flatMapLatest { vehicleId ->
            combine(
                fuelEntryRepository.observeByVehicle(vehicleId),
                expenseRepository.observeByVehicle(vehicleId),
                todayFlow(clock),
            ) { fills, expenses, today -> Dashboard.of(fills, expenses, today) }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
