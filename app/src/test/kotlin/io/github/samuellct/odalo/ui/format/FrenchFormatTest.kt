package io.github.samuellct.odalo.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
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
    fun `litres accept a comma or a dot and keep up to three decimals`() {
        assertEquals(45_000, FrenchFormat.parseLitres("45"))
        assertEquals(45_500, FrenchFormat.parseLitres("45,5"))
        assertEquals(45_500, FrenchFormat.parseLitres(" 45.5 "))
        assertEquals(41_205, FrenchFormat.parseLitres("41,205"))
    }

    @Test
    fun `invalid litres are refused`() {
        assertNull(FrenchFormat.parseLitres(""))
        assertNull(FrenchFormat.parseLitres("abc"))
        assertNull(FrenchFormat.parseLitres("0"))
        assertNull(FrenchFormat.parseLitres("-3"))
        assertNull(FrenchFormat.parseLitres("45,1234"))
        assertNull(FrenchFormat.parseLitres("4 5"))
    }

    @Test
    fun `litres are shown with a decimal comma and no trailing zeros`() {
        assertEquals("45", FrenchFormat.litres(45_000))
        assertEquals("45,5", FrenchFormat.litres(45_500))
        assertEquals("41,205", FrenchFormat.litres(41_205))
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
}
