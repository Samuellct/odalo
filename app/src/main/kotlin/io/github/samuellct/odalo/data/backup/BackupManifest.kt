package io.github.samuellct.odalo.data.backup

import java.io.Reader
import java.time.OffsetDateTime
import java.util.Properties

/**
 * Description of a backup file, stored first in the archive as `manifest.properties`.
 * A restore reads it before touching anything.
 */
data class BackupManifest(
    /** Layout of the archive itself; bumped only if the entries below change. */
    val format: Int = FORMAT,
    /** Room schema version of the saved database. */
    val schemaVersion: Int,
    val createdAt: OffsetDateTime,
    val appVersion: String,
    /** Row count of every table, in schema order. */
    val rowCounts: Map<String, Long>,
) {
    /** Plain `key=value` lines in a fixed order, readable in any text editor. */
    fun toText(): String = buildString {
        appendLine("$KEY_FORMAT=$format")
        appendLine("$KEY_SCHEMA=$schemaVersion")
        appendLine("$KEY_CREATED=$createdAt")
        appendLine("$KEY_APP=$appVersion")
        rowCounts.forEach { (table, count) -> appendLine("$ROWS_PREFIX$table=$count") }
    }

    companion object {
        const val FORMAT = 1
        const val ENTRY_NAME = "manifest.properties"

        private const val KEY_FORMAT = "format"
        private const val KEY_SCHEMA = "schemaVersion"
        private const val KEY_CREATED = "createdAt"
        private const val KEY_APP = "appVersion"
        private const val ROWS_PREFIX = "rows."

        /** Reads a manifest written by [toText]; throws [InvalidBackupException] if a field is missing. */
        fun parse(reader: Reader): BackupManifest {
            val props = Properties().apply { load(reader) }
            fun required(key: String): String =
                props.getProperty(key) ?: throw InvalidBackupException("manifest field $key is missing")
            return try {
                BackupManifest(
                    format = required(KEY_FORMAT).toInt(),
                    schemaVersion = required(KEY_SCHEMA).toInt(),
                    createdAt = OffsetDateTime.parse(required(KEY_CREATED)),
                    appVersion = required(KEY_APP),
                    rowCounts = props.stringPropertyNames()
                        .filter { it.startsWith(ROWS_PREFIX) }
                        .sorted()
                        .associate { it.removePrefix(ROWS_PREFIX) to props.getProperty(it).toLong() },
                )
            } catch (e: NumberFormatException) {
                throw InvalidBackupException("manifest has a malformed number", e)
            } catch (e: java.time.format.DateTimeParseException) {
                throw InvalidBackupException("manifest has a malformed date", e)
            }
        }
    }
}

/** The file is not an Odalo backup, or it is damaged. */
open class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** The backup comes from a newer version of the app, whose database this version cannot read. */
class NewerBackupException(message: String) : InvalidBackupException(message)
