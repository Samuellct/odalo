package io.github.samuellct.odalo.ui.format

import io.github.samuellct.odalo.domain.period.DateWindow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class FrenchFormatTest {
    private val paris = ZoneId.of("Europe/Paris")

    @Test
    fun `dates use day, month, year with slashes`() {
        assertEquals("15/07/2026", FrenchFormat.date(LocalDate.of(2026, 7, 15)))
        assertEquals("01/01/2027", FrenchFormat.date(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `months have a short date, a name and an initial`() {
        assertEquals("04 déc.", FrenchFormat.dayShortMonth(LocalDate.of(2026, 12, 4)))
        assertEquals("15 juil.", FrenchFormat.dayShortMonth(LocalDate.of(2026, 7, 15)))
        assertEquals("août", FrenchMonths.name(java.time.YearMonth.of(2026, 8)))
        assertEquals("Février", FrenchMonths.nameCapitalized(java.time.YearMonth.of(2026, 2)))
        assertEquals("S", FrenchMonths.initial(java.time.YearMonth.of(2026, 9)))
    }

    @Test
    fun `a calendar year shows as its number, any other window as its two dates`() {
        assertEquals("2026", FrenchFormat.window(DateWindow(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31))))
        assertEquals(
            "15/07/2026 au 14/07/2027",
            FrenchFormat.window(DateWindow(LocalDate.of(2026, 7, 15), LocalDate.of(2027, 7, 14))),
        )
        assertEquals(
            "01/01/2028 au 30/12/2028",
            FrenchFormat.window(DateWindow(LocalDate.of(2028, 1, 1), LocalDate.of(2028, 12, 30))),
        )
    }

    @Test
    fun `date picker millis map to the same calendar date in both directions`() {
        val date = LocalDate.of(2026, 7, 15)
        val millis = FrenchFormat.dateToDatePickerMillis(date)
        // The picker's value for 15/07/2026 is midnight UTC on that day.
        assertEquals(1_784_073_600_000L, millis)
        assertEquals(date, FrenchFormat.datePickerMillisToDate(millis))
    }

    @Test
    fun `date picker conversion does not depend on the phone's time zone`() {
        // Midnight UTC is still the previous evening in New York: reading the picker value
        // through a western zone would give 14/07. The helper must still return 15/07.
        val millis = FrenchFormat.dateToDatePickerMillis(LocalDate.of(2026, 7, 15))
        val throughNewYork = java.time.Instant.ofEpochMilli(millis).atZone(ZoneId.of("America/New_York")).toLocalDate()
        assertEquals(LocalDate.of(2026, 7, 14), throughNewYork)
        assertEquals(LocalDate.of(2026, 7, 15), FrenchFormat.datePickerMillisToDate(millis))
    }

    @Test
    fun `current year changes at midnight Paris time on January 1`() {
        val lastEvening = ZonedDateTime.of(2026, 12, 31, 23, 30, 0, 0, paris).toInstant()
        val firstNight = ZonedDateTime.of(2027, 1, 1, 0, 30, 0, 0, paris).toInstant()
        assertEquals(2026, FrenchFormat.currentYear(Clock.fixed(lastEvening, paris)))
        // 00:30 in Paris is still 23:30 on December 31 in UTC: the zone must be Paris, not UTC.
        assertEquals(2027, FrenchFormat.currentYear(Clock.fixed(firstNight, paris)))
    }

    @Test
    fun `current year is right across the summer time change`() {
        val afterChange = ZonedDateTime.of(2026, 3, 29, 3, 30, 0, 0, paris).toInstant()
        assertEquals(2026, FrenchFormat.currentYear(Clock.fixed(afterChange, paris)))
    }

    @Test
    fun `short dates and times follow French conventions`() {
        assertEquals("04/12", FrenchFormat.dayMonth(LocalDate.of(2026, 12, 4)))
        assertEquals("07:05", FrenchFormat.time(LocalTime.of(7, 5)))
        assertEquals("19:30", FrenchFormat.time(LocalTime.of(19, 30)))
    }
}
