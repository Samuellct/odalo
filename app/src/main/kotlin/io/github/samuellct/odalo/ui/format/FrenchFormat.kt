package io.github.samuellct.odalo.ui.format

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The interface is French only: every number and date goes through these helpers. */
object FrenchFormat {
    val locale: Locale = Locale.FRANCE

    private const val ML_PER_LITRE = 1_000
    private const val MAX_LITRE_DECIMALS = 3

    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", locale)

    /** 15/07/2026 */
    fun date(date: LocalDate): String = date.format(dateFormatter)

    /** Litres from millilitres, without a unit and without trailing zeros: 45 000 mL → "45", 45 500 mL → "45,5". */
    fun litres(millilitres: Int): String {
        val format = DecimalFormat("0.###", DecimalFormatSymbols.getInstance(locale))
        return format.format(BigDecimal(millilitres).movePointLeft(MAX_LITRE_DECIMALS))
    }

    /**
     * Millilitres from a typed amount of litres. Accepts a comma or a dot and surrounding spaces;
     * returns null for anything that is not a positive number with at most 3 decimals.
     */
    fun parseLitres(text: String): Int? = text.trim()
        .replace(',', '.')
        .toBigDecimalOrNull()
        ?.takeIf { it.signum() > 0 && it.scale() <= MAX_LITRE_DECIMALS }
        ?.multiply(BigDecimal(ML_PER_LITRE))
        ?.setScale(0, RoundingMode.UNNECESSARY)
        ?.intValueExact()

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
