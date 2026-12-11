package io.github.samuellct.odalo.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class FrenchStatsTest {
    @Test
    fun `statistics group thousands, round per km costs and shares`() {
        assertEquals("1\u202F812,47", FrenchStats.amount(181_247))
        assertEquals("0,00", FrenchStats.amount(0))
        assertEquals("0,26", FrenchStats.eurosPerKm(0.257583))
        assertEquals("61\u202F%", FrenchStats.percent(612))
        assertEquals("5\u202F%", FrenchStats.percent(45))
        assertEquals("12\u202F034", FrenchStats.kmRounded(12_033.5))
    }
}
