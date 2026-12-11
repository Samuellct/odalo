package io.github.samuellct.odalo.domain.consumption

import io.github.samuellct.odalo.domain.consumption.FillConsumption.Measured
import io.github.samuellct.odalo.domain.consumption.FillConsumption.Missing
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class ConsumptionTest {
    /** The fill-up of [day] January 2026; its id is the day, so ids follow the date. */
    private fun fill(
        day: Int,
        odometerKm: Int,
        volumeMl: Int,
        isFull: Boolean = true,
        previousMissed: Boolean = false,
    ) = FuelEntry(
        id = day.toLong(),
        vehicleId = 1,
        dateTime = LocalDateTime.of(2026, 1, day, 12, 0),
        odometerKm = odometerKm,
        volumeMl = volumeMl,
        unitPriceMilli = 1_800,
        totalCents = volumeMl * 18 / 100,
        fuelType = FuelType.GAZOLE,
        station = null,
        isFull = isFull,
        previousMissed = previousMissed,
        photoPath = null,
    )

    private fun List<FuelEntry>.consumptions() = Consumption.perFillUp(this).map { it.consumption }

    @Test
    fun `the first full fill-up has no consumption, the next one measures the interval`() {
        val fills = listOf(fill(1, 10_000, 40_000), fill(10, 10_650, 41_200))
        assertEquals(
            listOf(Missing(NoConsumptionReason.FIRST_FULL), Measured(volumeMl = 41_200, distanceKm = 650)),
            fills.consumptions(),
        )
    }

    @Test
    fun `successive partial fill-ups add their litres to the next full one`() {
        val fills = listOf(
            fill(1, 1_000, 40_000),
            fill(5, 1_200, 15_000, isFull = false),
            fill(8, 1_400, 10_000, isFull = false),
            fill(12, 1_600, 20_000),
        )
        assertEquals(
            listOf(
                Missing(NoConsumptionReason.FIRST_FULL),
                Missing(NoConsumptionReason.PARTIAL),
                Missing(NoConsumptionReason.PARTIAL),
                Measured(volumeMl = 45_000, distanceKm = 600),
            ),
            fills.consumptions(),
        )
    }

    @Test
    fun `an interval with a missed fill-up is excluded, the next one counts again`() {
        val fills = listOf(
            fill(1, 1_000, 40_000),
            fill(10, 2_300, 38_000, previousMissed = true),
            fill(20, 2_900, 39_000),
        )
        assertEquals(
            listOf(
                Missing(NoConsumptionReason.FIRST_FULL),
                Missing(NoConsumptionReason.PREVIOUS_MISSED),
                Measured(volumeMl = 39_000, distanceKm = 600),
            ),
            fills.consumptions(),
        )
    }

    @Test
    fun `a missed fill-up flagged on a partial one excludes the whole interval`() {
        val fills = listOf(
            fill(1, 1_000, 40_000),
            fill(5, 1_500, 20_000, isFull = false, previousMissed = true),
            fill(9, 1_900, 25_000),
        )
        assertEquals(
            listOf(
                Missing(NoConsumptionReason.FIRST_FULL),
                Missing(NoConsumptionReason.PARTIAL),
                Missing(NoConsumptionReason.PREVIOUS_MISSED),
            ),
            fills.consumptions(),
        )
    }

    @Test
    fun `without any full fill-up nothing is measured`() {
        val fills = listOf(
            fill(1, 1_000, 20_000, isFull = false),
            fill(5, 1_300, 15_000, isFull = false),
        )
        assertEquals(List(2) { Missing(NoConsumptionReason.PARTIAL) }, fills.consumptions())
        assertNull(Consumption.longTermAverage(fills))
        assertNull(Consumption.longTermAverage(emptyList()))
    }

    @Test
    fun `an odometer that does not go up gives no consumption`() {
        val fills = listOf(fill(1, 5_000, 40_000), fill(10, 4_900, 40_000), fill(20, 5_500, 39_000))
        assertEquals(
            listOf(
                Missing(NoConsumptionReason.FIRST_FULL),
                Missing(NoConsumptionReason.INVALID_DISTANCE),
                Measured(volumeMl = 39_000, distanceKm = 600),
            ),
            fills.consumptions(),
        )
    }

    @Test
    fun `fill-ups are taken in date order whatever the input order`() {
        val fills = listOf(fill(10, 10_650, 41_200), fill(1, 10_000, 40_000))
        assertEquals(listOf(1L, 10L), Consumption.perFillUp(fills).map { it.entry.id })
    }

    @Test
    fun `the long-term average is bounded by the first and last full fill-ups`() {
        val fills = listOf(
            fill(1, 1_000, 40_000), // first full: its litres are left out
            fill(4, 1_300, 18_000, isFull = false),
            fill(8, 1_600, 21_000), // day 1 to day 8: 39 L over 600 km
            fill(12, 2_800, 35_000, previousMissed = true), // day 8 to day 12 excluded
            fill(16, 3_300, 30_000), // day 12 to day 16: 30 L over 500 km
            fill(20, 3_500, 12_000, isFull = false), // partial after the last full: left out
        )
        assertEquals(Measured(volumeMl = 69_000, distanceKm = 1_100), Consumption.longTermAverage(fills))
    }

    @Test
    fun `the long-term average keeps only intervals inside the period`() {
        val fills = listOf(
            fill(1, 1_000, 40_000),
            fill(10, 1_600, 39_000),
            fill(20, 2_100, 31_000),
            fill(30, 2_700, 40_000),
        )
        val average = Consumption.longTermAverage(
            fills,
            from = LocalDateTime.of(2026, 1, 10, 0, 0),
            to = LocalDateTime.of(2026, 1, 25, 0, 0),
        )
        assertEquals(Measured(volumeMl = 31_000, distanceKm = 500), average)
    }
}
