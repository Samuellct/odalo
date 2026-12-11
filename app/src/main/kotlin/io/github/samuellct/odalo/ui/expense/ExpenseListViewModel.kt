package io.github.samuellct.odalo.ui.expense

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.data.photo.ExpensePhotos
import io.github.samuellct.odalo.domain.repository.ExpenseRepository
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import io.github.samuellct.odalo.ui.period.AnalysisPeriodSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** The expenses of the period on screen; it opens on the current period of the chosen kind. */
@HiltViewModel
class ExpenseListViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    vehicleRepository: VehicleRepository,
    private val expenseRepository: ExpenseRepository,
    periodSource: AnalysisPeriodSource,
    private val photos: ExpensePhotos,
    clock: Clock,
) : ViewModel() {
    /** Periods away from the current one: 0 is the current period, -1 the one before. */
    private val offset: StateFlow<Int> = savedStateHandle.getStateFlow(OFFSET_KEY, 0)

    /** The period setting the offset was counted in; another setting starts again from 0. */
    private val offsetWindows: StateFlow<String?> = savedStateHandle.getStateFlow(WINDOWS_KEY, null)

    /** Offset and windows of the period on screen, as last computed. */
    private var shown: Pair<Int, String>? = null

    /** Null until the first read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val view: StateFlow<ExpensePeriodView?> = combine(
        vehicleRepository.observeAll()
            .map { vehicles -> vehicles.minByOrNull { it.id } }
            .filterNotNull()
            .flatMapLatest { vehicle -> expenseRepository.observeByVehicle(vehicle.id) },
        periodSource.setting,
        combine(offset, offsetWindows, ::Pair),
    ) { expenses, setting, (steps, stepsWindows) ->
        val applied = if (stepsWindows == setting.windowsKey) steps else 0
        shown = applied to setting.windowsKey
        expensePeriodView(expenses, setting.windows, LocalDate.now(clock), applied)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        // Photos left by an interrupted save or a closed form, deleted once per visit of the tab.
        viewModelScope.launch(Dispatchers.IO) { photos.purgeOrphans(expenseRepository.photoPaths()) }
        // A new period setting starts again from its current period, and forgets the old offset.
        viewModelScope.launch {
            periodSource.setting.collect { setting ->
                if (offsetWindows.value != setting.windowsKey) {
                    savedStateHandle[WINDOWS_KEY] = setting.windowsKey
                    savedStateHandle[OFFSET_KEY] = 0
                }
            }
        }
    }

    fun previous() = move(-1)

    fun next() = move(1)

    private fun move(step: Int) {
        val (steps, windows) = shown ?: return
        savedStateHandle[WINDOWS_KEY] = windows
        savedStateHandle[OFFSET_KEY] = steps + step
    }

    private companion object {
        const val OFFSET_KEY = "offset"
        const val WINDOWS_KEY = "offsetWindows"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
