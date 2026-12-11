package io.github.samuellct.odalo.ui.home

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/** Shortest wait between two reads of the clock, so a clock set back never spins. */
private const val MIN_WAIT_MS = 1_000L

/**
 * Today's date in the clock's zone, emitted again just after each midnight, so a screen left open
 * moves to the new day, and the rolling months to the new month, on its own.
 */
fun todayFlow(clock: Clock): Flow<LocalDate> = flow {
    while (true) {
        val now = ZonedDateTime.now(clock)
        emit(now.toLocalDate())
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(clock.zone)
        delay(Duration.between(now, nextMidnight).toMillis().coerceAtLeast(MIN_WAIT_MS))
    }
}
