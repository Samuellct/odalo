package io.github.samuellct.odalo.domain.model

import java.time.LocalDateTime

/** A fill-up. Money in cents, volume in millilitres, unit price in thousandths of a euro per litre. */
data class FuelEntry(
    val id: Long = 0,
    val vehicleId: Long,
    val dateTime: LocalDateTime,
    val odometerKm: Int,
    val volumeMl: Int,
    val unitPriceMilli: Int,
    val totalCents: Int,
    val fuelType: FuelType,
    val station: String?,
    val isFull: Boolean,
    val previousMissed: Boolean,
    /** Path relative to the app's private files directory. */
    val photoPath: String?,
)
