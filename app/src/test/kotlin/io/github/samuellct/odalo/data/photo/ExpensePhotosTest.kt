package io.github.samuellct.odalo.data.photo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class ExpensePhotosTest {
    @get:Rule val temp = TemporaryFolder()

    private val now = Instant.parse("2026-12-11T15:00:00Z")
    private val filesDir by lazy { temp.newFolder("files") }
    private val stagingDir by lazy { File(temp.root, "cache/staged") }
    private val photos by lazy { ExpensePhotos(filesDir, stagingDir, Clock.fixed(now, ZoneOffset.UTC)) }

    private fun staged(content: String): File = photos.newStagingFile().apply { writeText(content) }

    private fun photoNames(): Set<String> = File(filesDir, "photos").list().orEmpty().toSet()

    @Test
    fun `a placed photo is named after its expense and leaves the staging folder`() {
        val source = staged("invoice")
        val path = photos.place(source, expenseId = 12)
        assertEquals("photos/expense-12-${now.toEpochMilli()}.jpg", path)
        assertEquals("invoice", photos.file(path)?.readText())
        assertFalse(source.exists())
    }

    @Test
    fun `deleting a stored path removes its file`() {
        val path = photos.place(staged("invoice"), expenseId = 12)
        photos.delete(path)
        assertTrue(photoNames().isEmpty())
    }

    @Test
    fun `paths that leave the photos folder are refused`() {
        File(filesDir, "settings.preferences_pb").writeText("keep")
        assertNull(photos.file("photos/../settings.preferences_pb"))
        photos.delete("photos/../settings.preferences_pb")
        assertTrue(File(filesDir, "settings.preferences_pb").exists())
    }

    @Test
    fun `purge deletes photos no expense points to and keeps the others`() {
        val kept = photos.place(staged("kept"), expenseId = 1)
        val orphan = photos.place(staged("orphan"), expenseId = 2)
        val foreign = File(filesDir, "photos/other.jpg").apply { writeText("not ours") }
        photos.purgeOrphans(referenced = setOf(kept))
        assertEquals(setOf(kept.substringAfter('/'), foreign.name), photoNames())
        assertNull(photos.file(orphan)?.takeIf { it.exists() })
    }

    @Test
    fun `purge deletes staged photos older than a day only`() {
        val old = staged("old").apply { setLastModified(now.minus(Duration.ofDays(2)).toEpochMilli()) }
        val fresh = staged("fresh").apply { setLastModified(now.minus(Duration.ofHours(1)).toEpochMilli()) }
        photos.purgeOrphans(referenced = emptySet())
        assertFalse(old.exists())
        assertTrue(fresh.exists())
    }
}
