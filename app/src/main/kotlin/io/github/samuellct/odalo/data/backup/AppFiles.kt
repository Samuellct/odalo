package io.github.samuellct.odalo.data.backup

import android.content.Context
import androidx.datastore.preferences.preferencesDataStoreFile
import io.github.samuellct.odalo.data.local.AppDatabase
import io.github.samuellct.odalo.di.SettingsModule
import java.io.File

/** Where the app keeps the data a backup carries. Tests point it at temporary folders. */
data class AppFiles(
    val database: File,
    val settings: File,
    val photos: File,
    /** Work folder of a restore; on the same storage as the data, so files move by renaming. */
    val restoreRoot: File,
) {
    /** The database file and the files SQLite keeps beside it while it is open. */
    val databaseFiles: List<File>
        get() = listOf(database) + DATABASE_SUFFIXES.map { File(database.path + it) }

    companion object {
        private val DATABASE_SUFFIXES = listOf("-wal", "-shm", "-journal")

        fun of(context: Context) = AppFiles(
            database = context.getDatabasePath(AppDatabase.FILE_NAME),
            settings = context.preferencesDataStoreFile(SettingsModule.FILE_NAME),
            photos = File(context.filesDir, "photos"),
            restoreRoot = File(context.dataDir, "restore"),
        )
    }
}
