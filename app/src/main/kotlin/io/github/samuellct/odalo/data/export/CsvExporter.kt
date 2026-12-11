package io.github.samuellct.odalo.data.export

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.samuellct.odalo.data.local.dao.ExpenseDao
import io.github.samuellct.odalo.data.local.dao.FuelEntryDao
import io.github.samuellct.odalo.data.local.dao.TripDao
import io.github.samuellct.odalo.data.local.dao.VehicleDao
import io.github.samuellct.odalo.data.repository.toDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Writes the fill-ups, expenses and trips as three CSV files into a folder picked by the user. */
class CsvExporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val vehicleDao: VehicleDao,
    private val fuelEntryDao: FuelEntryDao,
    private val expenseDao: ExpenseDao,
    private val tripDao: TripDao,
    private val clock: Clock,
) {
    suspend fun exportTo(folderUri: Uri) = withContext(Dispatchers.IO) {
        val folder = DocumentFile.fromTreeUri(context, folderUri) ?: throw IOException("no folder at $folderUri")
        val names = vehicleDao.getAll().associate { it.id to it.name }
        val day = LocalDate.now(clock)
        val files = mapOf(
            "odalo-pleins-$day.csv" to CsvFormat.document(
                CsvFormat.FUEL_HEADER,
                CsvFormat.fuelRows(fuelEntryDao.getAll().map { it.toDomain() }, names),
            ),
            "odalo-depenses-$day.csv" to CsvFormat.document(
                CsvFormat.EXPENSE_HEADER,
                CsvFormat.expenseRows(expenseDao.getAll().map { it.toDomain() }, names),
            ),
            "odalo-trajets-$day.csv" to CsvFormat.document(
                CsvFormat.TRIP_HEADER,
                CsvFormat.tripRows(tripDao.getAll().map { it.toDomain() }, names, ZoneId.systemDefault()),
            ),
        )
        files.forEach { (name, text) -> write(folder, name, text) }
    }

    /** A second export on the same day replaces that day's file instead of adding "name (1).csv". */
    private fun write(
        folder: DocumentFile,
        name: String,
        text: String,
    ) {
        val file = folder.findFile(name)
            ?: folder.createFile(CSV_MIME, name)
            ?: throw IOException("cannot create $name")
        val out = context.contentResolver.openOutputStream(file.uri, "wt") ?: throw IOException("cannot open $name")
        out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    private companion object {
        const val CSV_MIME = "text/csv"
    }
}
