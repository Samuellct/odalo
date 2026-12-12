package io.github.samuellct.odalo.domain.trip

import io.github.samuellct.odalo.domain.model.Settings
import java.time.Duration
import java.time.Instant
import kotlin.math.roundToInt

/** A GPS fix as the phone reports it. Accuracy in metres, speed in metres per second. */
data class Fix(
    val at: Instant,
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val speedMps: Float? = null,
)

/** The user's trip settings, as durations and metres. */
data class TripRules(
    val graceDelay: Duration,
    val minDistanceM: Int,
    val stillnessTimeout: Duration,
) {
    companion object {
        fun from(settings: Settings) = TripRules(
            graceDelay = Duration.ofSeconds(settings.graceDelaySeconds.toLong()),
            minDistanceM = settings.minTripDistanceM,
            stillnessTimeout = Duration.ofMinutes(settings.stillnessTimeoutMinutes.toLong()),
        )
    }
}

sealed interface TripEvent {
    data class Connected(val at: Instant) : TripEvent

    data class Disconnected(val at: Instant) : TripEvent

    data class Located(val fix: Fix) : TripEvent

    /** Time passing without a fix (tunnel, car park): lets the delays run out. */
    data class Tick(val at: Instant) : TripEvent
}

/** What the recording must do in storage. */
sealed interface TripAction {
    /** Create the trip, still being recorded. */
    data class Open(val startedAt: Instant) : TripAction

    /** Write this point now, so a crash loses nothing. */
    data class Save(val fix: Fix) : TripAction

    data class Finish(val endedAt: Instant, val distanceM: Int) : TripAction

    /** Too short to be a trip: delete it with its points. */
    data object Discard : TripAction
}

/**
 * The trip state machine. The car's connection starts a trip (RECORDING); its disconnection starts a
 * grace delay (GRACE), during which a reconnection resumes the same trip. When the delay runs out, or
 * after a long stillness while still connected, the trip ends (the FINALIZE step) and the recorder goes
 * back to IDLE: a trip shorter than the minimum distance is discarded, any other ends on its last point
 * before the disconnection.
 *
 * Fixes are filtered: too imprecise, or implying an impossible speed from the previous point, they are
 * neither saved nor counted.
 */
class TripRecorder(private val rules: TripRules) {
    enum class State { IDLE, RECORDING, GRACE }

    var state = State.IDLE
        private set

    /** Distance of the saved points so far, in metres. */
    val distanceM: Int get() = distance.roundToInt()

    private var distance = 0.0
    private var lastSaved: Fix? = null
    private var refusedJumps = 0

    /** Last place the car moved away from, and when. */
    private var anchor: Fix? = null
    private var movedAt: Instant = Instant.EPOCH

    private var disconnectedAt: Instant = Instant.EPOCH
    private val waiting = mutableListOf<Fix>()

    fun handle(event: TripEvent): List<TripAction> = when (state) {
        State.IDLE -> whenIdle(event)
        State.RECORDING -> whenRecording(event)
        State.GRACE -> whenDisconnected(event)
    }

    private fun whenIdle(event: TripEvent): List<TripAction> {
        if (event !is TripEvent.Connected) return emptyList()
        state = State.RECORDING
        distance = 0.0
        lastSaved = null
        refusedJumps = 0
        anchor = null
        movedAt = event.at
        waiting.clear()
        return listOf(TripAction.Open(event.at))
    }

    private fun whenRecording(event: TripEvent): List<TripAction> = when (event) {
        is TripEvent.Connected -> emptyList()
        is TripEvent.Located -> listOfNotNull(accept(event.fix)) + checkStillness(event.fix.at)
        is TripEvent.Tick -> checkStillness(event.at)
        is TripEvent.Disconnected -> {
            state = State.GRACE
            disconnectedAt = event.at
            emptyList()
        }
    }

    private fun whenDisconnected(event: TripEvent): List<TripAction> = when (event) {
        is TripEvent.Connected -> {
            state = State.RECORDING
            val saved = waiting.mapNotNull(::accept)
            waiting.clear()
            saved
        }
        is TripEvent.Located -> {
            // Kept aside: part of the trip only if the car reconnects before the delay runs out.
            waiting += event.fix
            checkGrace(event.fix.at)
        }
        is TripEvent.Tick -> checkGrace(event.at)
        is TripEvent.Disconnected -> emptyList()
    }

    /** The fix as a point to save, or null when it is filtered out or too close to the last one. */
    private fun accept(fix: Fix): TripAction.Save? {
        val step = admit(fix) ?: return null
        distance += step
        lastSaved = fix
        noteMovement(fix)
        return TripAction.Save(fix)
    }

    /** The distance [fix] adds to the trip, or null when it is not saved. */
    private fun admit(fix: Fix): Double? {
        val previous = lastSaved
        val step = previous?.let { TripGeometry.distanceM(it, fix) } ?: 0.0
        val seconds = previous?.let { Duration.between(it.at, fix.at).toMillis() / MILLIS_PER_SECOND } ?: 0.0
        return when {
            fix.accuracyM > MAX_ACCURACY_M -> null
            previous == null -> 0.0
            seconds <= 0.0 -> null
            // A refused jump. Several in a row mean the reference itself was wrong (a bad first fix): the
            // latest fix becomes the new reference, without counting the jump.
            step / seconds > MAX_SPEED_MPS -> {
                refusedJumps++
                if (refusedJumps < JUMPS_BEFORE_RESET) {
                    null
                } else {
                    refusedJumps = 0
                    0.0
                }
            }
            else -> {
                refusedJumps = 0
                if (step < MIN_STEP_M) null else step
            }
        }
    }

    private fun noteMovement(fix: Fix) {
        val from = anchor
        if (from == null || TripGeometry.distanceM(from, fix) > STILL_RADIUS_M) {
            if (from != null) movedAt = fix.at
            anchor = fix
        }
    }

    private fun checkStillness(now: Instant): List<TripAction> =
        if (!now.isBefore(movedAt.plus(rules.stillnessTimeout))) finish(endedAt = movedAt) else emptyList()

    private fun checkGrace(now: Instant): List<TripAction> =
        if (!now.isBefore(disconnectedAt.plus(rules.graceDelay))) {
            finish(endedAt = lastSaved?.at ?: disconnectedAt)
        } else {
            emptyList()
        }

    private fun finish(endedAt: Instant): List<TripAction> {
        state = State.IDLE
        waiting.clear()
        return if (distance < rules.minDistanceM) {
            listOf(TripAction.Discard)
        } else {
            listOf(TripAction.Finish(endedAt = endedAt, distanceM = distanceM))
        }
    }

    companion object {
        /** Fixes less precise than this are dropped. */
        const val MAX_ACCURACY_M = 30f

        /** 250 km/h: a faster jump from the previous point is a bad fix. */
        const val MAX_SPEED_MPS = 250.0 / 3.6

        /** A point closer than this to the last one is GPS drift, not movement. */
        const val MIN_STEP_M = 5.0

        /** Moving less than this from where the car last stopped is standing still. */
        const val STILL_RADIUS_M = 50.0

        private const val JUMPS_BEFORE_RESET = 3
        private const val MILLIS_PER_SECOND = 1_000.0
    }
}
