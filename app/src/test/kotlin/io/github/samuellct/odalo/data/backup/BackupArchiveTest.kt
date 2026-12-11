package io.github.samuellct.odalo.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.time.OffsetDateTime
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupArchiveTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val manifest = BackupManifest(
        schemaVersion = 2,
        createdAt = OffsetDateTime.parse("2026-12-11T14:30:00+01:00"),
        appVersion = "0.1",
        rowCounts = linkedMapOf("vehicle" to 1L, "fuel_entry" to 12L, "trip_point" to 0L),
    )

    @Test
    fun manifestSurvivesTextRoundTrip() {
        val parsed = BackupManifest.parse(StringReader(manifest.toText()))

        assertEquals(manifest.copy(rowCounts = manifest.rowCounts.toSortedMap()), parsed)
    }

    @Test
    fun manifestTextIsPlainKeyValueLines() {
        val lines = manifest.toText().lines().filter { it.isNotEmpty() }

        assertEquals(
            listOf(
                "format=1",
                "schemaVersion=2",
                "createdAt=2026-12-11T14:30+01:00",
                "appVersion=0.1",
                "rows.vehicle=1",
                "rows.fuel_entry=12",
                "rows.trip_point=0",
            ),
            lines,
        )
    }

    @Test
    fun manifestWithoutSchemaVersionIsRejected() {
        val text = manifest.toText().lines().filterNot { it.startsWith("schemaVersion") }.joinToString("\n")

        assertThrows(InvalidBackupException::class.java) { BackupManifest.parse(StringReader(text)) }
    }

    @Test
    fun manifestWithMalformedNumberIsRejected() {
        val text = manifest.toText().replace("schemaVersion=2", "schemaVersion=two")

        assertThrows(InvalidBackupException::class.java) { BackupManifest.parse(StringReader(text)) }
    }

    @Test
    fun archiveHoldsManifestFirstThenSourcesThenPhotos() {
        val db = tmp.newFile("odalo.db").apply { writeText("db") }
        val settings = tmp.newFile("settings.preferences_pb").apply { writeText("prefs") }
        val photos = tmp.newFolder("photos")
        photos.resolve("expense").mkdirs()
        photos.resolve("expense/b.jpg").writeText("b")
        photos.resolve("a.jpg").writeText("a")

        val entries = zipEntries(
            listOf(
                BackupArchive.Source("database/odalo.db", db),
                BackupArchive.Source("settings/settings.preferences_pb", settings),
            ),
            photos,
        )

        assertEquals(
            listOf(
                "manifest.properties",
                "database/odalo.db",
                "settings/settings.preferences_pb",
                "photos/a.jpg",
                "photos/expense/b.jpg",
            ),
            entries.keys.toList(),
        )
        assertEquals("db", entries["database/odalo.db"])
        assertEquals("b", entries["photos/expense/b.jpg"])
        assertEquals(manifest.toText(), entries["manifest.properties"])
    }

    @Test
    fun missingPhotoFolderGivesNoPhotoEntry() {
        val db = tmp.newFile("odalo.db").apply { writeText("db") }

        val entries = zipEntries(listOf(BackupArchive.Source("database/odalo.db", db)), tmp.root.resolve("none"))

        assertEquals(listOf("manifest.properties", "database/odalo.db"), entries.keys.toList())
    }

    @Test
    fun extractGivesBackManifestAndFiles() {
        val db = tmp.newFile("odalo.db").apply { writeText("db") }
        val photos = tmp.newFolder("photos").apply { resolve("a.jpg").writeText("a") }
        val bytes = ByteArrayOutputStream().also {
            BackupArchive.write(it, manifest, listOf(BackupArchive.Source(DB_ENTRY, db)), photos)
        }.toByteArray()
        val target = tmp.newFolder("out")

        val read = extract(bytes, target)

        assertEquals(2, read.schemaVersion)
        assertEquals("db", target.resolve(DB_ENTRY).readText())
        assertEquals("a", target.resolve("photos/a.jpg").readText())
    }

    @Test
    fun backupFromNewerSchemaIsRejectedAsNewer() {
        val bytes = rawZip(manifest.copy(schemaVersion = 3).toText(), DB_ENTRY to "db")

        assertThrows(NewerBackupException::class.java) { extract(bytes, tmp.newFolder("out")) }
    }

    @Test
    fun fileWithoutManifestIsRejected() {
        val bytes = rawZip(null, DB_ENTRY to "db")

        assertThrows(InvalidBackupException::class.java) { extract(bytes, tmp.newFolder("out")) }
    }

    @Test
    fun fileThatIsNotAZipIsRejected() {
        val bytes = "plain text, not an archive".toByteArray()

        assertThrows(InvalidBackupException::class.java) { extract(bytes, tmp.newFolder("out")) }
    }

    @Test
    fun backupWithoutDatabaseIsRejected() {
        val bytes = rawZip(manifest.toText(), "photos/a.jpg" to "a")

        assertThrows(InvalidBackupException::class.java) { extract(bytes, tmp.newFolder("out")) }
    }

    @Test
    fun unexpectedEntryIsRejected() {
        val bytes = rawZip(manifest.toText(), DB_ENTRY to "db", "scripts/run.sh" to "x")

        assertThrows(InvalidBackupException::class.java) { extract(bytes, tmp.newFolder("out")) }
    }

    @Test
    fun entryClimbingOutOfTheFolderIsRejectedAndNothingLandsOutside() {
        val bytes = rawZip(manifest.toText(), DB_ENTRY to "db", "photos/../../evil.txt" to "x")
        val target = tmp.newFolder("out")

        assertThrows(InvalidBackupException::class.java) { extract(bytes, target) }
        assertEquals(false, tmp.root.resolve("evil.txt").exists())
    }

    private fun extract(bytes: ByteArray, target: java.io.File) =
        BackupArchive.extract(bytes.inputStream(), target, maxSchemaVersion = 2, DB_ENTRY, SETTINGS_ENTRY)

    /** A ZIP written by hand, to build files the app itself would never write. */
    private fun rawZip(manifestText: String?, vararg entries: Pair<String, String>): ByteArray =
        ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zip ->
                manifestText?.let {
                    zip.putNextEntry(ZipEntry(BackupManifest.ENTRY_NAME))
                    zip.write(it.toByteArray())
                }
                entries.forEach { (name, text) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(text.toByteArray())
                }
            }
        }.toByteArray()

    private fun zipEntries(
        sources: List<BackupArchive.Source>,
        photos: java.io.File?,
    ): Map<String, String> {
        val bytes = ByteArrayOutputStream().also { BackupArchive.write(it, manifest, sources, photos) }.toByteArray()
        val result = linkedMapOf<String, String>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { result[it.name] = zip.readBytes().decodeToString() }
        }
        return result
    }

    private companion object {
        const val DB_ENTRY = "database/odalo.db"
        const val SETTINGS_ENTRY = "settings/settings.preferences_pb"
    }
}
