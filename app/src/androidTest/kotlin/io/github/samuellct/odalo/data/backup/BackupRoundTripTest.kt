package io.github.samuellct.odalo.data.backup

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.samuellct.odalo.data.local.AppDatabase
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
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

/** Backup, damage, restore: every table, the settings file and the photos must come back identical. */
@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val root = File(context.cacheDir, "backup-round-trip")
    private val files = AppFiles(
        database = File(root, "databases/odalo.db"),
        settings = File(root, "files/datastore/settings.preferences_pb"),
        photos = File(root, "files/photos"),
        restoreRoot = File(root, "restore"),
    )

    @Before
    fun cleanStart() {
        root.deleteRecursively()
        files.database.parentFile!!.mkdirs()
    }

    @After
    fun cleanUp() {
        root.deleteRecursively()
    }

    @Test
    fun dataIsIdenticalAfterBackupAndRestore() = runTest {
        var db = open()
        val vehicleId = seed(db)
        files.settings.parentFile!!.mkdirs()
        files.settings.writeBytes(Random(1).nextBytes(64))
        File(files.photos, "expense").mkdirs()
        File(files.photos, "expense/1.jpg").writeBytes(Random(2).nextBytes(200_000))
        File(files.photos, "2.jpg").writeBytes(Random(3).nextBytes(1_000))
        val before = snapshot(db, vehicleId)

        val zip = ByteArrayOutputStream()
        val manager = BackupManager(context, db, files, Clock.systemDefaultZone())
        manager.writeBackup(zip)

        // Damage everything the backup holds.
        db.fuelEntryDao().delete(db.fuelEntryDao().observeByVehicle(vehicleId).first().first())
        db.expenseDao().insert(expense(vehicleId, 999))
        File(files.photos, "2.jpg").delete()
        files.settings.writeText("changed")
        assertNotEquals(before, snapshot(db, vehicleId))

        manager.prepareRestore(zip.toByteArray().inputStream())
        manager.confirmRestore()
        db.close()
        assertEquals(PendingRestore.Result.RESTORED, PendingRestore.applyIfStaged(files))

        db = open()
        assertEquals(before, snapshot(db, vehicleId))
        db.close()
    }

    private fun open(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, files.database.absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .build()

    private suspend fun seed(db: AppDatabase): Long {
        val vehicleId = db.vehicleDao().insert(
            VehicleEntity(
                name = "Essai",
                fuelType = FuelType.SP95_E10,
                tankCapacityMl = 41_000,
                insuranceAnniversary = null,
            ),
        )
        listOf(10_000, 10_550, 11_120).forEachIndexed { i, km ->
            db.fuelEntryDao().insert(
                FuelEntryEntity(
                    vehicleId = vehicleId,
                    dateTime = LocalDateTime.of(2026, 11, 1 + i * 7, 8, 30),
                    odometerKm = km,
                    volumeMl = 35_000 + i * 120,
                    unitPriceMilli = 1_799,
                    totalCents = 6_297 + i * 22,
                    fuelType = FuelType.SP95_E10,
                    station = "Station $i",
                    isFull = true,
                    previousMissed = false,
                ),
            )
        }
        db.expenseDao().insert(expense(vehicleId, 4_500))
        val tripId = db.tripDao().insert(
            TripEntity(
                vehicleId = vehicleId,
                startedAt = Instant.parse("2026-11-02T07:00:00Z"),
                endedAt = Instant.parse("2026-11-02T07:20:00Z"),
                distanceM = 12_300,
                state = TripState.FINISHED,
            ),
        )
        repeat(2) {
            db.tripDao().insertPoint(
                TripPointEntity(
                    tripId = tripId,
                    timestamp = Instant.parse("2026-11-02T07:00:00Z").plusSeconds(it * 60L),
                    latitude = 47.39 + it * 0.001,
                    longitude = 0.68,
                    accuracyM = 5f,
                    speedMps = 12.5f,
                ),
            )
        }
        return vehicleId
    }

    private fun expense(vehicleId: Long, cents: Int) = ExpenseEntity(
        vehicleId = vehicleId,
        date = LocalDate.of(2026, 11, 15),
        amountCents = cents,
        category = ExpenseCategory.GARAGE_SERVICE,
        odometerKm = 10_800,
        note = "Vidange, filtre",
        photoPath = "photos/expense/1.jpg",
    )

    /** Every row of every table, the row counts, and a digest of each file the backup carries. */
    private suspend fun snapshot(db: AppDatabase, vehicleId: Long): List<Any?> {
        val trips = db.tripDao().observeByVehicle(vehicleId).first()
        val counts = db.useReaderConnection { connection ->
            AppDatabase.TABLES.map { table ->
                connection.usePrepared("SELECT COUNT(*) FROM $table") { stmt ->
                    stmt.step()
                    stmt.getLong(0)
                }
            }
        }
        return listOf(
            counts,
            db.vehicleDao().observeAll().first(),
            db.fuelEntryDao().observeByVehicle(vehicleId).first(),
            db.expenseDao().observeByVehicle(vehicleId).first(),
            trips,
            trips.map { db.tripDao().observePoints(it.id).first() },
            sha256(files.settings),
            files.photos.walkTopDown().filter { it.isFile }
                .associate { it.relativeTo(files.photos).path to sha256(it) }.toSortedMap(),
        )
    }

    private fun sha256(file: File): String? = file.takeIf { it.isFile }?.let {
        MessageDigest.getInstance("SHA-256").digest(it.readBytes()).joinToString("") { b -> "%02x".format(b) }
    }
}
