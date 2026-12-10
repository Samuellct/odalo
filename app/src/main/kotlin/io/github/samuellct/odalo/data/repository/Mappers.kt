package io.github.samuellct.odalo.data.repository

import io.github.samuellct.odalo.data.local.entity.ExpenseEntity
import io.github.samuellct.odalo.data.local.entity.FuelEntryEntity
import io.github.samuellct.odalo.data.local.entity.TripEntity
import io.github.samuellct.odalo.data.local.entity.TripPointEntity
import io.github.samuellct.odalo.data.local.entity.VehicleEntity
import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.model.Trip
import io.github.samuellct.odalo.domain.model.TripPoint
import io.github.samuellct.odalo.domain.model.Vehicle

internal fun VehicleEntity.toDomain() = Vehicle(id, name, fuelType, tankCapacityMl, insuranceAnniversary)

internal fun Vehicle.toEntity() = VehicleEntity(id, name, fuelType, tankCapacityMl, insuranceAnniversary)

internal fun FuelEntryEntity.toDomain() = FuelEntry(
    id = id,
    vehicleId = vehicleId,
    dateTime = dateTime,
    odometerKm = odometerKm,
    volumeMl = volumeMl,
    unitPriceMilli = unitPriceMilli,
    totalCents = totalCents,
    fuelType = fuelType,
    station = station,
    isFull = isFull,
    previousMissed = previousMissed,
    photoPath = photoPath,
)

internal fun FuelEntry.toEntity() = FuelEntryEntity(
    id = id,
    vehicleId = vehicleId,
    dateTime = dateTime,
    odometerKm = odometerKm,
    volumeMl = volumeMl,
    unitPriceMilli = unitPriceMilli,
    totalCents = totalCents,
    fuelType = fuelType,
    station = station,
    isFull = isFull,
    previousMissed = previousMissed,
    photoPath = photoPath,
)

internal fun ExpenseEntity.toDomain() =
    Expense(id, vehicleId, date, amountCents, category, odometerKm, note, photoPath)

internal fun Expense.toEntity() =
    ExpenseEntity(id, vehicleId, date, amountCents, category, odometerKm, note, photoPath)

internal fun TripEntity.toDomain() = Trip(id, vehicleId, startedAt, endedAt, distanceM, state)

internal fun Trip.toEntity() = TripEntity(id, vehicleId, startedAt, endedAt, distanceM, state)

internal fun TripPointEntity.toDomain() =
    TripPoint(id, tripId, timestamp, latitude, longitude, accuracyM, speedMps)

internal fun TripPoint.toEntity() =
    TripPointEntity(id, tripId, timestamp, latitude, longitude, accuracyM, speedMps)
