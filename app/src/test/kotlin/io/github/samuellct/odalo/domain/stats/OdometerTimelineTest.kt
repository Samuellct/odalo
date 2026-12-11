package io.github.samuellct.odalo.domain.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class OdometerTimelineTest {
    private fun day(day: Int, hour: Int = 0) = LocalDateTime.of(2026, 1, day, hour, 0)

    private val timeline = OdometerTimeline(
        listOf(OdometerReading(day(11), 1_200), OdometerReading(day(1), 1_000)),
    )

    @Test
    fun `the odometer is interpolated between two readings`() {
        assertEquals(1_100.0, timeline.at(day(6))!!, 1e-9)
        assertEquals(1_105.0, timeline.at(day(6, 6))!!, 1e-9)
        assertEquals(1_200.0, timeline.at(day(11))!!, 1e-9)
    }

    @Test
    fun `nothing is guessed outside the readings`() {
        assertNull(timeline.at(day(1).minusSeconds(1)))
        assertNull(timeline.at(day(12)))
        // Only the covered part of the span counts: 1 to 11 January.
        assertEquals(200.0, timeline.distanceKm(LocalDateTime.of(2025, 12, 1, 0, 0), day(20)), 1e-9)
        assertEquals(0.0, timeline.distanceKm(day(12), day(20)), 0.0)
    }

    @Test
    fun `an odometer typed lower than before counts as no distance`() {
        val typo = OdometerTimeline(listOf(OdometerReading(day(1), 5_000), OdometerReading(day(2), 4_000)))
        assertEquals(0.0, typo.distanceKm(day(1), day(2)), 0.0)
    }

    @Test
    fun `two readings at the same moment do not divide by zero`() {
        val twice = OdometerTimeline(
            listOf(OdometerReading(day(1), 1_000), OdometerReading(day(1), 1_010), OdometerReading(day(3), 1_050)),
        )
        assertEquals(1_030.0, twice.at(day(2))!!, 1e-9)
        assertEquals(0.0, OdometerTimeline(emptyList()).distanceKm(day(1), day(2)), 0.0)
    }
}
