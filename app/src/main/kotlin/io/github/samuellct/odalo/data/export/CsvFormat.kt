package io.github.samuellct.odalo.data.export

import io.github.samuellct.odalo.domain.consumption.Consumption
import io.github.samuellct.odalo.domain.consumption.FillConsumption
import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.model.Trip
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The three export files, in the international CSV form chosen on 2026-12-11 (RFC 4180): comma
 * separator, point decimals, UTF-8 without BOM, ISO 8601 dates, CRLF line ends. Codes (fuel,
 * category, state) are the stored names, stable across languages. Plain JVM code, unit tested.
 */
object CsvFormat {
    val FUEL_HEADER = listOf(
        "vehicule", "date", "kilometrage", "litres", "prix_litre", "total_eur", "carburant", "station",
        "plein_complet", "plein_precedent_oublie", "conso_l_100", "conso_motif",
    )
    val EXPENSE_HEADER = listOf("vehicule", "date", "categorie", "montant_eur", "kilometrage", "note")
    val TRIP_HEADER = listOf("vehicule", "debut", "fin", "distance_km", "duree_min", "etat")

    private val localDateTime = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    private val offsetDateTime = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX")
    private const val MONEY_DECIMALS = 2
    private const val MILLI_DECIMALS = 3
    private const val CONSUMPTION_DECIMALS = 2
    private const val TENTHS_OF_KM_PER_KM = 10

    /** Fill-ups in date order with their consumption, or the reason code when there is none. */
    fun fuelRows(
        entries: List<FuelEntry>,
        vehicleNames: Map<Long, String>,
    ): List<List<String?>> = entries.groupBy { it.vehicleId }.flatMap { (vehicleId, ofVehicle) ->
        Consumption.perFillUp(ofVehicle).map { (entry, consumption) ->
            listOf(
                vehicleNames[vehicleId],
                entry.dateTime.format(localDateTime),
                entry.odometerKm.toString(),
                decimal(entry.volumeMl, MILLI_DECIMALS),
                decimal(entry.unitPriceMilli, MILLI_DECIMALS),
                money(entry.totalCents),
                entry.fuelType.name,
                entry.station,
                entry.isFull.toString(),
                entry.previousMissed.toString(),
                (consumption as? FillConsumption.Measured)?.let { per100(it) },
                (consumption as? FillConsumption.Missing)?.reason?.name,
            )
        }
    }

    fun expenseRows(
        expenses: List<Expense>,
        vehicleNames: Map<Long, String>,
    ): List<List<String?>> = expenses.sortedWith(compareBy({ it.date }, { it.id })).map {
        listOf(
            vehicleNames[it.vehicleId],
            it.date.toString(),
            it.category.name,
            money(it.amountCents),
            it.odometerKm?.toString(),
            it.note,
        )
    }

    /** Trip times in [zone], the phone's own, with their offset so summer time stays unambiguous. */
    fun tripRows(
        trips: List<Trip>,
        vehicleNames: Map<Long, String>,
        zone: ZoneId,
    ): List<List<String?>> = trips.sortedBy { it.startedAt }.map { trip ->
        listOf(
            vehicleNames[trip.vehicleId],
            trip.startedAt.atZone(zone).format(offsetDateTime),
            trip.endedAt?.atZone(zone)?.format(offsetDateTime),
            decimal(trip.distanceM, MILLI_DECIMALS),
            trip.endedAt?.let { Duration.between(trip.startedAt, it).toMinutes().toString() },
            trip.state.name,
        )
    }

    /** One CSV document: the header, then the rows; an empty field for null. */
    fun document(
        header: List<String>,
        rows: List<List<String?>>,
    ): String = buildString {
        (listOf(header) + rows).forEach { fields ->
            append(fields.joinToString(",") { field(it) })
            append("\r\n")
        }
    }

    /** Quoted only when needed: a comma, a quote or a line break; inner quotes are doubled. */
    fun field(value: String?): String = when {
        value == null -> ""
        value.any { it == ',' || it == '"' || it == '\n' || it == '\r' } -> "\"" + value.replace("\"", "\"\"") + "\""
        else -> value
    }

    private fun money(cents: Int): String = BigDecimal(cents).movePointLeft(MONEY_DECIMALS).toPlainString()

    /** Thousandths to units, trailing zeros dropped: 41250 → 41.25, 40000 → 40. */
    private fun decimal(
        thousandths: Int,
        decimals: Int,
    ): String = BigDecimal(thousandths).movePointLeft(decimals).stripTrailingZeros().toPlainString()

    private fun per100(measured: FillConsumption.Measured): String = BigDecimal(measured.volumeMl)
        .divide(BigDecimal(measured.distanceKm * TENTHS_OF_KM_PER_KM), CONSUMPTION_DECIMALS, RoundingMode.HALF_UP)
        .toPlainString()
}
