package io.github.samuellct.odalo.ui.format

import io.github.samuellct.odalo.domain.period.DateWindow
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The interface is French only: every date goes through these helpers, numbers through
 * [FrenchNumbers], typed numbers through [NumberInput].
 */
object FrenchFormat {
    val locale: Locale = Locale.FRANCE

    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", locale)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("dd/MM", locale)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val dayShortMonthFormatter = DateTimeFormatter.ofPattern("dd MMM", locale)

    /** 15/07/2026 */
    fun date(date: LocalDate): String = date.format(dateFormatter)

    /** 15/07, for tables that show the year apart. */
    fun dayMonth(date: LocalDate): String = date.format(dayMonthFormatter)

    /** 04 déc., for one-line summaries. */
    fun dayShortMonth(date: LocalDate): String = date.format(dayShortMonthFormatter)

    /** "2026" for a calendar year, "15/07/2026 au 14/07/2027" for any other window. */
    fun window(window: DateWindow): String {
        val start = window.start
        val isCalendarYear = start.dayOfYear == 1 && window.endInclusive == start.withDayOfYear(start.lengthOfYear())
        return if (isCalendarYear) start.year.toString() else "${date(start)} au ${date(window.endInclusive)}"
    }

    /** 07:05, on the 24-hour clock. */
    fun time(time: LocalTime): String = time.format(timeFormatter)

    /**
     * The Material 3 date picker works in UTC milliseconds at midnight. Converting through the
     * phone's time zone instead would shift the date by one day for zones west of UTC and is a
     * classic source of off-by-one bugs, so both directions go through UTC.
     */
    fun datePickerMillisToDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    fun dateToDatePickerMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Calendar year of "now" in the clock's zone (the phone's zone in the app, Europe/Paris in practice). */
    fun currentYear(clock: Clock): Int = LocalDate.now(clock).year
}
