package io.github.samuellct.odalo.ui.fuel

import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.model.FuelType
import io.github.samuellct.odalo.ui.format.FrenchNumbers
import io.github.samuellct.odalo.ui.format.NumberInput
import java.math.BigInteger
import java.math.RoundingMode
import java.time.LocalDateTime
import kotlin.math.abs

/** The three linked amounts of a fill-up: any two give the third. */
enum class AmountField { LITRES, UNIT_PRICE, TOTAL }

/** Errors block saving. */
enum class FuelFieldError {
    ODOMETER_INVALID,
    LITRES_INVALID,
    UNIT_PRICE_INVALID,
    TOTAL_INVALID,

    /** Fewer than two of litres, price per litre and total. */
    AMOUNTS_MISSING,
    FUEL_REQUIRED,
}

/** Warnings are shown once, then the fill-up can be saved anyway (a discount, a new odometer…). */
enum class FuelFieldWarning {
    /** Total and litres × price per litre differ by more than one cent. */
    TOTAL_MISMATCH,

    /** Lower than the odometer of the previous fill-up. */
    ODOMETER_BELOW_PREVIOUS,
}

/**
 * What the fill-up form holds while it is being typed. Numbers are kept as typed text. [computed] is
 * the amount filled in by the form from the two others; typing into it makes it a typed one.
 */
