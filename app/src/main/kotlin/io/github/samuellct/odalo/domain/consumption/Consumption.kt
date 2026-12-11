package io.github.samuellct.odalo.domain.consumption

import io.github.samuellct.odalo.domain.model.FuelEntry
import java.time.LocalDateTime

/** Why a fill-up shows no consumption of its own. */
enum class NoConsumptionReason {
    /** Partial fill-up: its litres count in the interval of the next full one. */
    PARTIAL,

    /** No full fill-up before this one to measure from. */
    FIRST_FULL,

    /** A fill-up was forgotten somewhere in the interval, so its litres are unknown. */
    PREVIOUS_MISSED,

    /** The odometer did not go up since the previous full fill-up. */
    INVALID_DISTANCE,
}

sealed interface FillConsumption {
    /** Fuel burnt over a distance, both exact. L/100 km = [volumeMl] / (10 × [distanceKm]). */
    data class Measured(val volumeMl: Int, val distanceKm: Int) : FillConsumption

    data class Missing(val reason: NoConsumptionReason) : FillConsumption
}

data class FillUpConsumption(val entry: FuelEntry, val consumption: FillConsumption)

/** A valid interval between two full fill-ups: [start] left out, [end] included. */
data class MeasuredInterval(val start: FuelEntry, val end: FuelEntry, val measured: FillConsumption.Measured)

/**
 * Consumption between two successive full fill-ups P_a and P_b: distance = odometer(P_b) − odometer(P_a),
 * fuel = litres of every fill-up after P_a up to P_b included. A partial fill-up has no consumption
 * of its own, and an interval holding a fill-up flagged "previous missed" is left out.
 */
object Consumption {
    /** Every fill-up in date order, with its consumption or the reason it has none. */
    fun perFillUp(entries: List<FuelEntry>): List<FillUpConsumption> =
        walk(entries).map { FillUpConsumption(it.entry, it.consumption) }

    /**
     * Total litres over total distance of the valid intervals lying inside [from]..[to] (both
     * optional and inclusive). This bounds the average by the first and last full fill-ups of the
     * period: the litres of the first one, partial fill-ups after the last one and excluded
     * intervals are all left out. Null when no interval qualifies.
     */
    fun longTermAverage(
        entries: List<FuelEntry>,
        from: LocalDateTime? = null,
        to: LocalDateTime? = null,
    ): FillConsumption.Measured? {
        val intervals = intervals(entries, from, to).map { it.measured }
        return if (intervals.isEmpty()) {
            null
        } else {
            FillConsumption.Measured(
                volumeMl = intervals.sumOf { it.volumeMl },
                distanceKm = intervals.sumOf { it.distanceKm },
            )
        }
    }

    /** The valid intervals that start and end inside [from]..[to] (both optional and inclusive), in date order. */
    fun intervals(
        entries: List<FuelEntry>,
        from: LocalDateTime? = null,
        to: LocalDateTime? = null,
    ): List<MeasuredInterval> = walk(entries).mapNotNull { step ->
        val start = step.intervalStart ?: return@mapNotNull null
        val measured = step.consumption as? FillConsumption.Measured ?: return@mapNotNull null
        val startsInside = from == null || start.dateTime >= from
        val endsInside = to == null || step.entry.dateTime <= to
        MeasuredInterval(start, step.entry, measured).takeIf { startsInside && endsInside }
    }

    private class Step(val entry: FuelEntry, val consumption: FillConsumption, val intervalStart: FuelEntry?)

    private fun walk(entries: List<FuelEntry>): List<Step> {
        var lastFull: FuelEntry? = null
        var pendingMl = 0
        var missed = false
        return entries.sortedWith(compareBy({ it.dateTime }, { it.id })).map { entry ->
            pendingMl += entry.volumeMl
            missed = missed || entry.previousMissed
            if (!entry.isFull) {
                Step(entry, FillConsumption.Missing(NoConsumptionReason.PARTIAL), intervalStart = null)
            } else {
                val start = lastFull
                val distance = start?.let { entry.odometerKm - it.odometerKm }
                val consumption = when {
                    start == null || distance == null -> FillConsumption.Missing(NoConsumptionReason.FIRST_FULL)
                    missed -> FillConsumption.Missing(NoConsumptionReason.PREVIOUS_MISSED)
                    distance <= 0 -> FillConsumption.Missing(NoConsumptionReason.INVALID_DISTANCE)
                    else -> FillConsumption.Measured(volumeMl = pendingMl, distanceKm = distance)
                }
                lastFull = entry
                pendingMl = 0
                missed = false
                Step(entry, consumption, intervalStart = start)
            }
        }
    }
}
