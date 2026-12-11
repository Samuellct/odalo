package io.github.samuellct.odalo.data.photo

import java.io.File
import java.time.Clock
import java.time.Duration

/**
 * Invoice photos of expenses, in the app's private `photos/` folder (carried by the backup).
 * A photo is named after its expense, `expense-<id>-<time>.jpg`; the path stored with the expense
 * is relative to the app's files directory. New photos wait in [stagingDir] until the expense is saved.
 */
class ExpensePhotos(
    private val filesDir: File,
    private val stagingDir: File,
    private val clock: Clock,
) {
    private val photosDir = File(filesDir, PHOTOS_FOLDER)

    /** A fresh file in the staging folder, for a photo being reduced. */
    fun newStagingFile(): File {
        stagingDir.mkdirs()
        return File.createTempFile("staged-", ".jpg", stagingDir)
    }

    /** Moves [staged] next to the other photos under the expense's name; returns the path to store. */
    fun place(staged: File, expenseId: Long): String {
        photosDir.mkdirs()
        val target = File(photosDir, "$PREFIX$expenseId-${clock.millis()}$SUFFIX")
        if (!staged.renameTo(target)) {
            staged.copyTo(target, overwrite = true)
            staged.delete()
        }
        return "$PHOTOS_FOLDER/${target.name}"
    }

    /** The file of a stored path; null when the path does not point inside the photos folder. */
    fun file(relativePath: String): File? {
        val file = File(filesDir, relativePath).canonicalFile
        return file.takeIf { it.parentFile == photosDir.canonicalFile }
    }

    fun delete(relativePath: String?) {
        relativePath?.let(::file)?.delete()
    }

    /**
     * Deletes the expense photos no expense points to ([referenced] holds the stored paths), and
     * staged photos left by a form closed without saving. Other files are left alone.
     */
    fun purgeOrphans(referenced: Set<String>) {
        val kept = referenced.mapNotNull(::file).toSet()
        photosDir.listFiles()
            ?.filter { it.isFile && it.isExpensePhoto() && it.canonicalFile !in kept }
            ?.forEach { it.delete() }
        val cutoff = clock.millis() - STAGING_MAX_AGE.toMillis()
        stagingDir.listFiles()?.filter { it.isFile && it.lastModified() < cutoff }?.forEach { it.delete() }
    }

    private fun File.isExpensePhoto() = name.startsWith(PREFIX) && name.endsWith(SUFFIX)

    companion object {
        const val PHOTOS_FOLDER = "photos"
        private const val PREFIX = "expense-"
        private const val SUFFIX = ".jpg"

        /** A staged photo younger than this may still belong to an open form. */
        private val STAGING_MAX_AGE: Duration = Duration.ofDays(1)
    }
}
