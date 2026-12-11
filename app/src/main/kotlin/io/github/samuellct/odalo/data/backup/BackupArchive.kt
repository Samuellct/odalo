package io.github.samuellct.odalo.data.backup

import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Layout of a backup ZIP. Plain JVM code, so it is unit tested without a phone.
 *
 * ```
 * manifest.properties
 * database/odalo.db
 * settings/settings.preferences_pb
 * photos/...
 * ```
 */
object BackupArchive {
    const val DATABASE_DIR = "database/"
    const val SETTINGS_DIR = "settings/"
    const val PHOTOS_DIR = "photos/"

    /** A file to store, and its path inside the archive. */
    data class Source(val entryName: String, val file: File)

    /**
     * Writes the manifest, then [sources] in order, then every file under [photosDir] (if it exists).
     * The stream is finished but not closed.
     */
    fun write(
        out: OutputStream,
        manifest: BackupManifest,
        sources: List<Source>,
        photosDir: File?,
    ) {
        val zip = ZipOutputStream(out)
        zip.putNextEntry(ZipEntry(BackupManifest.ENTRY_NAME))
        zip.write(manifest.toText().toByteArray(Charsets.UTF_8))
        zip.closeEntry()
        sources.forEach { zip.putFile(it.entryName, it.file) }
        photosDir?.takeIf { it.isDirectory }?.let { root ->
            root.walkTopDown()
                .filter { it.isFile }
                .sortedBy { it.relativeTo(root).invariantSeparatorsPath }
                .forEach { zip.putFile(PHOTOS_DIR + it.relativeTo(root).invariantSeparatorsPath, it) }
        }
        zip.finish()
    }

    private fun ZipOutputStream.putFile(name: String, file: File) {
        putNextEntry(ZipEntry(name))
        file.inputStream().use { it.copyTo(this) }
        closeEntry()
    }
}
