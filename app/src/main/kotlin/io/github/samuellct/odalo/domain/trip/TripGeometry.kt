package io.github.samuellct.odalo.domain.trip

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Great-circle distances on a spherical Earth, precise to well under a metre at trip scale. */
object TripGeometry {
    /** Mean Earth radius in metres. */
    const val EARTH_RADIUS_M = 6_371_000.0

    fun distanceM(from: Fix, to: Fix): Double = distanceM(from.latitude, from.longitude, to.latitude, to.longitude)

    /** Length of a path of (latitude, longitude) points, in metres. */
    fun distanceM(path: List<Pair<Double, Double>>): Double =
        path.zipWithNext { a, b -> distanceM(a.first, a.second, b.first, b.second) }.sum()

    /** Haversine formula. */
    fun distanceM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_M * asin(sqrt(h))
    }
}
