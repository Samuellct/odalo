package io.github.samuellct.odalo.data.local

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import io.github.samuellct.odalo.data.local.entity.ExpenseEntity
import io.github.samuellct.odalo.data.local.entity.FuelEntryEntity
import io.github.samuellct.odalo.data.local.entity.TripEntity
import io.github.samuellct.odalo.data.local.entity.TripPointEntity
import io.github.samuellct.odalo.data.local.entity.VehicleEntity
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import io.github.samuellct.odalo.domain.model.FuelType
import io.github.samuellct.odalo.domain.model.TripState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {
    private lateinit var db: AppDatabase

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .setDriver(AndroidSQLiteDriver())
            .build()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun vehicleRoundTripKeepsAllFields() = runTest {
        val id = db.vehicleDao().insert(vehicle())

        assertEquals(vehicle().copy(id = id), db.vehicleDao().observe(id).first())
    }

    @Test
    fun fuelEntriesComeBackInOdometerOrderWithTheirTime() = runTest {
        val vehicleId = db.vehicleDao().insert(vehicle())
        val later = fuelEntry(vehicleId, odometerKm = 12_400, dateTime = LocalDateTime.of(2026, 12, 9, 7, 22, 3))
        val earlier = fuelEntry(vehicleId, odometerKm = 12_000, dateTime = LocalDateTime.of(2026, 11, 20, 18, 5, 0))
        db.fuelEntryDao().insert(later)
        db.fuelEntryDao().insert(earlier)

        val entries = db.fuelEntryDao().observeByVehicle(vehicleId).first()

        assertEquals(listOf(12_000, 12_400), entries.map { it.odometerKm })
        assertEquals(LocalDateTime.of(2026, 12, 9, 7, 22, 3), entries[1].dateTime)
        assertEquals(later.copy(id = entries[1].id), entries[1])
    }

    @Test
    fun readFlowEmitsAgainAfterAnInsert() = runTest {
        val vehicleId = db.vehicleDao().insert(vehicle())

        db.expenseDao().observeByVehicle(vehicleId).test {
            assertEquals(emptyList<ExpenseEntity>(), awaitItem())
            db.expenseDao().insert(expense(vehicleId))
            assertEquals(listOf(ExpenseCategory.TOLL), awaitItem().map { it.category })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deletingAVehicleDeletesItsRowsInEveryTable() = runTest {
        val vehicleId = db.vehicleDao().insert(vehicle())
        val otherVehicleId = db.vehicleDao().insert(vehicle().copy(name = "Other"))
        db.fuelEntryDao().insert(fuelEntry(vehicleId))
        db.expenseDao().insert(expense(vehicleId))
        val tripId = db.tripDao().insert(trip(vehicleId))
        db.tripDao().insertPoint(point(tripId))
        db.fuelEntryDao().insert(fuelEntry(otherVehicleId))

        db.vehicleDao().delete(db.vehicleDao().observe(vehicleId).first()!!)

        assertNull(db.vehicleDao().observe(vehicleId).first())
        assertTrue(db.fuelEntryDao().observeByVehicle(vehicleId).first().isEmpty())
        assertTrue(db.expenseDao().observeByVehicle(vehicleId).first().isEmpty())
        assertTrue(db.tripDao().observeByVehicle(vehicleId).first().isEmpty())
        assertTrue(db.tripDao().observePoints(tripId).first().isEmpty())
        assertEquals(1, db.fuelEntryDao().observeByVehicle(otherVehicleId).first().size)
    }

    @Test
    fun deletingATripDeletesItsPoints() = runTest {
        val vehicleId = db.vehicleDao().insert(vehicle())
        val tripId = db.tripDao().insert(trip(vehicleId))
        db.tripDao().insertPoint(point(tripId))
        db.tripDao().insertPoint(point(tripId).copy(timestamp = Instant.parse("2026-12-10T08:00:05Z")))

        db.tripDao().delete(db.tripDao().observe(tripId).first()!!)

        assertTrue(db.tripDao().observePoints(tripId).first().isEmpty())
    }

    @Test
    fun tripsLeftRecordingAndTheirPointsAreReadInOrder() = runTest {
        val vehicleId = db.vehicleDao().insert(vehicle())
        db.tripDao().insert(trip(vehicleId))
        val open = db.tripDao().insert(trip(vehicleId).copy(endedAt = null, distanceM = 0, state = TripState.RECORDING))
        val later = point(open).copy(timestamp = Instant.parse("2026-12-10T08:00:02Z"))
        db.tripDao().insertPoint(later)
        db.tripDao().insertPoint(point(open))

        val recording = db.tripDao().getByState(TripState.RECORDING)
        val points = db.tripDao().getPoints(open)

        assertEquals(listOf(open), recording.map { it.id })
        assertEquals(listOf(point(open).timestamp, later.timestamp), points.map { it.timestamp })
    }

    private fun vehicle() = VehicleEntity(
        name = "Test car",
        fuelType = FuelType.GAZOLE,
        tankCapacityMl = 50_000,
        insuranceAnniversary = LocalDate.of(2026, 7, 15),
    )

    private fun fuelEntry(
        vehicleId: Long,
        odometerKm: Int = 12_000,
        dateTime: LocalDateTime = LocalDateTime.of(2026, 12, 1, 12, 54, 0),
    ) = FuelEntryEntity(
        vehicleId = vehicleId,
        dateTime = dateTime,
        odometerKm = odometerKm,
        volumeMl = 51_640,
        unitPriceMilli = 1_395,
        totalCents = 7_204,
        fuelType = FuelType.GAZOLE,
        station = "Test station",
        isFull = true,
        previousMissed = false,
    )

    private fun expense(vehicleId: Long) = ExpenseEntity(
        vehicleId = vehicleId,
        date = LocalDate.of(2026, 12, 2),
        amountCents = 1_250,
        category = ExpenseCategory.TOLL,
        odometerKm = null,
        note = null,
        photoPath = null,
    )

    private fun trip(vehicleId: Long) = TripEntity(
        vehicleId = vehicleId,
        startedAt = Instant.parse("2026-12-10T08:00:00Z"),
        endedAt = Instant.parse("2026-12-10T08:30:00Z"),
        distanceM = 18_500,
        state = TripState.FINISHED,
    )

    private fun point(tripId: Long) = TripPointEntity(
        tripId = tripId,
        timestamp = Instant.parse("2026-12-10T08:00:00Z"),
        latitude = 45.0,
        longitude = 3.0,
        accuracyM = 8f,
        speedMps = 13.9f,
    )
}
