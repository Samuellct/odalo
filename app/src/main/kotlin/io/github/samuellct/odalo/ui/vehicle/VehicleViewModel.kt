package io.github.samuellct.odalo.ui.vehicle

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.samuellct.odalo.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Creates the vehicle on first launch, edits it afterwards. */
@HiltViewModel
class VehicleViewModel @Inject constructor(
    private val repository: VehicleRepository,
) : ViewModel() {
    var form by mutableStateOf(VehicleForm())
        private set

    /** False until the stored vehicle, if any, has been read into the form. */
    var loaded by mutableStateOf(false)
        private set

    /** Errors are shown only after a first save attempt, not while typing. */
    var showErrors by mutableStateOf(false)
        private set

    private var vehicleId = 0L

    init {
        viewModelScope.launch {
            repository.observeAll().first().minByOrNull { it.id }?.let {
                vehicleId = it.id
                form = VehicleForm.from(it)
            }
            loaded = true
        }
    }

    fun update(transform: VehicleForm.() -> VehicleForm) {
        form = form.transform()
    }

    /** Saves the vehicle, then calls [onSaved]. Does nothing but show the errors when the form is invalid. */
    fun save(onSaved: () -> Unit) {
        val vehicle = form.toVehicle(vehicleId)
        if (vehicle == null) {
            showErrors = true
            return
        }
        viewModelScope.launch {
            if (vehicleId == 0L) vehicleId = repository.add(vehicle) else repository.update(vehicle)
            onSaved()
        }
    }
}
