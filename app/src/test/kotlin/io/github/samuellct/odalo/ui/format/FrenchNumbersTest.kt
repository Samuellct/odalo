package io.github.samuellct.odalo.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class FrenchNumbersTest {
    @Test
    fun `litres are shown with a decimal comma and no trailing zeros`() {
        assertEquals("45", FrenchNumbers.litres(45_000))
        assertEquals("45,5", FrenchNumbers.litres(45_500))
        assertEquals("41,205", FrenchNumbers.litres(41_205))
    }

    @Test
    fun `money, prices and volumes keep a fixed number of decimals`() {
        assertEquals("69,59", FrenchNumbers.euros(6_959))
        assertEquals("0,05", FrenchNumbers.euros(5))
        assertEquals("1,689", FrenchNumbers.unitPrice(1_689))
        assertEquals("1,700", FrenchNumbers.unitPrice(1_700))
        assertEquals("41,20", FrenchNumbers.litresTwoDecimals(41_200))
        assertEquals("41,21", FrenchNumbers.litresTwoDecimals(41_205))
    }

    @Test
    fun `kilometres group thousands with a narrow no-break space`() {
        assertEquals("84\u202F312", FrenchNumbers.km(84_312))
        assertEquals("950", FrenchNumbers.km(950))
        assertEquals("1\u202F000\u202F000", FrenchNumbers.km(1_000_000))
    }

    @Test
    fun `consumption is litres per 100 km rounded half up to one decimal`() {
        assertEquals("6,7", FrenchNumbers.consumption(volumeMl = 41_200, distanceKm = 612))
        assertEquals("6,5", FrenchNumbers.consumption(volumeMl = 39_000, distanceKm = 600))
        assertEquals("6,6", FrenchNumbers.consumption(volumeMl = 6_550, distanceKm = 100))
    }
}
