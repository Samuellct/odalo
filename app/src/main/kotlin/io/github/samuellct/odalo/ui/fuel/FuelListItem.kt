package io.github.samuellct.odalo.ui.fuel

import io.github.samuellct.odalo.domain.consumption.Consumption
import io.github.samuellct.odalo.domain.consumption.FillConsumption
import io.github.samuellct.odalo.domain.model.FuelEntry
import java.time.LocalDate

/** A line of the fill-up table: a year heading or a fill-up. */
sealed interface FuelListItem {
    data class Year(val year: Int) : FuelListItem

    data class Fill(
        val id: Long,
        val date: LocalDate,
        val odometerKm: Int,
        val volumeMl: Int,
        val totalCents: Int,
        val consumption: FillConsumption,
    ) : FuelListItem
}

/**
 * Fill-ups newest first, with their consumption. Dates show day and month only, so a year heading
 * opens every year except the current one.
 */
fun fuelListItems(entries: List<FuelEntry>, currentYear: Int): List<FuelListItem> = buildList {
    var year: Int? = null
    Consumption.perFillUp(entries).asReversed().forEach { (entry, consumption) ->
        val date = entry.dateTime.toLocalDate()
        if (date.year != year && date.year != currentYear) add(FuelListItem.Year(date.year))
        year = date.year
        add(
            FuelListItem.Fill(
                id = entry.id,
                date = date,
                odometerKm = entry.odometerKm,
                volumeMl = entry.volumeMl,
                totalCents = entry.totalCents,
                consumption = consumption,
            ),
        )
    }
}
