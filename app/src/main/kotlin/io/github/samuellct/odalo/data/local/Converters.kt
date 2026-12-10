package io.github.samuellct.odalo.data.local

import androidx.room3.ColumnTypeConverter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Column encodings for java.time values.
 *
 * - [Instant]: epoch milliseconds.
 * - [LocalDate]: ISO text `yyyy-MM-dd`.
 * - [LocalDateTime]: fixed-width text `yyyy-MM-dd'T'HH:mm:ss`, so text order is chronological order.
 */
class Converters {
    @ColumnTypeConverter
    fun instantToEpochMillis(value: Instant?): Long? = value?.toEpochMilli()

    @ColumnTypeConverter
    fun epochMillisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @ColumnTypeConverter
    fun localDateToText(value: LocalDate?): String? = value?.toString()

    @ColumnTypeConverter
    fun textToLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @ColumnTypeConverter
    fun localDateTimeToText(value: LocalDateTime?): String? = value?.format(LOCAL_DATE_TIME)

    @ColumnTypeConverter
    fun textToLocalDateTime(value: String?): LocalDateTime? = value?.let { LocalDateTime.parse(it, LOCAL_DATE_TIME) }

    private companion object {
        val LOCAL_DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    }
}
