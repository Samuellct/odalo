package io.github.samuellct.odalo.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.samuellct.odalo.domain.model.TripState
import java.time.Instant

/** A recorded trip. Distance in metres. */
@Entity(
    tableName = "trip",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId", "startedAt")],
)
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val startedAt: Instant,
    val endedAt: Instant?,
    val distanceM: Int,
    val state: TripState,
)
