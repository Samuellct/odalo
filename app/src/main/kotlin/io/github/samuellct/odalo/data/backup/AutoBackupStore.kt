package io.github.samuellct.odalo.data.backup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.samuellct.odalo.di.BackupPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

/** Why the last automatic backup failed. */
enum class AutoBackupFailure {
    /** The folder is gone or the app lost its permission on it. */
    FOLDER,

    /** The folder was there but the file could not be written. */
    WRITE,
}

data class AutoBackupState(
    /** Folder picked by the user (document tree URI); null when the automatic backup is off. */
    val folderUri: String? = null,
    val lastSuccess: Instant? = null,
    val lastFailure: Instant? = null,
    val failure: AutoBackupFailure? = null,
)

/**
 * State of the automatic backup. Kept in its own DataStore file, never put in a backup: the folder
 * permission belongs to this phone and is picked again after a restore.
 */
class AutoBackupStore @Inject constructor(
    @param:BackupPreferences private val dataStore: DataStore<Preferences>,
) {
    val state: Flow<AutoBackupState> = dataStore.data.map { prefs ->
        AutoBackupState(
            folderUri = prefs[FOLDER_URI],
            lastSuccess = prefs[LAST_SUCCESS]?.let(Instant::ofEpochMilli),
            lastFailure = prefs[LAST_FAILURE]?.let(Instant::ofEpochMilli),
            failure = prefs[FAILURE]?.let { name -> AutoBackupFailure.entries.firstOrNull { it.name == name } },
        )
    }

    /** A new folder (or none) starts afresh: past results were about the previous one. */
    suspend fun setFolder(uri: String?) {
        dataStore.edit { prefs ->
            prefs.clear()
            if (uri != null) prefs[FOLDER_URI] = uri
        }
    }

    suspend fun recordSuccess(at: Instant) {
        dataStore.edit { prefs ->
            prefs[LAST_SUCCESS] = at.toEpochMilli()
            prefs.remove(LAST_FAILURE)
            prefs.remove(FAILURE)
        }
    }

    suspend fun recordFailure(
        at: Instant,
        failure: AutoBackupFailure,
    ) {
        dataStore.edit { prefs ->
            prefs[LAST_FAILURE] = at.toEpochMilli()
            prefs[FAILURE] = failure.name
        }
    }

    private companion object {
        val FOLDER_URI = stringPreferencesKey("folder_uri")
        val LAST_SUCCESS = longPreferencesKey("last_success")
        val LAST_FAILURE = longPreferencesKey("last_failure")
        val FAILURE = stringPreferencesKey("failure")
    }
}
