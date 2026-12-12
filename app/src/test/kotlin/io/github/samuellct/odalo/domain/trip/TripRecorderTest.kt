package io.github.samuellct.odalo.domain.trip

import io.github.samuellct.odalo.domain.trip.TripAction.Discard
import io.github.samuellct.odalo.domain.trip.TripAction.Finish
import io.github.samuellct.odalo.domain.trip.TripAction.Open
import io.github.samuellct.odalo.domain.trip.TripAction.Save
import io.github.samuellct.odalo.domain.trip.TripEvent.Connected
import io.github.samuellct.odalo.domain.trip.TripEvent.Disconnected
import io.github.samuellct.odalo.domain.trip.TripEvent.Located
import io.github.samuellct.odalo.domain.trip.TripEvent.Tick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class TripRecorderTest {
    private val t0: Instant = Instant.parse("2026-12-12T08:00:00Z")
    private val rules = TripRules(
        graceDelay = Duration.ofSeconds(60),
        minDistanceM = 500,
        stillnessTimeout = Duration.ofMinutes(15),
    )

    @Test
    fun connectionOpensATripAndDisconnectionEndsItAfterTheGrace() {
        val recorder = TripRecorder(rules)
        val trace = northward(from = t0, steps = 50, metresPerStep = 20.0)

        assertEquals(listOf(Open(t0)), recorder.handle(Connected(t0)))
        val saves = trace.flatMap { recorder.handle(Located(it)) }
        assertEquals(trace.map { Save(it) }, saves)
        val off = trace.last().at.plusSeconds(1)
        assertEquals(emptyList<TripAction>(), recorder.handle(Disconnected(off)))
        assertEquals(TripRecorder.State.GRACE, recorder.state)
        assertEquals(emptyList<TripAction>(), recorder.handle(Tick(off.plusSeconds(59))))

        val end = recorder.handle(Tick(off.plusSeconds(60)))

        assertEquals(listOf(Finish(endedAt = trace.last().at, distanceM = 980)), end)
        assertEquals(TripRecorder.State.IDLE, recorder.state)
    }

    @Test
    fun reconnectionDuringTheGraceKeepsTheSameTrip() {
        val recorder = TripRecorder(rules)
        val first = northward(from = t0, steps = 20, metresPerStep = 20.0)
        recorder.handle(Connected(t0))
        first.forEach { recorder.handle(Located(it)) }
        val off = first.last().at.plusSeconds(1)
        recorder.handle(Disconnected(off))
        // Fixes taken while disconnected wait: they belong to the trip only if the car comes back.
        val during = northward(from = off.plusSeconds(1), steps = 5, metresPerStep = 20.0, startMetres = 400.0)
        val waiting = during.flatMap { recorder.handle(Located(it)) }
        assertEquals(emptyList<TripAction>(), waiting)

        val back = recorder.handle(Connected(off.plusSeconds(30)))

        assertEquals(during.map { Save(it) }, back)
        assertEquals(TripRecorder.State.RECORDING, recorder.state)
        val later = northward(from = off.plusSeconds(31), steps = 10, metresPerStep = 20.0, startMetres = 500.0)
        later.forEach { recorder.handle(Located(it)) }
        recorder.handle(Disconnected(later.last().at.plusSeconds(1)))
        val end = recorder.handle(Tick(later.last().at.plusSeconds(61)))
        assertEquals(listOf(Finish(endedAt = later.last().at, distanceM = 680)), end)
    }

    @Test
    fun fixesAfterTheDisconnectionAreDroppedWhenTheGraceRunsOut() {
        val recorder = TripRecorder(rules)
        val drive = northward(from = t0, steps = 40, metresPerStep = 20.0)
        recorder.handle(Connected(t0))
        drive.forEach { recorder.handle(Located(it)) }
        val off = drive.last().at.plusSeconds(1)
        recorder.handle(Disconnected(off))
        // Walking away from the car.
        val walk = northward(from = off.plusSeconds(2), steps = 20, metresPerStep = 3.0, startMetres = 780.0)
        walk.forEach { recorder.handle(Located(it)) }

        val end = recorder.handle(Located(walk.last().copy(at = off.plusSeconds(61))))

        assertEquals(listOf(Finish(endedAt = drive.last().at, distanceM = 780)), end)
    }

    @Test
    fun fifteenMinutesStillEndTheTripWhileTheCarIsStillConnected() {
        val recorder = TripRecorder(rules)
        val drive = northward(from = t0, steps = 40, metresPerStep = 20.0)
        recorder.handle(Connected(t0))
        drive.forEach { recorder.handle(Located(it)) }
        val parkedAt = drive.last()
        // Parked, radio still on: the fixes wander a few metres around the same spot.
        val parked = (1..400).map { i ->
            parkedAt.copy(at = parkedAt.at.plusSeconds(2L * i), latitude = parkedAt.latitude + (i % 3) * 0.00001)
        }
        val beforeTimeout = parked.takeWhile { it.at < parkedAt.at.plus(rules.stillnessTimeout) }
            .flatMap { recorder.handle(Located(it)) }
        assertTrue(beforeTimeout.none { it is Finish || it is Discard })

        val end = recorder.handle(Tick(parkedAt.at.plus(rules.stillnessTimeout)))

        assertEquals(listOf(Finish(endedAt = parkedAt.at, distanceM = 780)), end.filterIsInstance<Finish>())
        assertEquals(TripRecorder.State.IDLE, recorder.state)
        assertEquals(emptyList<TripAction>(), recorder.handle(Disconnected(parkedAt.at.plusSeconds(1_000))))
    }

    @Test
    fun aTripShorterThanTheMinimumIsDiscarded() {
        val recorder = TripRecorder(rules)
        val shortHop = northward(from = t0, steps = 24, metresPerStep = 20.0)
        recorder.handle(Connected(t0))
        shortHop.forEach { recorder.handle(Located(it)) }
        recorder.handle(Disconnected(shortHop.last().at.plusSeconds(1)))

        val end = recorder.handle(Tick(shortHop.last().at.plusSeconds(61)))

        assertEquals(listOf(Discard), end)
    }

    @Test
    fun anImpreciseFixIsNotSaved() {
        val recorder = TripRecorder(rules)
        val trace = northward(from = t0, steps = 3, metresPerStep = 20.0)
        recorder.handle(Connected(t0))
        recorder.handle(Located(trace[0]))

        val blurred = recorder.handle(Located(trace[1].copy(accuracyM = 45f)))
        val sharp = recorder.handle(Located(trace[2]))

        assertEquals(emptyList<TripAction>(), blurred)
        assertEquals(listOf(Save(trace[2])), sharp)
        assertEquals(40, recorder.distanceM)
    }

    @Test
    fun aJumpFasterThan250KmPerHourIsNotSaved() {
        val recorder = TripRecorder(rules)
        val trace = northward(from = t0, steps = 3, metresPerStep = 20.0)
        recorder.handle(Connected(t0))
        recorder.handle(Located(trace[0]))
        // 2 km in 2 s is 3 600 km/h.
        val jump = trace[1].copy(latitude = latitudeAt(2_000.0))

        assertEquals(emptyList<TripAction>(), recorder.handle(Located(jump)))
        assertEquals(listOf(Save(trace[2])), recorder.handle(Located(trace[2])))
        assertEquals(40, recorder.distanceM)
    }

    @Test
    fun aWrongFirstFixIsReplacedWhenTheNextOnesAgreeWithEachOther() {
        val recorder = TripRecorder(rules)
        recorder.handle(Connected(t0))
        val wrong = Fix(t0, latitudeAt(-3_000.0), LONGITUDE, accuracyM = 10f)
        recorder.handle(Located(wrong))
        val trace = northward(from = t0.plusSeconds(2), steps = 6, metresPerStep = 20.0)

        val actions = trace.flatMap { recorder.handle(Located(it)) }

        // The third refused jump in a row becomes the new reference: saved, but the jump is not counted.
        assertEquals(trace.drop(2).map { Save(it) }, actions)
        assertEquals(60, recorder.distanceM)
    }

    @Test
    fun distanceOfStoredPointsIsTheSumOfTheirSegments() {
        val trace = northward(from = t0, steps = 11, metresPerStep = 50.0)

        assertEquals(500.0, TripGeometry.distanceM(trace.map { it.latitude to it.longitude }), 0.01)
    }

    /** [steps] fixes every 2 s heading north, [metresPerStep] apart, starting [startMetres] north of the origin. */
    private fun northward(
        from: Instant,
        steps: Int,
        metresPerStep: Double,
        startMetres: Double = 0.0,
    ): List<Fix> = (0 until steps).map { i ->
        Fix(
            at = from.plusSeconds(2L * i),
            latitude = latitudeAt(startMetres + i * metresPerStep),
            longitude = LONGITUDE,
            accuracyM = 8f,
        )
    }

    private fun latitudeAt(metresNorth: Double) = LATITUDE + Math.toDegrees(metresNorth / TripGeometry.EARTH_RADIUS_M)

    private companion object {
        const val LATITUDE = 47.39
        const val LONGITUDE = 0.69
    }
}
