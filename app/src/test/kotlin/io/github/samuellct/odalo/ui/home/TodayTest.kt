package io.github.samuellct.odalo.ui.home

import io.github.samuellct.odalo.domain.stats.RollingMonths
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class TodayTest {
    private val paris = ZoneId.of("Europe/Paris")

    /** A clock that starts at [start] in Paris and moves with the test's virtual time. */
    private fun TestScope.clockFrom(start: LocalDateTime): Clock {
        val origin = start.atZone(paris).toInstant()
        return object : Clock() {
            override fun getZone(): ZoneId = paris

            override fun withZone(zone: ZoneId?): Clock = this

            override fun instant(): Instant = origin.plusMillis(currentTime)
        }
    }

    @Test
    fun `a new day is emitted just after midnight, and the rolling months move with it`() = runTest {
        val clock = clockFrom(LocalDateTime.of(2026, 12, 31, 23, 59))
        val days = todayFlow(clock).take(2).toList()
        assertEquals(listOf(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1)), days)
        // One minute of virtual time went by, not a whole day.
        assertEquals(60_000L, currentTime)
        assertEquals(YearMonth.of(2027, 1), RollingMonths.endingAt(days[1]).months.last())
        assertEquals(YearMonth.of(2026, 2), RollingMonths.endingAt(days[1]).months.first())
    }

    @Test
    fun `the day still changes at midnight across the spring clock change`() = runTest {
        // 29/03/2026 has 23 hours in Paris: midnight comes 23 hours after the previous one.
        val clock = clockFrom(LocalDateTime.of(2026, 3, 29, 0, 0))
        val days = todayFlow(clock).take(2).toList()
        assertEquals(listOf(LocalDate.of(2026, 3, 29), LocalDate.of(2026, 3, 30)), days)
        assertEquals(23 * 3_600_000L, currentTime)
    }
}
