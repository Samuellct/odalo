package io.github.samuellct.odalo.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class AutoBackupRotationTest {
    @Test
    fun fileNameSortsByDateAndTime() {
        val name = AutoBackupRotation.fileName(LocalDateTime.of(2026, 12, 11, 9, 5, 7))

        assertEquals("odalo-auto-2026-12-11-090507.zip", name)
    }

    @Test
    fun keepsTheFourNewestAndDeletesTheRestOldestFirst() {
        val names = (1..6).map { AutoBackupRotation.fileName(LocalDateTime.of(2026, 11, it * 4, 3, 0)) }.shuffled()

        assertEquals(
            listOf("odalo-auto-2026-11-04-030000.zip", "odalo-auto-2026-11-08-030000.zip"),
            AutoBackupRotation.toDelete(names),
        )
    }

    @Test
    fun otherFilesAreNeverDeleted() {
        val names = listOf(
            "odalo-2026-12-11.zip",
            "odalo-auto-2026-12-11-090507.zip.bak",
            "odalo-auto-2026-12-11-090507 (1).zip",
            "odalo-auto-2026-12-11-0905.zip",
            "notes.txt",
            "odalo-auto-2020-01-01.zip",
        ) + (1..5).map { AutoBackupRotation.fileName(LocalDateTime.of(2026, 12, it, 3, 0)) }

        assertEquals(listOf("odalo-auto-2026-12-01-030000.zip"), AutoBackupRotation.toDelete(names))
    }

    @Test
    fun fewerThanFourMeansNothingToDelete() {
        val names = (1..3).map { AutoBackupRotation.fileName(LocalDateTime.of(2026, 12, it, 3, 0)) }

        assertEquals(emptyList<String>(), AutoBackupRotation.toDelete(names))
    }
}
