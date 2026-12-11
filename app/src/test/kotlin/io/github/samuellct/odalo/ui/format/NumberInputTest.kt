package io.github.samuellct.odalo.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberInputTest {
    @Test
    fun `litres accept a comma or a dot and keep up to three decimals`() {
        assertEquals(45_000, NumberInput.parseLitres("45"))
        assertEquals(45_500, NumberInput.parseLitres("45,5"))
        assertEquals(45_500, NumberInput.parseLitres(" 45.5 "))
        assertEquals(41_205, NumberInput.parseLitres("41,205"))
    }

    @Test
    fun `invalid litres are refused`() {
        assertNull(NumberInput.parseLitres(""))
        assertNull(NumberInput.parseLitres("abc"))
        assertNull(NumberInput.parseLitres("0"))
        assertNull(NumberInput.parseLitres("-3"))
        assertNull(NumberInput.parseLitres("45,1234"))
        assertNull(NumberInput.parseLitres("4 5"))
    }

    @Test
    fun `typed money, prices and odometers are parsed or refused`() {
        assertEquals(6_959, NumberInput.parseEuros("69,59"))
        assertEquals(7_000, NumberInput.parseEuros("70"))
        assertNull(NumberInput.parseEuros("69,595"))
        assertEquals(1_689, NumberInput.parseUnitPrice("1.689"))
        assertNull(NumberInput.parseUnitPrice("0"))
        assertEquals(84_312, NumberInput.parseKm("84 312"))
        assertEquals(84_312, NumberInput.parseKm("84\u202F312"))
        assertEquals(0, NumberInput.parseKm("0"))
        assertNull(NumberInput.parseKm("84,3"))
        assertNull(NumberInput.parseKm("-5"))
        assertNull(NumberInput.parseKm(""))
        assertNull(NumberInput.parseLitres("99999999"))
    }
}