data class FuelForm(
    val dateTime: LocalDateTime,
    val odometer: String = "",
    val litres: String = "",
    val unitPrice: String = "",
    val total: String = "",
    val fuelType: FuelType? = null,
    val station: String = "",
    val isFull: Boolean = true,
    val previousMissed: Boolean = false,
    val computed: AmountField? = null,
) {
    fun text(field: AmountField): String = when (field) {
        AmountField.LITRES -> litres
        AmountField.UNIT_PRICE -> unitPrice
        AmountField.TOTAL -> total
    }

    /** Sets one amount as typed, then fills in the missing one when exactly two are known. */
    fun withAmount(field: AmountField, value: String): FuelForm {
        val typed = withText(field, value).copy(computed = computed.takeIf { it != field })
        // A field the user has just emptied stays empty instead of being filled back at once.
        val target = typed.computed ?: typed.onlyBlankAmount()?.takeIf { it != field }
        return if (target == null) typed else typed.computeInto(target)
    }

    /** The single empty amount when the two others are filled in. */
    private fun onlyBlankAmount(): AmountField? = AmountField.entries.filter { text(it).isBlank() }.singleOrNull()

    private fun computeInto(target: AmountField): FuelForm {
        val ml = NumberInput.parseLitres(litres)
        val milli = NumberInput.parseUnitPrice(unitPrice)
        val cents = NumberInput.parseEuros(total)
        val value = when (target) {
            AmountField.LITRES ->
                if (milli == null || cents == null) null else litresFrom(cents, milli)?.let(FrenchNumbers::litres)
            AmountField.UNIT_PRICE ->
                if (ml == null || cents == null) null else unitPriceFrom(cents, ml)?.let(FrenchNumbers::unitPrice)
            AmountField.TOTAL ->
                if (ml == null || milli == null) null else FrenchNumbers.euros(totalFrom(ml, milli))
        }
        return withText(target, value.orEmpty()).copy(computed = target)
    }

    private fun withText(field: AmountField, value: String) = when (field) {
        AmountField.LITRES -> copy(litres = value)
        AmountField.UNIT_PRICE -> copy(unitPrice = value)
        AmountField.TOTAL -> copy(total = value)
    }

    /** One error per invalid field; empty when the form can be saved. */
    fun errors(): Set<FuelFieldError> = buildSet {
        if (NumberInput.parseKm(odometer) == null) add(FuelFieldError.ODOMETER_INVALID)
        if (litres.isNotBlank() && NumberInput.parseLitres(litres) == null) add(FuelFieldError.LITRES_INVALID)
        if (unitPrice.isNotBlank() && NumberInput.parseUnitPrice(unitPrice) == null) {
            add(FuelFieldError.UNIT_PRICE_INVALID)
        }
        if (total.isNotBlank() && NumberInput.parseEuros(total) == null) add(FuelFieldError.TOTAL_INVALID)
        if (amounts() == null && none { it in AMOUNT_ERRORS }) add(FuelFieldError.AMOUNTS_MISSING)
        if (fuelType == null) add(FuelFieldError.FUEL_REQUIRED)
    }

    /** Warnings against the typed values; [previousOdometerKm] is the one of the fill-up just before. */
    fun warnings(previousOdometerKm: Int?): Set<FuelFieldWarning> = buildSet {
        val km = NumberInput.parseKm(odometer)
        if (km != null && previousOdometerKm != null && km < previousOdometerKm) {
            add(FuelFieldWarning.ODOMETER_BELOW_PREVIOUS)
        }
        val typed = allThreeTyped()
        val gapCents = typed?.let { abs(totalFrom(it.volumeMl, it.unitPriceMilli) - it.totalCents) }
        if (gapCents != null && gapCents > TOLERANCE_CENTS) add(FuelFieldWarning.TOTAL_MISMATCH)
    }

    /** The three amounts when the user typed all of them, none being computed. */
    private fun allThreeTyped(): Amounts? = amounts().takeIf {
        computed == null && AmountField.entries.none { field -> text(field).isBlank() }
    }

    /** The fill-up to store, or null while the form has errors. [id] is 0 for a new fill-up. */
    fun toEntry(id: Long, vehicleId: Long): FuelEntry? {
        val km = NumberInput.parseKm(odometer)
        val amounts = amounts()
        val fuel = fuelType
        return if (errors().isNotEmpty() || km == null || amounts == null) {
            null
        } else {
            fuel?.let {
                FuelEntry(
                    id = id,
                    vehicleId = vehicleId,
                    dateTime = dateTime,
                    odometerKm = km,
                    volumeMl = amounts.volumeMl,
                    unitPriceMilli = amounts.unitPriceMilli,
                    totalCents = amounts.totalCents,
                    fuelType = it,
                    station = station.trim().ifEmpty { null },
                    isFull = isFull,
                    previousMissed = previousMissed,
                )
            }
        }
    }

    private data class Amounts(val volumeMl: Int, val unitPriceMilli: Int, val totalCents: Int)

    /** All three amounts once at least two are valid; the third is derived from them. */
    private fun amounts(): Amounts? {
        val ml = NumberInput.parseLitres(litres)
        val milli = NumberInput.parseUnitPrice(unitPrice)
        val cents = NumberInput.parseEuros(total)
        return when {
            ml != null && milli != null && cents != null -> Amounts(ml, milli, cents)
            ml != null && milli != null -> Amounts(ml, milli, totalFrom(ml, milli))
            ml != null && cents != null -> unitPriceFrom(cents, ml)?.let { Amounts(ml, it, cents) }
            milli != null && cents != null -> litresFrom(cents, milli)?.let { Amounts(it, milli, cents) }
            else -> null
        }
    }

    companion object {
        private val AMOUNT_ERRORS = setOf(
            FuelFieldError.LITRES_INVALID,
            FuelFieldError.UNIT_PRICE_INVALID,
            FuelFieldError.TOTAL_INVALID,
        )

        /** Pumps round the total to the cent: a one-cent gap is normal. */
        private const val TOLERANCE_CENTS = 1

        /** Litres are worked out to the centilitre, the precision printed on tickets. */
        private const val LITRE_STEP_ML = 10L

        /** mL × thousandths of a euro per litre = 10⁻⁶ €; one cent is 10⁴ of those. */
        private val CENT_IN_ML_MILLI: BigInteger = BigInteger.valueOf(10_000)

        /** Total in cents, rounded half up. */
        fun totalFrom(volumeMl: Int, unitPriceMilli: Int): Int =
            divideHalfUp(BigInteger.valueOf(volumeMl.toLong() * unitPriceMilli), CENT_IN_ML_MILLI).toInt()

        /** Price per litre in thousandths of a euro, rounded half up; null when it does not fit. */
        fun unitPriceFrom(totalCents: Int, volumeMl: Int): Int? = divideHalfUp(
            BigInteger.valueOf(totalCents.toLong()) * CENT_IN_ML_MILLI,
            BigInteger.valueOf(volumeMl.toLong()),
        ).toPositiveIntOrNull()

        /** Volume in millilitres, rounded half up to the centilitre; null when it does not fit. */
        fun litresFrom(totalCents: Int, unitPriceMilli: Int): Int? {
            val step = BigInteger.valueOf(LITRE_STEP_ML)
            val centilitres = divideHalfUp(
                BigInteger.valueOf(totalCents.toLong()) * CENT_IN_ML_MILLI,
                BigInteger.valueOf(unitPriceMilli.toLong()) * step,
            )
            return (centilitres * step).toPositiveIntOrNull()
        }

        private fun divideHalfUp(dividend: BigInteger, divisor: BigInteger): BigInteger =
            dividend.toBigDecimal().divide(divisor.toBigDecimal(), 0, RoundingMode.HALF_UP).toBigIntegerExact()

        private fun BigInteger.toPositiveIntOrNull(): Int? =
            takeIf { it.signum() > 0 && it.bitLength() < Int.SIZE_BITS }?.toInt()

        fun new(dateTime: LocalDateTime, fuelType: FuelType) = FuelForm(dateTime = dateTime, fuelType = fuelType)

        /**
         * A stored fill-up as text. When its total is litres × price, the total counts as computed,
         * so correcting the litres or the price updates it.
         */
        fun from(entry: FuelEntry) = FuelForm(
            dateTime = entry.dateTime,
            odometer = FrenchNumbers.km(entry.odometerKm),
            litres = FrenchNumbers.litres(entry.volumeMl),
            unitPrice = FrenchNumbers.unitPrice(entry.unitPriceMilli),
            total = FrenchNumbers.euros(entry.totalCents),
            fuelType = entry.fuelType,
            station = entry.station.orEmpty(),
            isFull = entry.isFull,
            previousMissed = entry.previousMissed,
            computed = AmountField.TOTAL.takeIf {
                abs(totalFrom(entry.volumeMl, entry.unitPriceMilli) - entry.totalCents) <= TOLERANCE_CENTS
            },
        )
    }
}
