package io.github.samuellct.odalo.domain.model

import java.time.LocalDate

data class Vehicle(
    val id: Long = 0,
    val name: String,
    val fuelType: FuelType,
    val tankCapacityMl: Int,
    val insuranceAnniversary: LocalDate?,
)
