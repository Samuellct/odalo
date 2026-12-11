package io.github.samuellct.odalo.data.backup

import android.content.Context
import android.util.Log
import androidx.core.net.toUri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime

/** The weekly backup: one ZIP in the chosen folder, the oldest automatic ones beyond four deleted. */
@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val backupManager: BackupManager,
    private val store: AutoBackupStore,
    private val notifier: BackupNotifier,
    private val clock: Clock,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val folderUri = store.state.first().folderUri ?: return Result.success()
        val failure = backUpInto(folderUri)
        if (failure == null) {
            store.recordSuccess(Instant.now(clock))
        } else {
            store.recordFailure(Instant.now(clock), failure)
            notifier.notifyFailure(failure)
        }
        // A failed week is reported, not retried: the next run comes with the next week.
        return if (failure == null) Result.success() else Result.failure()
    }

    /** Writes the backup and rotates the old ones; returns what went wrong, or null. */
    private suspend fun backUpInto(folderUri: String): AutoBackupFailure? {
        val folder = AutoBackup.openFolder(applicationContext, folderUri.toUri())
        val file = folder?.createFile(ZIP_MIME, AutoBackupRotation.fileName(LocalDateTime.now(clock)))
        if (folder == null || file == null) return AutoBackupFailure.FOLDER
        return try {
            backupManager.backupTo(file.uri)
            val names = folder.listFiles().mapNotNull { it.name }
            val old = AutoBackupRotation.toDelete(names).toSet()
            folder.listFiles().filter { it.name in old }.forEach { it.delete() }
            null
        } catch (e: CancellationException) {
            file.delete()
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            Log.w(TAG, "automatic backup failed", e)
            file.delete()
            AutoBackupFailure.WRITE
        }
    }

    private companion object {
        const val TAG = "Odalo"
        const val ZIP_MIME = "application/zip"
    }
}
