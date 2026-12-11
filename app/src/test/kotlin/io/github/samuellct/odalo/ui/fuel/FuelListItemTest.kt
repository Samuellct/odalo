package io.github.samuellct.odalo.ui.fuel

import io.github.samuellct.odalo.domain.consumption.FillConsumption
import io.github.samuellct.odalo.domain.consumption.NoConsumptionReason
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class FuelListItemTest {
    private fun fill(id: Long, date: LocalDateTime, odometerKm: Int) = FuelEntry(
        id = id,
        vehicleId = 1,
        dateTime = date,
        odometerKm = odometerKm,
        volumeMl = 40_000,
        unitPriceMilli = 1_700,
        totalCents = 6_800,
        fuelType = FuelType.GAZOLE,
        station = null,
        isFull = true,
        previousMissed = false,
    )

    private val entries = listOf(
        fill(1, LocalDateTime.of(2025, 11, 20, 9, 0), 10_000),
        fill(2, LocalDateTime.of(2025, 12, 28, 9, 0), 10_600),
        fill(3, LocalDateTime.of(2026, 1, 15, 9, 0), 11_200),
    )

    @Test
    fun `fill-ups come newest first with a heading for past years only`() {
        val items = fuelListItems(entries, currentYear = 2026)
        assertEquals(
            listOf("fill 3", "year 2025", "fill 2", "fill 1"),
            items.map {
                when (it) {
                    is FuelListItem.Year -> "year ${it.year}"
                    is FuelListItem.Fill -> "fill ${it.id}"
                }
            },
        )
    }

    @Test
    fun `the newest year gets a heading when it is not the current one`() {
        val items = fuelListItems(entries, currentYear = 2027)
        assertEquals(FuelListItem.Year(2026), items.first())
        assertEquals(2, items.count { it is FuelListItem.Year })
    }

    @Test
    fun `each fill-up carries its own consumption`() {
        val fills = fuelListItems(entries, currentYear = 2026).filterIsInstance<FuelListItem.Fill>()
        assertEquals(FillConsumption.Measured(volumeMl = 40_000, distanceKm = 600), fills.first().consumption)
        assertEquals(FillConsumption.Missing(NoConsumptionReason.FIRST_FULL), fills.last().consumption)
    }
}
