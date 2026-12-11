package io.github.samuellct.odalo.domain.stats

import java.time.LocalDateTime
import java.time.ZoneOffset

/** An odometer value read at a moment: a fill-up, or an expense that has a mileage. */
data class OdometerReading(val at: LocalDateTime, val odometerKm: Int)

/**
 * The odometer between its readings, interpolated linearly. Nothing is guessed before the first
 * reading or after the last one, so the distance of a span only counts its covered part.
 */
class OdometerTimeline(readings: List<OdometerReading>) {
    val readings: List<OdometerReading> = readings.sortedWith(compareBy({ it.at }, { it.odometerKm }))

    /** The odometer at [moment], or null outside the readings. */
    fun at(moment: LocalDateTime): Double? {
        val covered = readings.isNotEmpty() && moment >= readings.first().at && moment <= readings.last().at
        // The first reading after the moment; none means the moment is the last reading.
        val afterIndex = readings.indexOfFirst { it.at > moment }
        return when {
            !covered -> null
            afterIndex == -1 -> readings.last().odometerKm.toDouble()
            else -> {
                val before = readings[afterIndex - 1]
                val after = readings[afterIndex]
                val span = seconds(after.at) - seconds(before.at)
                val elapsed = seconds(moment) - seconds(before.at)
                before.odometerKm + (after.odometerKm - before.odometerKm) * elapsed.toDouble() / span
            }
        }
    }

    /**
     * Kilometres driven from [from] to [until] (exclusive), counted only between the first and the
     * last reading. Never negative: an odometer typed lower than before counts as no distance.
     */
    fun distanceKm(from: LocalDateTime, until: LocalDateTime): Double {
        val start = readings.firstOrNull()?.let { maxOf(from, it.at) }
        val end = readings.lastOrNull()?.let { minOf(until, it.at) }?.takeIf { start != null && it > start }
        val startKm = start?.let(::at)
        val endKm = end?.let(::at)
        return if (startKm == null || endKm == null) 0.0 else (endKm - startKm).coerceAtLeast(0.0)
    }

    private fun seconds(moment: LocalDateTime): Long = moment.toEpochSecond(ZoneOffset.UTC)
}
