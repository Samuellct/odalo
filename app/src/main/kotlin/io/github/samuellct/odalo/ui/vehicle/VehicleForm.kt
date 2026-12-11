package io.github.samuellct.odalo.ui.vehicle

import io.github.samuellct.odalo.domain.model.FuelType
import io.github.samuellct.odalo.domain.model.Vehicle
import io.github.samuellct.odalo.ui.format.FrenchNumbers
import io.github.samuellct.odalo.ui.format.NumberInput
import java.time.LocalDate

enum class VehicleFieldError {
    NAME_REQUIRED,
    FUEL_REQUIRED,
    TANK_INVALID,
}

/** What the vehicle form holds while it is being typed. The tank is kept as typed text. */
data class VehicleForm(
    val name: String = "",
    val fuelType: FuelType? = null,
    val tankLitres: String = "",
    val insuranceAnniversary: LocalDate? = null,
) {
    /** One error per invalid field; empty when the form can be saved. */
    fun errors(): Set<VehicleFieldError> = buildSet {
        if (name.isBlank()) add(VehicleFieldError.NAME_REQUIRED)
        if (fuelType == null) add(VehicleFieldError.FUEL_REQUIRED)
        if (tankMillilitres() == null) add(VehicleFieldError.TANK_INVALID)
    }

    /** The vehicle to store, or null while the form has errors. [id] is 0 for a new vehicle. */
    fun toVehicle(id: Long): Vehicle? {
        val fuel = fuelType
        val tank = tankMillilitres()
        return if (name.isBlank() || fuel == null || tank == null) {
            null
        } else {
            Vehicle(
                id = id,
                name = name.trim(),
                fuelType = fuel,
                tankCapacityMl = tank,
                insuranceAnniversary = insuranceAnniversary,
            )
        }
    }

    private fun tankMillilitres(): Int? =
        NumberInput.parseLitres(tankLitres)?.takeIf { it in MIN_TANK_ML..MAX_TANK_ML }

    companion object {
        const val MIN_TANK_ML = 1_000

        /** No car tank holds more; a larger value is a typing mistake. */
        const val MAX_TANK_ML = 200_000

        fun from(vehicle: Vehicle) = VehicleForm(
            name = vehicle.name,
            fuelType = vehicle.fuelType,
            tankLitres = FrenchNumbers.litres(vehicle.tankCapacityMl),
            insuranceAnniversary = vehicle.insuranceAnniversary,
        )
    }
}
