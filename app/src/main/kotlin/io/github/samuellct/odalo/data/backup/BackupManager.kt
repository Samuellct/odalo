package io.github.samuellct.odalo.data.backup

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.useWriterConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.samuellct.odalo.data.local.AppDatabase
import io.github.samuellct.odalo.di.SettingsModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Clock
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** Saves the whole app state (database, settings, photos) to a ZIP file. */
@Singleton
class BackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val clock: Clock,
) {
    /** Writes a backup to a document picked by the user (or created in the automatic backup folder). */
    suspend fun backupTo(uri: Uri) = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("cannot open $uri for writing")
        out.use { writeBackup(it) }
    }

    /** Writes a backup to [out]; the stream is left open. */
    suspend fun writeBackup(out: OutputStream) = withContext(Dispatchers.IO) {
        val dbCopy = File(context.cacheDir, "backup-${System.nanoTime()}.db")
        try {
            val rowCounts = snapshotDatabase(dbCopy)
            val manifest = BackupManifest(
                schemaVersion = AppDatabase.VERSION,
                createdAt = OffsetDateTime.now(clock).withNano(0),
                appVersion = appVersion(),
                rowCounts = rowCounts,
            )
            val sources = buildList {
                add(BackupArchive.Source(BackupArchive.DATABASE_DIR + AppDatabase.FILE_NAME, dbCopy))
                val settings = context.preferencesDataStoreFile(SettingsModule.FILE_NAME)
                if (settings.isFile) add(BackupArchive.Source(BackupArchive.SETTINGS_DIR + settings.name, settings))
            }
            BackupArchive.write(out, manifest, sources, photosDir(context))
        } finally {
            dbCopy.delete()
        }
    }

    /**
     * Copies the database file to [target] while holding Room's only writer connection, right after
     * folding the write-ahead log into the main file, so the copy is complete and consistent.
     */
    private suspend fun snapshotDatabase(target: File): Map<String, Long> {
        val dbFile = context.getDatabasePath(AppDatabase.FILE_NAME)
        repeat(CHECKPOINT_ATTEMPTS) { attempt ->
            val counts = database.useWriterConnection { connection ->
                val busy = connection.usePrepared("PRAGMA wal_checkpoint(TRUNCATE)") { stmt ->
                    stmt.step()
                    stmt.getLong(0) != 0L
                }
                if (busy) {
                    null
                } else {
                    dbFile.copyTo(target, overwrite = true)
                    AppDatabase.TABLES.associateWith { table ->
                        connection.usePrepared("SELECT COUNT(*) FROM $table") { stmt ->
                            stmt.step()
                            stmt.getLong(0)
                        }
                    }
                }
            }
            if (counts != null) return counts
            // A reader still uses the log: wait for it to finish, then try again.
            delay(CHECKPOINT_RETRY_MS * (attempt + 1))
        }
        throw IOException("the database stayed busy, backup not written")
    }

    private fun appVersion(): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"

    companion object {
        private const val CHECKPOINT_ATTEMPTS = 5
        private const val CHECKPOINT_RETRY_MS = 200L

        /** Private folder of the photos kept with records (expense invoices). */
        fun photosDir(context: Context): File = File(context.filesDir, "photos")
    }
}
