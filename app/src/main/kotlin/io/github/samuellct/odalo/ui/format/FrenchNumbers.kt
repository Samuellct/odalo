package io.github.samuellct.odalo.ui.format

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

/** Figures as shown in the interface: decimal comma, narrow no-break space between thousands. */
object FrenchNumbers {
    /** Thousands separator of French figures. */
    const val THIN_SPACE = ' '

    private const val LITRE_DECIMALS = 3
    private const val CENT_DECIMALS = 2
    private const val MILLI_DECIMALS = 3
    private const val CONSUMPTION_DECIMALS = 1
    private const val TENTHS_OF_KM_PER_KM = 10L

    /** 84 312 */
    fun km(km: Int): String {
        val symbols = DecimalFormatSymbols.getInstance(FrenchFormat.locale).apply { groupingSeparator = THIN_SPACE }
        return DecimalFormat("#,##0", symbols).format(km.toLong())
    }

    /** Litres from millilitres, without a unit and without trailing zeros: 45 000 mL → "45", 45 500 mL → "45,5". */
    fun litres(millilitres: Int): String {
        val format = DecimalFormat("0.###", DecimalFormatSymbols.getInstance(FrenchFormat.locale))
        return format.format(BigDecimal(millilitres).movePointLeft(LITRE_DECIMALS))
    }

    /** 41,20: litres from millilitres with exactly two decimals, as on a pump. */
    fun litresTwoDecimals(millilitres: Int): String =
        fixed(BigDecimal(millilitres).movePointLeft(LITRE_DECIMALS), CENT_DECIMALS)

    /** 69,59: euros from cents. */
    fun euros(cents: Int): String = fixed(BigDecimal(cents).movePointLeft(CENT_DECIMALS), CENT_DECIMALS)

    /** 1,689: euros per litre from thousandths of a euro. */
    fun unitPrice(milli: Int): String = fixed(BigDecimal(milli).movePointLeft(MILLI_DECIMALS), MILLI_DECIMALS)

    /** 6,7: litres per 100 km, rounded half up to one decimal. */
    fun consumption(volumeMl: Int, distanceKm: Int): String = fixed(
        BigDecimal(volumeMl).divide(
            BigDecimal(distanceKm * TENTHS_OF_KM_PER_KM),
            CONSUMPTION_DECIMALS,
            RoundingMode.HALF_UP,
        ),
        CONSUMPTION_DECIMALS,
    )

    private fun fixed(value: BigDecimal, decimals: Int): String =
        value.setScale(decimals, RoundingMode.HALF_UP).toPlainString().replace('.', ',')
}
