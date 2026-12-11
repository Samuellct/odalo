package io.github.samuellct.odalo.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** What the settings show about the automatic backup. */
data class AutoBackupStatus(
    /** Name of the chosen folder; null when the automatic backup is off. */
    val folderName: String?,
    val lastSuccess: Instant?,
    /** Set when the last run failed, or when the folder cannot be reached right now. */
    val failure: AutoBackupFailure?,
    val failedAt: Instant?,
)

/** Turns the weekly backup on and off, and reports its state. */
@Singleton
class AutoBackup @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val store: AutoBackupStore,
) {
    val status: Flow<AutoBackupStatus> = store.state.map { state ->
        val folder = state.folderUri?.let { openFolder(context, it.toUri()) }
        val unreachable = state.folderUri != null && folder == null
        AutoBackupStatus(
            folderName = state.folderUri?.let { folder?.name ?: lastFolderName(it.toUri()) },
            lastSuccess = state.lastSuccess,
            failure = if (unreachable) AutoBackupFailure.FOLDER else state.failure,
            failedAt = state.lastFailure,
        )
    }.flowOn(Dispatchers.IO)

    /** Keeps access to [folder] across restarts, then backs up now and every week. */
    suspend fun enable(folder: Uri) {
        context.contentResolver.takePersistableUriPermission(folder, ACCESS)
        releasePreviousFolder(except = folder)
        store.setFolder(folder.toString())
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            // Runs at once with the new folder, then every week.
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            PeriodicWorkRequestBuilder<BackupWorker>(PERIOD_DAYS, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build(),
        )
    }

    suspend fun disable() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        releasePreviousFolder(except = null)
        store.setFolder(null)
    }

    private fun releasePreviousFolder(except: Uri?) {
        context.contentResolver.persistedUriPermissions
            .filter { it.uri != except }
            .forEach { context.contentResolver.releasePersistableUriPermission(it.uri, ACCESS) }
    }

    companion object {
        const val WORK_NAME = "auto-backup"
        private const val PERIOD_DAYS = 7L
        private const val ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        /** "OdaloTest" from a tree URI ending in "primary:Documents/OdaloTest", when the folder is gone. */
        private fun lastFolderName(uri: Uri): String? =
            uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')

        /** The folder, if it still exists and the app may still write in it. */
        fun openFolder(
            context: Context,
            uri: Uri,
        ): DocumentFile? = try {
            DocumentFile.fromTreeUri(context, uri)?.takeIf { it.isDirectory && it.canWrite() }
        } catch (@Suppress("SwallowedException") e: SecurityException) {
            // Permission revoked: same as a missing folder for the user.
            null
        }
    }
}
