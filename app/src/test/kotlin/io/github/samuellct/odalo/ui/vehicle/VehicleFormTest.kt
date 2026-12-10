package io.github.samuellct.odalo.ui.vehicle

import io.github.samuellct.odalo.domain.model.FuelType
import io.github.samuellct.odalo.domain.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VehicleFormTest {
    private val valid = VehicleForm(
        name = "  Clio IV ",
        fuelType = FuelType.SP95_E10,
        tankLitres = "45",
        insuranceAnniversary = LocalDate.of(2026, 7, 15),
    )

    @Test
    fun `a complete form has no error and gives the vehicle to store`() {
        assertTrue(valid.errors().isEmpty())
        val expected = Vehicle(
            id = 3,
            name = "Clio IV",
            fuelType = FuelType.SP95_E10,
            tankCapacityMl = 45_000,
            insuranceAnniversary = LocalDate.of(2026, 7, 15),
        )
        assertEquals(expected, valid.toVehicle(id = 3))
    }

    @Test
    fun `the insurance date is optional`() {
        assertTrue(valid.copy(insuranceAnniversary = null).errors().isEmpty())
    }

    @Test
    fun `an empty form reports every required field`() {
        assertEquals(
            setOf(VehicleFieldError.NAME_REQUIRED, VehicleFieldError.FUEL_REQUIRED, VehicleFieldError.TANK_INVALID),
            VehicleForm().errors(),
        )
        assertNull(VehicleForm().toVehicle(id = 0))
    }

    @Test
    fun `a blank name is an error`() {
        assertEquals(setOf(VehicleFieldError.NAME_REQUIRED), valid.copy(name = "   ").errors())
    }

    @Test
    fun `a tank outside 1 to 200 litres is refused`() {
        assertTrue(valid.copy(tankLitres = "1").errors().isEmpty())
        assertTrue(valid.copy(tankLitres = "200").errors().isEmpty())
        assertEquals(setOf(VehicleFieldError.TANK_INVALID), valid.copy(tankLitres = "0,5").errors())
        assertEquals(setOf(VehicleFieldError.TANK_INVALID), valid.copy(tankLitres = "200,5").errors())
    }

    @Test
    fun `a stored vehicle fills the form back`() {
        val stored = Vehicle(
            id = 1,
            name = "Clio IV",
            fuelType = FuelType.GAZOLE,
            tankCapacityMl = 45_500,
            insuranceAnniversary = null,
        )
        assertEquals(VehicleForm("Clio IV", FuelType.GAZOLE, "45,5", null), VehicleForm.from(stored))
        assertEquals(stored, VehicleForm.from(stored).toVehicle(id = 1))
    }
}
