package io.github.samuellct.odalo.data.backup

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Names of the automatic backup files, and which old ones to delete. */
object AutoBackupRotation {
    /** Automatic backups kept in the folder (decision of 2026-12-11: one month). */
    const val KEEP = 4

    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
    private val pattern = Regex("""odalo-auto-\d{4}-\d{2}-\d{2}-\d{6}\.zip""")

    /**
     * `odalo-auto-2026-12-11-153012.zip`: sorting the names sorts the backups by date. The seconds
     * keep two runs in the same minute apart; a provider would otherwise add " (1)" to the second
     * name, which the rotation would then never delete.
     */
    fun fileName(at: LocalDateTime): String = "odalo-auto-${at.format(stamp)}.zip"

    /**
     * The automatic backups to delete so that [keep] remain, oldest first. Files with any other name,
     * manual backups included, are never touched.
     */
    fun toDelete(
        names: List<String>,
        keep: Int = KEEP,
    ): List<String> = names.filter { pattern.matches(it) }.sortedDescending().drop(keep).sorted()
}
