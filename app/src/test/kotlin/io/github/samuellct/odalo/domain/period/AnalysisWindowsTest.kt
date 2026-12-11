package io.github.samuellct.odalo.domain.period

import io.github.samuellct.odalo.domain.model.AnalysisPeriod.CALENDAR_YEAR
import io.github.samuellct.odalo.domain.model.AnalysisPeriod.INSURANCE_YEAR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AnalysisWindowsTest {
    private fun date(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day)

    private fun window(start: LocalDate, end: LocalDate) = DateWindow(start, end)

    private val july15 = date(2020, 7, 15)
    private val insurance = AnalysisWindows.of(INSURANCE_YEAR, july15)

    @Test
    fun `a calendar year runs from January 1 to December 31`() {
        val calendar = AnalysisWindows.of(CALENDAR_YEAR, july15)
        val expected = window(date(2026, 1, 1), date(2026, 12, 31))
        assertEquals(expected, calendar.containing(date(2026, 1, 1)))
        assertEquals(expected, calendar.containing(date(2026, 12, 31)))
        assertEquals(window(date(2027, 1, 1), date(2027, 12, 31)), calendar.containing(date(2027, 1, 1)))
    }

    @Test
    fun `an insurance year runs from the anniversary to the day before the next one`() {
        val expected = window(date(2026, 7, 15), date(2027, 7, 14))
        assertEquals(expected, insurance.containing(date(2026, 7, 15)))
        assertEquals(expected, insurance.containing(date(2026, 12, 31)))
        assertEquals(expected, insurance.containing(date(2027, 1, 1)))
        assertEquals(expected, insurance.containing(date(2027, 7, 14)))
    }

    @Test
    fun `the day before the anniversary closes the previous insurance year`() {
        assertEquals(window(date(2025, 7, 15), date(2026, 7, 14)), insurance.containing(date(2026, 7, 14)))
    }

    @Test
    fun `an anniversary on February 29 starts on February 28 in common years`() {
        val leapDay = AnalysisWindows.of(INSURANCE_YEAR, date(2024, 2, 29))
        assertEquals(window(date(2027, 2, 28), date(2028, 2, 28)), leapDay.containing(date(2027, 3, 1)))
        assertEquals(window(date(2028, 2, 29), date(2029, 2, 27)), leapDay.containing(date(2028, 2, 29)))
        assertEquals(window(date(2027, 2, 28), date(2028, 2, 28)), leapDay.containing(date(2028, 2, 28)))
        assertEquals(window(date(2026, 2, 28), date(2027, 2, 27)), leapDay.containing(date(2027, 2, 27)))
    }

    @Test
    fun `without an anniversary the insurance year falls back to the calendar year`() {
        val noDate = AnalysisWindows.of(INSURANCE_YEAR, null)
        assertEquals(CALENDAR_YEAR, noDate.period)
        assertEquals(window(date(2026, 1, 1), date(2026, 12, 31)), noDate.containing(date(2026, 7, 20)))
    }

    @Test
    fun `shifting moves by whole periods both ways`() {
        val current = insurance.containing(date(2026, 12, 11))
        assertEquals(window(date(2024, 7, 15), date(2025, 7, 14)), insurance.shift(current, -2))
        assertEquals(window(date(2027, 7, 15), date(2028, 7, 14)), insurance.shift(current, 1))
        assertEquals(current, insurance.shift(current, 0))
    }

    @Test
    fun `consecutive periods leave no day out and count none twice`() {
        listOf(
            AnalysisWindows.of(CALENDAR_YEAR, null),
            insurance,
            AnalysisWindows.of(INSURANCE_YEAR, date(2024, 2, 29)),
            AnalysisWindows.of(INSURANCE_YEAR, date(2019, 1, 1)),
        ).forEach { windows ->
            var current = windows.containing(date(2020, 1, 1))
            repeat(12) {
                val next = windows.shift(current, 1)
                assertEquals(current.endInclusive.plusDays(1), next.start)
                current = next
            }
        }
    }

    @Test
    fun `a new contract date recomputes every period from that date`() {
        // The contract moves from July 15 to March 1: the windows only follow the date in force.
        val before = AnalysisWindows.of(INSURANCE_YEAR, july15)
        val after = AnalysisWindows.of(INSURANCE_YEAR, date(2026, 3, 1))
        val today = date(2026, 12, 11)
        assertEquals(window(date(2026, 7, 15), date(2027, 7, 14)), before.containing(today))
        assertEquals(window(date(2026, 3, 1), date(2027, 2, 28)), after.containing(today))
        assertEquals(window(date(2025, 3, 1), date(2026, 2, 28)), after.shift(after.containing(today), -1))
    }

    @Test
    fun `a window contains its bounds and nothing outside`() {
        val year = window(date(2026, 7, 15), date(2027, 7, 14))
        assertTrue(date(2026, 7, 15) in year)
        assertTrue(date(2027, 7, 14) in year)
        assertFalse(date(2026, 7, 14) in year)
        assertFalse(date(2027, 7, 15) in year)
    }
}
