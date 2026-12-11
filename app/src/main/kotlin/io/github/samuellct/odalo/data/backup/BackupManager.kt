package io.github.samuellct.odalo.data.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.room3.useWriterConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.samuellct.odalo.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Clock
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** Saves the whole app state (database, settings, photos) to a ZIP file, and prepares its restore. */
@Singleton
class BackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val files: AppFiles,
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
                add(BackupArchive.Source(databaseEntry(), dbCopy))
                if (files.settings.isFile) add(BackupArchive.Source(settingsEntry(), files.settings))
            }
            BackupArchive.write(out, manifest, sources, files.photos)
        } finally {
            dbCopy.delete()
        }
    }

    /**
     * Extracts and checks the backup at [uri], then keeps it aside until [confirmRestore] or
     * [discardRestore]. The current data is not touched.
     *
     * @throws InvalidBackupException when the file is not a backup this version can restore.
     */
    suspend fun prepareRestore(uri: Uri): BackupManifest = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("cannot open $uri")
        input.use { prepareRestore(it) }
    }

    suspend fun prepareRestore(input: InputStream): BackupManifest = withContext(Dispatchers.IO) {
        val incoming = File(files.restoreRoot, "incoming")
        incoming.deleteRecursively()
        incoming.mkdirs()
        try {
            val manifest = BackupArchive.extract(
                input,
                incoming,
                maxSchemaVersion = AppDatabase.VERSION,
                databaseEntry = databaseEntry(),
                settingsEntry = settingsEntry(),
            )
            checkDatabase(File(incoming, databaseEntry()), manifest.schemaVersion)
            val pending = PendingRestore.pendingDir(files)
            pending.deleteRecursively()
            if (!incoming.renameTo(pending)) throw IOException("cannot keep the backup aside")
            manifest
        } finally {
            incoming.deleteRecursively()
        }
    }

    /** The prepared backup replaces the data at the next start of the app. */
    suspend fun confirmRestore() = withContext(Dispatchers.IO) { PendingRestore.confirm(files) }

    suspend fun discardRestore() = withContext(Dispatchers.IO) { PendingRestore.discardPending(files) }

    /**
     * Copies the database file to [target] while holding Room's only writer connection, right after
     * folding the write-ahead log into the main file, so the copy is complete and consistent.
     */
    private suspend fun snapshotDatabase(target: File): Map<String, Long> {
        repeat(CHECKPOINT_ATTEMPTS) { attempt ->
            val counts = database.useWriterConnection { connection ->
                val busy = connection.usePrepared("PRAGMA wal_checkpoint(TRUNCATE)") { stmt ->
                    stmt.step()
                    stmt.getLong(0) != 0L
                }
                if (busy) {
                    null
                } else {
                    files.database.copyTo(target, overwrite = true)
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

    private fun databaseEntry() = BackupArchive.DATABASE_DIR + files.database.name

    private fun settingsEntry() = BackupArchive.SETTINGS_DIR + files.settings.name

    private fun appVersion(): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"

    private companion object {
        const val CHECKPOINT_ATTEMPTS = 5
        const val CHECKPOINT_RETRY_MS = 200L
    }
}

/** The extracted database must be sound and match the schema version its manifest claims. */
private fun checkDatabase(file: File, schemaVersion: Int) {
    val problem = try {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            val integrity = db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                cursor.moveToFirst()
                cursor.getString(0)
            }
            when {
                integrity != "ok" -> "database integrity: $integrity"
                db.version != schemaVersion -> "database version ${db.version}, manifest $schemaVersion"
                else -> null
            }
        }
    } catch (e: SQLiteException) {
        throw InvalidBackupException("database cannot be opened", e)
    }
    if (problem != null) throw InvalidBackupException(problem)
}
