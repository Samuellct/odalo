package io.github.samuellct.odalo.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.samuellct.odalo.domain.model.FuelType
import java.time.LocalDateTime

/** A fill-up. Money in cents, volume in millilitres, unit price in thousandths of a euro per litre. */
@Entity(
    tableName = "fuel_entry",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId", "odometerKm")],
)
data class FuelEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
