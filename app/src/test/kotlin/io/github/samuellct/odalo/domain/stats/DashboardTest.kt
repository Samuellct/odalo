package io.github.samuellct.odalo.domain.stats

import io.github.samuellct.odalo.domain.consumption.FillConsumption.Measured
import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * A fixed data set computed by hand. The car drives 20 km a day between every two readings, so
 * the odometer at any midnight is a whole number:
 * 22/12/2025 10 000 km, 01/01 10 200, 11/01 10 400, 01/02 10 820, 11/02 11 020, 01/03 11 380,
 * 01/03 noon 11 390 (expense), 14/03 11 640.
 */
class DashboardTest {
    private val today = LocalDate.of(2026, 12, 11)

    private fun fill(id: Long, date: LocalDate, odometerKm: Int, volumeMl: Int, previousMissed: Boolean = false) =
        FuelEntry(
            id = id,
            vehicleId = 1,
            dateTime = date.atStartOfDay(),
            odometerKm = odometerKm,
            volumeMl = volumeMl,
            unitPriceMilli = 1_800,
            totalCents = volumeMl * 18 / 100,
            fuelType = FuelType.SP95_E10,
            station = null,
            isFull = true,
            previousMissed = previousMissed,
        )

    private fun expense(id: Long, date: LocalDate, cents: Int, category: ExpenseCategory, odometerKm: Int? = null) =
        Expense(
            id = id,
            vehicleId = 1,
            date = date,
            amountCents = cents,
            category = category,
            odometerKm = odometerKm,
            note = null,
            photoPath = null,
        )

    private val fills = listOf(
        // Before the window: its interval with the next fill-up starts outside and is left out.
        fill(1, LocalDate.of(2025, 12, 22), 10_000, 40_000),
        fill(2, LocalDate.of(2026, 1, 11), 10_400, 40_000),
        // 620 km, 31 L: 5,0 L/100.
        fill(3, LocalDate.of(2026, 2, 11), 11_020, 31_000),
        // 620 km, 43,4 L: 7,0 L/100.
        fill(4, LocalDate.of(2026, 3, 14), 11_640, 43_400),
    )

    private val expenses = listOf(
        expense(10, LocalDate.of(2025, 11, 1), 5_000, ExpenseCategory.GARAGE_SERVICE),
        expense(11, LocalDate.of(2026, 2, 1), 12_000, ExpenseCategory.INSURANCE),
        expense(12, LocalDate.of(2026, 3, 1), 1_500, ExpenseCategory.CLEANING, odometerKm = 11_390),
        expense(13, LocalDate.of(2026, 3, 10), 3_000, ExpenseCategory.CLEANING),
    )

    private val dashboard = Dashboard.of(fills, expenses, today)

    @Test
    fun `the window covers the twelve months up to today`() {
        assertEquals(YearMonth.of(2026, 1), dashboard.months.months.first())
        assertEquals(YearMonth.of(2026, 12), dashboard.months.months.last())
        assertEquals(12, dashboard.months.months.size)
        assertEquals(LocalDate.of(2026, 1, 1), dashboard.months.window.start)
        assertEquals(today, dashboard.months.window.endInclusive)
    }

    @Test
    fun `on the first of January the window starts in February of the year before`() {
        val months = RollingMonths.endingAt(LocalDate.of(2027, 1, 1))
        assertEquals(YearMonth.of(2026, 2), months.months.first())
        assertEquals(YearMonth.of(2027, 1), months.months.last())
        assertEquals(LocalDate.of(2026, 2, 1), months.window.start)
    }

    @Test
    fun `the average only counts intervals inside the window`() {
        // (31 000 + 43 400) mL over (620 + 620) km = 6,0 L/100.
        assertEquals(Measured(volumeMl = 74_400, distanceKm = 1_240), dashboard.averageConsumption)
        assertEquals(
            listOf(Measured(31_000, 620), Measured(43_400, 620)),
            dashboard.consumptionPoints.map { it.value },
        )
        assertEquals(LocalDateTime.of(2026, 2, 11, 0, 0), dashboard.consumptionPoints.first().at)
    }

    @Test
    fun `an interval after a missed fill-up is left out of the average`() {
        val withMiss = fills.dropLast(1) + fill(4, LocalDate.of(2026, 3, 14), 11_640, 43_400, previousMissed = true)
        assertEquals(Measured(31_000, 620), Dashboard.of(withMiss, expenses, today).averageConsumption)
    }

    @Test
    fun `month costs split fuel and expenses`() {
        val byMonth = dashboard.monthCosts.associateBy { it.month.monthValue }
        assertEquals(MonthCost(YearMonth.of(2026, 1), 7_200, 0), byMonth[1])
        assertEquals(MonthCost(YearMonth.of(2026, 2), 5_580, 12_000), byMonth[2])
        assertEquals(MonthCost(YearMonth.of(2026, 3), 7_812, 4_500), byMonth[3])
        assertEquals(0L, byMonth[12]!!.totalCents)
        assertEquals(12, dashboard.monthCosts.size)
    }

    @Test
    fun `kilometres per month come from the interpolated odometer`() {
        val km = dashboard.monthDistances.map { it.km }
        // January 10 820 - 10 200, February 11 380 - 10 820, March 11 640 - 11 380, then no reading.
        assertEquals(listOf(620.0, 560.0, 260.0) + List(9) { 0.0 }, km)
        assertEquals(1_440.0, dashboard.distanceKm, 1e-9)
    }

    @Test
    fun `totals and cost per km over the window`() {
        assertEquals(20_592L, dashboard.fuelCents)
        assertEquals(16_500L, dashboard.expenseCents)
        assertEquals(37_092L, dashboard.totalCents)
        // 370,92 euros over 1 440 km, and 205,92 euros of fuel.
        assertEquals(0.257583, dashboard.totalCostPerKm!!.eurosPerKm, 1e-6)
        assertEquals(0.143, dashboard.fuelCostPerKm!!.eurosPerKm, 1e-9)
    }

    @Test
    fun `categories are sorted largest first with their share`() {
        assertEquals(
            listOf(
                CategoryTotal(ExpenseCategory.INSURANCE, 12_000, 727),
                CategoryTotal(ExpenseCategory.CLEANING, 4_500, 273),
            ),
            dashboard.categoryTotals,
        )
    }

    @Test
    fun `series keep the points inside the window`() {
        assertEquals(listOf(1_800, 1_800, 1_800), dashboard.unitPricePoints.map { it.value })
        assertEquals(listOf(10_400, 11_020, 11_390, 11_640), dashboard.odometerPoints.map { it.value })
    }

    @Test
    fun `the latest events mix fill-ups and expenses, newest first`() {
        assertEquals(
            listOf(RecentEvent.Fill(fills[3]), RecentEvent.Spend(expenses[3]), RecentEvent.Spend(expenses[2])),
            dashboard.latestEvents,
        )
    }

    @Test
    fun `without data everything is empty or null`() {
        val empty = Dashboard.of(emptyList(), emptyList(), today)
        assertNull(empty.averageConsumption)
        assertNull(empty.totalCostPerKm)
        assertEquals(0.0, empty.distanceKm, 0.0)
        assertEquals(emptyList<CategoryTotal>(), empty.categoryTotals)
        assertEquals(emptyList<RecentEvent>(), empty.latestEvents)
    }
}
