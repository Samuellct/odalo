package io.github.samuellct.odalo.ui.expense

import io.github.samuellct.odalo.domain.model.AnalysisPeriod
import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import io.github.samuellct.odalo.domain.period.AnalysisWindows
import io.github.samuellct.odalo.domain.period.DateWindow
import io.github.samuellct.odalo.ui.period.PeriodSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExpensePeriodViewTest {
    private val today = LocalDate.of(2026, 12, 11)
    private val calendar = AnalysisWindows.of(AnalysisPeriod.CALENDAR_YEAR, null)
    private val insurance = AnalysisWindows.of(AnalysisPeriod.INSURANCE_YEAR, LocalDate.of(2020, 7, 15))

    private var nextId = 1L

    private fun expense(date: LocalDate, cents: Int) = Expense(
        id = nextId++,
        vehicleId = 1,
        date = date,
        amountCents = cents,
        category = ExpenseCategory.TOLL,
        odometerKm = null,
        note = null,
        photoPath = null,
    )

    // On both sides of the July 15 and January 1 bounds.
    private val expenses = listOf(
        expense(LocalDate.of(2025, 12, 31), 1_000),
        expense(LocalDate.of(2026, 1, 1), 2_000),
        expense(LocalDate.of(2026, 7, 14), 4_000),
        expense(LocalDate.of(2026, 7, 15), 8_000),
        expense(LocalDate.of(2026, 12, 11), 16_000),
    )

    @Test
    fun `the calendar year totals its own expenses, bounds included`() {
        val view = expensePeriodView(expenses, calendar, today, offset = 0)
        assertEquals(DateWindow(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)), view.window)
        assertEquals(30_000L, view.totalCents)
        assertEquals(listOf(16_000, 8_000, 4_000, 2_000), view.expenses.map { it.amountCents })
    }

    @Test
    fun `the insurance year cuts on the anniversary`() {
        assertEquals(24_000L, expensePeriodView(expenses, insurance, today, offset = 0).totalCents)
        assertEquals(7_000L, expensePeriodView(expenses, insurance, today, offset = -1).totalCents)
    }

    @Test
    fun `earlier periods are reachable while expenses exist before them`() {
        val current = expensePeriodView(expenses, calendar, today, offset = 0)
        assertTrue(current.hasPrevious)
        assertFalse(current.hasNext)
        val previous = expensePeriodView(expenses, calendar, today, offset = -1)
        assertEquals(1_000L, previous.totalCents)
        assertFalse(previous.hasPrevious)
        assertTrue(previous.hasNext)
    }

    @Test
    fun `an expense dated later than today opens the next period`() {
        val withFuture = expenses + expense(LocalDate.of(2027, 7, 20), 500)
        assertTrue(expensePeriodView(withFuture, calendar, today, offset = 0).hasNext)
        assertEquals(500L, expensePeriodView(withFuture, calendar, today, offset = 1).totalCents)
    }

    @Test
    fun `an empty period totals zero`() {
        val view = expensePeriodView(emptyList(), calendar, today, offset = 0)
        assertEquals(0L, view.totalCents)
        assertFalse(view.hasPrevious)
        assertFalse(view.hasNext)
    }

    @Test
    fun `the windows key changes with the kind of period and the anniversary day only`() {
        val calendarKey = PeriodSetting(AnalysisPeriod.CALENDAR_YEAR, LocalDate.of(2020, 7, 15)).windowsKey
        val july15 = PeriodSetting(AnalysisPeriod.INSURANCE_YEAR, LocalDate.of(2020, 7, 15)).windowsKey
        assertEquals(july15, PeriodSetting(AnalysisPeriod.INSURANCE_YEAR, LocalDate.of(2024, 7, 15)).windowsKey)
        assertTrue(july15 != calendarKey)
        assertTrue(july15 != PeriodSetting(AnalysisPeriod.INSURANCE_YEAR, LocalDate.of(2020, 3, 1)).windowsKey)
        // An insurance year without a date is a calendar year: same windows, same key.
        assertEquals(calendarKey, PeriodSetting(AnalysisPeriod.INSURANCE_YEAR, null).windowsKey)
    }
}
