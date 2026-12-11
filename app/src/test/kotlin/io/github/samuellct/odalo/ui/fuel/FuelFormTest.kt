package io.github.samuellct.odalo.ui.fuel

import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FuelFormTest {
    private val now = LocalDateTime.of(2026, 12, 4, 14, 32)
    private val blank = FuelForm.new(now, FuelType.SP95_E10).copy(odometer = "84 312")

    private fun FuelForm.typed(vararg amounts: Pair<AmountField, String>) =
        amounts.fold(this) { form, (field, value) -> form.withAmount(field, value) }

    @Test
    fun `litres and price give the total, rounded to the cent`() {
        val form = blank.typed(AmountField.LITRES to "41,20", AmountField.UNIT_PRICE to "1,689")
        assertEquals("69,59", form.total)
        assertEquals(AmountField.TOTAL, form.computed)
    }

    @Test
    fun `total and litres give the price per litre`() {
        val form = blank.typed(AmountField.TOTAL to "69,59", AmountField.LITRES to "41,2")
        assertEquals("1,689", form.unitPrice)
        assertEquals(AmountField.UNIT_PRICE, form.computed)
    }

    @Test
    fun `total and price give the litres, to the centilitre`() {
        val form = blank.typed(AmountField.TOTAL to "69,59", AmountField.UNIT_PRICE to "1.689")
        assertEquals("41,2", form.litres)
        assertEquals(AmountField.LITRES, form.computed)
    }

    @Test
    fun `the computed amount follows the typed ones`() {
        val form = blank.typed(
            AmountField.LITRES to "41,20",
            AmountField.UNIT_PRICE to "1,689",
            AmountField.LITRES to "40",
        )
        assertEquals("67,56", form.total)
    }

    @Test
    fun `typing into the computed amount makes all three typed`() {
        val form = blank.typed(
            AmountField.LITRES to "41,20",
            AmountField.UNIT_PRICE to "1,689",
            AmountField.TOTAL to "65,00",
        )
        assertNull(form.computed)
        assertEquals("65,00", form.total)
        assertEquals(setOf(FuelFieldWarning.TOTAL_MISMATCH), form.warnings(previousOdometerKm = null))
    }

    @Test
    fun `a one-cent gap between the three amounts is accepted`() {
        val form = blank.typed(
            AmountField.LITRES to "41,20",
            AmountField.UNIT_PRICE to "1,689",
            AmountField.TOTAL to "69,60",
        )
        assertTrue(form.warnings(previousOdometerKm = null).isEmpty())
    }

    @Test
    fun `an emptied amount is not filled back at once`() {
        val form = blank.typed(
            AmountField.LITRES to "41,20",
            AmountField.UNIT_PRICE to "1,689",
            AmountField.TOTAL to "69,59",
            AmountField.TOTAL to "",
        )
        assertEquals("", form.total)
        assertEquals(6_959, form.toEntry(id = 0, vehicleId = 1)?.totalCents)
    }

    @Test
    fun `an odometer below the previous fill-up is a warning, not an error`() {
        val form = blank.typed(AmountField.LITRES to "41,20", AmountField.UNIT_PRICE to "1,689")
        assertEquals(setOf(FuelFieldWarning.ODOMETER_BELOW_PREVIOUS), form.warnings(previousOdometerKm = 84_313))
        assertTrue(form.warnings(previousOdometerKm = 84_312).isEmpty())
        assertTrue(form.errors().isEmpty())
    }

    @Test
    fun `missing or invalid fields are errors`() {
        assertEquals(
            setOf(FuelFieldError.ODOMETER_INVALID, FuelFieldError.AMOUNTS_MISSING),
            FuelForm.new(now, FuelType.GAZOLE).typed(AmountField.LITRES to "41,20").errors(),
        )
        assertEquals(
            setOf(FuelFieldError.UNIT_PRICE_INVALID),
            blank.typed(AmountField.LITRES to "41,20", AmountField.UNIT_PRICE to "1,6895").errors(),
        )
        assertEquals(
            setOf(FuelFieldError.ODOMETER_INVALID, FuelFieldError.AMOUNTS_MISSING),
            blank.copy(odometer = "84,5").errors(),
        )
        assertEquals(
            setOf(FuelFieldError.FUEL_REQUIRED),
            blank.copy(fuelType = null).typed(AmountField.LITRES to "41,2", AmountField.TOTAL to "69,59").errors(),
        )
    }

    @Test
    fun `a complete form gives the fill-up to store`() {
        val form = blank.copy(station = "  Leclerc ", isFull = false)
            .typed(AmountField.LITRES to "41,20", AmountField.UNIT_PRICE to "1,689")
        val expected = FuelEntry(
            id = 0,
            vehicleId = 1,
            dateTime = now,
            odometerKm = 84_312,
            volumeMl = 41_200,
            unitPriceMilli = 1_689,
            totalCents = 6_959,
            fuelType = FuelType.SP95_E10,
            station = "Leclerc",
            isFull = false,
            previousMissed = false,
        )
        assertEquals(expected, form.toEntry(id = 0, vehicleId = 1))
    }

    @Test
    fun `a stored fill-up fills the form back unchanged`() {
        val stored = FuelEntry(
            id = 4,
            vehicleId = 1,
            dateTime = now,
            odometerKm = 84_312,
            volumeMl = 41_205,
            unitPriceMilli = 1_689,
            totalCents = 6_960,
            fuelType = FuelType.SP98,
            station = null,
            isFull = true,
            previousMissed = true,
        )
        val form = FuelForm.from(stored)
        assertEquals("41,205", form.litres)
        assertEquals("84\u202F312", form.odometer)
        assertEquals(stored, form.toEntry(id = 4, vehicleId = 1))
    }

    @Test
    fun `correcting the litres of a stored fill-up updates its total`() {
        val stored = FuelEntry(
            id = 4,
            vehicleId = 1,
            dateTime = now,
            odometerKm = 81_600,
            volumeMl = 45_000,
            unitPriceMilli = 1_750,
            totalCents = 7_875,
            fuelType = FuelType.SP95_E10,
            station = null,
            isFull = true,
            previousMissed = false,
        )
        val form = FuelForm.from(stored).withAmount(AmountField.LITRES, "46")
        assertEquals("80,50", form.total)
        assertTrue(form.warnings(previousOdometerKm = null).isEmpty())
    }

    @Test
    fun `a stored total that differs from litres times price stays as typed`() {
        val stored = FuelEntry(
            id = 5,
            vehicleId = 1,
            dateTime = now,
            odometerKm = 81_600,
            volumeMl = 45_000,
            unitPriceMilli = 1_750,
            totalCents = 7_500,
            fuelType = FuelType.SP95_E10,
            station = null,
            isFull = true,
            previousMissed = false,
        )
        assertNull(FuelForm.from(stored).computed)
    }

    @Test
    fun `the derived amounts round half up`() {
        assertEquals(1, FuelForm.totalFrom(volumeMl = 5, unitPriceMilli = 1_000))
        assertEquals(0, FuelForm.totalFrom(volumeMl = 4, unitPriceMilli = 1_000))
        assertEquals(1_689, FuelForm.unitPriceFrom(totalCents = 6_959, volumeMl = 41_200))
        assertEquals(41_200, FuelForm.litresFrom(totalCents = 6_959, unitPriceMilli = 1_689))
    }
}
