package io.github.samuellct.odalo.ui.fuel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.repository.FuelEntryRepository
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import io.github.samuellct.odalo.ui.navigation.FuelFormRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Adds a fill-up, or edits the one named by the route. */
@HiltViewModel
class FuelFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val fuelRepository: FuelEntryRepository,
    private val vehicleRepository: VehicleRepository,
    private val clock: Clock,
) : ViewModel() {
    private val entryId = savedStateHandle.toRoute<FuelFormRoute>().id

    val isNew: Boolean get() = entryId == 0L

    /** Null until the vehicle and, when editing, the stored fill-up have been read. */
    var form by mutableStateOf<FuelForm?>(null)
        private set

    /** Errors are shown only after a first save attempt, not while typing. */
    var showErrors by mutableStateOf(false)
        private set

    /** Warnings shown at the last save attempt: saving again with the same ones goes through. */
    var shownWarnings by mutableStateOf(emptySet<FuelFieldWarning>())
        private set

    private var vehicleId = 0L
    private var otherEntries = emptyList<FuelEntry>()

    init {
        viewModelScope.launch {
            val vehicle = vehicleRepository.observeAll().first().minBy { it.id }
            vehicleId = vehicle.id
            otherEntries = fuelRepository.observeByVehicle(vehicle.id).first().filter { it.id != entryId }
            form = if (isNew) {
                FuelForm.new(LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES), vehicle.fuelType)
            } else {
                fuelRepository.observe(entryId).first()?.let(FuelForm::from)
            }
        }
    }

    /** Odometer of the fill-up just before the one being typed, by date and time. */
    val previousOdometerKm: Int?
        get() = form?.let { current ->
            otherEntries.filter { it.dateTime < current.dateTime }.maxByOrNull { it.dateTime }?.odometerKm
        }

    fun update(transform: FuelForm.() -> FuelForm) {
        form = form?.transform()
    }

    /**
     * Saves the fill-up, then calls [onSaved]. With errors it only shows them; with new warnings it
     * shows them and waits for a second tap.
     */
    fun save(onSaved: () -> Unit) {
        val current = form ?: return
        val entry = current.toEntry(entryId, vehicleId)
        val warnings = current.warnings(previousOdometerKm)
        when {
            entry == null -> showErrors = true
            warnings.isNotEmpty() && warnings != shownWarnings -> shownWarnings = warnings
            else -> viewModelScope.launch {
                if (isNew) fuelRepository.add(entry) else fuelRepository.update(entry)
                onSaved()
            }
        }
    }

    /** Deletes the fill-up being edited, then calls [onDeleted]. */
    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            fuelRepository.observe(entryId).first()?.let { fuelRepository.delete(it) }
            onDeleted()
        }
    }
}
