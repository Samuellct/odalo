package io.github.samuellct.odalo.data.backup

import java.io.File
import java.io.IOException

/**
 * Swaps the app's data for a checked backup. It runs when the app starts, before the database or
 * the settings are opened, so no file is in use while it is replaced. Plain file moves (renames on
 * the same storage), so it is unit tested without a phone.
 *
 * Folders under [AppFiles.restoreRoot]:
 * - `pending`: extracted and checked backup, waiting for the user to confirm;
 * - `staged`: confirmed, applied at the next start;
 * - `previous`: the data being replaced, kept until the swap is complete.
 */
object PendingRestore {
    enum class Result { RESTORED, FAILED }

    /** Set when a restore ran at this start, read once by the first screen. */
    @Volatile
    var lastResult: Result? = null

    fun pendingDir(files: AppFiles) = File(files.restoreRoot, "pending")

    /** Marks a pending backup as confirmed; it replaces the data at the next start. */
    fun confirm(files: AppFiles) {
        val staged = File(files.restoreRoot, STAGED)
        staged.deleteRecursively()
        moveOrThrow(pendingDir(files), staged)
    }

    fun discardPending(files: AppFiles) {
        pendingDir(files).deleteRecursively()
    }

    /**
     * Finishes or undoes an interrupted swap, drops an unconfirmed backup, then applies a confirmed
     * one if there is one. Returns null when nothing was staged.
     */
    fun applyIfStaged(files: AppFiles): Result? {
        rollBack(files)
        pendingDir(files).deleteRecursively()
        val staged = File(files.restoreRoot, STAGED)
        val stagedDb = File(staged, BackupArchive.DATABASE_DIR + files.database.name)
        return when {
            !staged.isDirectory -> null
            !stagedDb.isFile -> Result.FAILED.also { staged.deleteRecursively() }
            else -> swap(files, staged, stagedDb)
        }
    }

    private fun swap(
        files: AppFiles,
        staged: File,
        stagedDb: File,
    ): Result =
        try {
            moveCurrentAside(files)
            moveOrThrow(stagedDb, files.database)
            moveIfExists(File(staged, BackupArchive.SETTINGS_DIR + files.settings.name), files.settings)
            moveIfExists(File(staged, BackupArchive.PHOTOS_DIR.trimEnd('/')), files.photos)
            File(files.restoreRoot, PREVIOUS).deleteRecursively()
            Result.RESTORED
        } catch (@Suppress("SwallowedException") e: IOException) {
            // The user's data is put back; the failure is reported through the result.
            rollBack(files)
            Result.FAILED
        } finally {
            staged.deleteRecursively()
        }

    /** Moves every current data file into `previous`, then marks that folder complete. */
    private fun moveCurrentAside(files: AppFiles) {
        val previous = File(files.restoreRoot, PREVIOUS)
        previous.deleteRecursively()
        files.databaseFiles.forEach { moveIfExists(it, File(previous, BackupArchive.DATABASE_DIR + it.name)) }
        moveIfExists(files.settings, File(previous, BackupArchive.SETTINGS_DIR + files.settings.name))
        moveIfExists(files.photos, File(previous, BackupArchive.PHOTOS_DIR.trimEnd('/')))
        previous.mkdirs()
        if (!File(previous, COMPLETE_MARKER).createNewFile()) throw IOException("cannot mark $previous")
    }

    /**
     * Puts the data from `previous` back. When `previous` is complete, everything at the data
     * locations came from the backup and is removed first; otherwise the move aside stopped half way
     * and the files still in place are the user's own, so they stay.
     */
    private fun rollBack(files: AppFiles) {
        val previous = File(files.restoreRoot, PREVIOUS)
        if (!previous.isDirectory) return
        if (File(previous, COMPLETE_MARKER).isFile) {
            files.databaseFiles.forEach { it.delete() }
            files.settings.delete()
            files.photos.deleteRecursively()
        }
        files.databaseFiles.forEach { moveIfExists(File(previous, BackupArchive.DATABASE_DIR + it.name), it) }
        moveIfExists(File(previous, BackupArchive.SETTINGS_DIR + files.settings.name), files.settings)
        moveIfExists(File(previous, BackupArchive.PHOTOS_DIR.trimEnd('/')), files.photos)
        previous.deleteRecursively()
    }

    private fun moveIfExists(from: File, to: File) {
        if (from.exists()) moveOrThrow(from, to)
    }

    private fun moveOrThrow(from: File, to: File) {
        to.parentFile?.mkdirs()
        if (!from.renameTo(to)) throw IOException("cannot move $from to $to")
    }

    private const val STAGED = "staged"
    private const val PREVIOUS = "previous"
    private const val COMPLETE_MARKER = ".complete"
}
