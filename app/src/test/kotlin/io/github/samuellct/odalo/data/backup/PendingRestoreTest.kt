package io.github.samuellct.odalo.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PendingRestoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var files: AppFiles

    @Before
    fun setUp() {
        val root = tmp.root
        files = AppFiles(
            database = File(root, "databases/odalo.db"),
            settings = File(root, "files/datastore/settings.preferences_pb"),
            photos = File(root, "files/photos"),
            restoreRoot = File(root, "restore"),
        )
        write(files.database, "old db")
        write(File(files.database.path + "-wal"), "old wal")
        write(files.settings, "old settings")
        write(File(files.photos, "old.jpg"), "old photo")
    }

    @Test
    fun nothingStagedLeavesDataAlone() {
        assertNull(PendingRestore.applyIfStaged(files))
        assertEquals("old db", files.database.readText())
    }

    @Test
    fun unconfirmedBackupIsDroppedAtStart() {
        stage(PendingRestore.pendingDir(files))

        assertNull(PendingRestore.applyIfStaged(files))
        assertEquals("old db", files.database.readText())
        assertFalse(PendingRestore.pendingDir(files).exists())
    }

    @Test
    fun confirmedBackupReplacesEveryDataFile() {
        stage(PendingRestore.pendingDir(files))
        PendingRestore.confirm(files)

        assertEquals(PendingRestore.Result.RESTORED, PendingRestore.applyIfStaged(files))
        assertEquals("new db", files.database.readText())
        assertFalse(File(files.database.path + "-wal").exists())
        assertEquals("new settings", files.settings.readText())
        assertEquals(listOf("new.jpg"), files.photos.list()!!.toList())
        assertEquals(emptyList<String>(), files.restoreRoot.list()!!.toList())
    }

    @Test
    fun backupWithoutSettingsOrPhotosLeavesNone() {
        val pending = PendingRestore.pendingDir(files)
        write(File(pending, "database/odalo.db"), "new db")
        PendingRestore.confirm(files)

        assertEquals(PendingRestore.Result.RESTORED, PendingRestore.applyIfStaged(files))
        assertFalse(files.settings.exists())
        assertFalse(files.photos.exists())
    }

    @Test
    fun stagedBackupWithoutDatabaseFailsAndKeepsData() {
        write(File(files.restoreRoot, "staged/settings/settings.preferences_pb"), "new settings")

        assertEquals(PendingRestore.Result.FAILED, PendingRestore.applyIfStaged(files))
        assertEquals("old db", files.database.readText())
        assertEquals("old settings", files.settings.readText())
    }

    @Test
    fun swapInterruptedAfterMovingAsideIsUndoneAtNextStart() {
        // State after a crash: old data fully moved aside, part of the backup already in place.
        val previous = File(files.restoreRoot, "previous")
        files.database.renameToChecked(File(previous, "database/odalo.db"))
        File(files.database.path + "-wal").renameToChecked(File(previous, "database/odalo.db-wal"))
        files.settings.renameToChecked(File(previous, "settings/settings.preferences_pb"))
        files.photos.renameToChecked(File(previous, "photos"))
        File(previous, ".complete").createNewFile()
        write(files.database, "half restored db")

        assertNull(PendingRestore.applyIfStaged(files))
        assertEquals("old db", files.database.readText())
        assertEquals("old wal", File(files.database.path + "-wal").readText())
        assertEquals("old settings", files.settings.readText())
        assertEquals("old photo", File(files.photos, "old.jpg").readText())
        assertFalse(previous.exists())
    }

    @Test
    fun swapInterruptedWhileMovingAsideKeepsFilesStillInPlace() {
        // Crash in the middle of the move aside: the database is aside, the rest still in place.
        val previous = File(files.restoreRoot, "previous")
        files.database.renameToChecked(File(previous, "database/odalo.db"))

        assertNull(PendingRestore.applyIfStaged(files))
        assertEquals("old db", files.database.readText())
        assertEquals("old settings", files.settings.readText())
        assertEquals("old photo", File(files.photos, "old.jpg").readText())
    }

    private fun stage(dir: File) {
        write(File(dir, "database/odalo.db"), "new db")
        write(File(dir, "settings/settings.preferences_pb"), "new settings")
        write(File(dir, "photos/new.jpg"), "new photo")
    }

    private fun write(file: File, text: String) {
        file.parentFile!!.mkdirs()
        file.writeText(text)
    }

    private fun File.renameToChecked(to: File) {
        to.parentFile!!.mkdirs()
        check(renameTo(to)) { "rename $this" }
    }
}
