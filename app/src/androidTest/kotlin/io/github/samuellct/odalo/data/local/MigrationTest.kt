package io.github.samuellct.odalo.data.local

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        databaseClass = AppDatabase::class,
        driver = AndroidSQLiteDriver(),
        file = instrumentation.targetContext.getDatabasePath(TEST_DB),
    )

    @Test
    fun migrating1To2DropsTheFillUpPhotoAndKeepsTheFillUp() = runTest {
        helper.createDatabase(1).apply {
            execSQL(
                "INSERT INTO vehicle (id, name, fuelType, tankCapacityMl, insuranceAnniversary) " +
                    "VALUES (1, 'Test car', 'GAZOLE', 50000, NULL)",
            )
            execSQL(
                "INSERT INTO fuel_entry (id, vehicleId, dateTime, odometerKm, volumeMl, unitPriceMilli, " +
                    "totalCents, fuelType, station, isFull, previousMissed, photoPath) " +
                    "VALUES (7, 1, '2026-12-01T12:54', 12000, 51640, 1395, 7204, 'GAZOLE', 'Test station', 1, 0, " +
                    "'photos/old.jpg')",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(2)

        val columns = migrated.prepare("PRAGMA table_info(fuel_entry)").use { statement ->
            buildList { while (statement.step()) add(statement.getText(1)) }
        }
        assertFalse("photoPath" in columns)
        migrated.prepare("SELECT odometerKm, volumeMl, totalCents, station FROM fuel_entry WHERE id = 7").use {
            it.step()
            assertEquals(12_000L, it.getLong(0))
            assertEquals(51_640L, it.getLong(1))
            assertEquals(7_204L, it.getLong(2))
            assertEquals("Test station", it.getText(3))
        }
        migrated.close()
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
