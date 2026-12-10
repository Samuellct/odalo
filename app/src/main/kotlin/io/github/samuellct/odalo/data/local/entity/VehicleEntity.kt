package io.github.samuellct.odalo.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import io.github.samuellct.odalo.domain.model.FuelType
import java.time.LocalDate

@Entity(tableName = "vehicle")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val fuelType: FuelType,
    val tankCapacityMl: Int,
    val insuranceAnniversary: LocalDate?,
)
