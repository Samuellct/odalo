package io.github.samuellct.odalo.data.backup

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.StringReader
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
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

    /**
     * Extracts a backup into the empty folder [target] and returns its manifest.
     *
     * The manifest must come first and allow this app version to read the database
     * ([maxSchemaVersion]). Only [databaseEntry], [settingsEntry] and files under `photos/` are
     * accepted; any other name, including one that would land outside [target], rejects the file.
     *
     * @throws InvalidBackupException when the file is not a usable backup.
     */
    fun extract(
        input: InputStream,
        target: File,
        maxSchemaVersion: Int,
        databaseEntry: String,
        settingsEntry: String,
    ): BackupManifest {
        try {
            val zip = ZipInputStream(input)
            val first = zip.nextEntry
            ensure(first?.name == BackupManifest.ENTRY_NAME) { "no manifest first" }
            val manifest = BackupManifest.parse(StringReader(zip.readBytes().decodeToString()))
            if (manifest.format > BackupManifest.FORMAT || manifest.schemaVersion > maxSchemaVersion) {
                throw NewerBackupException("format ${manifest.format}, schema ${manifest.schemaVersion}")
            }
            var hasDatabase = false
            generateSequence { zip.nextEntry }.filterNot { it.isDirectory }.forEach { entry ->
                val name = entry.name
                val allowed = name == databaseEntry || name == settingsEntry ||
                    (name.startsWith(PHOTOS_DIR) && isSafeRelativePath(name))
                ensure(allowed) { "unexpected entry $name" }
                val file = File(target, name)
                ensure(file.canonicalPath.startsWith(target.canonicalPath + File.separator)) {
                    "entry $name leaves the target folder"
                }
                file.parentFile?.mkdirs()
                file.outputStream().use { zip.copyTo(it) }
                if (name == databaseEntry) hasDatabase = true
            }
            ensure(hasDatabase) { "no database" }
            return manifest
        } catch (e: ZipException) {
            throw InvalidBackupException("not a ZIP file", e)
        }
    }

    private inline fun ensure(condition: Boolean, message: () -> String) {
        if (!condition) throw InvalidBackupException(message())
    }

    private fun isSafeRelativePath(name: String): Boolean =
        !name.startsWith("/") && '\\' !in name && name.split('/').none { it == ".." || it == "." || it.isEmpty() }

    private fun ZipOutputStream.putFile(name: String, file: File) {
        putNextEntry(ZipEntry(name))
        file.inputStream().use { it.copyTo(this) }
        closeEntry()
    }
}
