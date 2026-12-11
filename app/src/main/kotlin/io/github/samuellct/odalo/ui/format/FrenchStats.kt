package io.github.samuellct.odalo.ui.format

import io.github.samuellct.odalo.ui.format.FrenchNumbers.THIN_SPACE
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

/** Figures of the statistics, for display only: forms read and write through [FrenchNumbers]. */
object FrenchStats {
    private const val CENT_DECIMALS = 2

    /** 1 812,47: euros from cents with grouped thousands. */
    fun amount(cents: Long): String {
        val symbols = DecimalFormatSymbols.getInstance(FrenchFormat.locale).apply { groupingSeparator = THIN_SPACE }
        return DecimalFormat("#,##0.00", symbols).format(BigDecimal(cents).movePointLeft(CENT_DECIMALS))
    }

    /** 0,15: euros per km, rounded half up to the cent. */
    fun eurosPerKm(value: Double): String =
        BigDecimal(value).setScale(CENT_DECIMALS, RoundingMode.HALF_UP).toPlainString().replace('.', ',')

    /** 12 034: a distance rounded to the kilometre. */
    fun kmRounded(km: Double): String = FrenchNumbers.km(BigDecimal(km).setScale(0, RoundingMode.HALF_UP).toInt())

    /** 61 %: a share given in thousandths, rounded half up to the whole percent. */
    fun percent(perMille: Int): String =
        BigDecimal(perMille).movePointLeft(1).setScale(0, RoundingMode.HALF_UP).toPlainString() + THIN_SPACE + "%"
}
