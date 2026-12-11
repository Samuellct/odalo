package io.github.samuellct.odalo.ui.format

import java.math.RoundingMode

/**
 * Numbers typed in a field, read into the stored integer units. A comma or a dot works as the
 * decimal mark; anything else (negative, zero, too many decimals, too large) gives null.
 */
object NumberInput {
    private const val LITRE_DECIMALS = 3
    private const val CENT_DECIMALS = 2
    private const val MILLI_DECIMALS = 3

    /** Millilitres from litres, at most 3 decimals. */
    fun parseLitres(text: String): Int? = parseScaled(text, LITRE_DECIMALS)

    /** Cents from euros, at most 2 decimals. */
    fun parseEuros(text: String): Int? = parseScaled(text, CENT_DECIMALS)

    /** Thousandths of a euro from a price per litre, at most 3 decimals. */
    fun parseUnitPrice(text: String): Int? = parseScaled(text, MILLI_DECIMALS)

    /** Kilometres from an odometer: a whole number, zero included, spaces between thousands allowed. */
    fun parseKm(text: String): Int? = text.filterNot { it == ' ' || it == ' ' || it == FrenchNumbers.THIN_SPACE }
        .takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
        ?.toIntOrNull()

    private fun parseScaled(text: String, decimals: Int): Int? = text.trim()
        .replace(',', '.')
        .toBigDecimalOrNull()
        ?.takeIf { it.signum() > 0 && it.scale() <= decimals }
        ?.movePointRight(decimals)
        ?.setScale(0, RoundingMode.UNNECESSARY)
        ?.runCatching { intValueExact() }
        ?.getOrNull()
}
