package io.github.samuellct.odalo.ui.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.stats.Dashboard
import io.github.samuellct.odalo.ui.components.ChartPoint
import io.github.samuellct.odalo.ui.components.MonthColumnChart
import io.github.samuellct.odalo.ui.components.TimeLineChart
import io.github.samuellct.odalo.ui.format.FrenchFormat
import io.github.samuellct.odalo.ui.format.FrenchMonths
import io.github.samuellct.odalo.ui.format.FrenchNumbers
import io.github.samuellct.odalo.ui.format.FrenchStats
import java.math.BigDecimal
import java.math.RoundingMode

private const val LITRES_PER_100_KM_FACTOR = 10.0
private const val MILLI = 1_000.0

@Composable
internal fun ConsumptionChart(dashboard: Dashboard) {
    val points = dashboard.consumptionPoints
    val average = dashboard.averageConsumption
    if (points.isEmpty() || average == null) {
        MutedLine(stringResource(R.string.home_no_data))
        return
    }
    val averageText = FrenchNumbers.consumption(average.volumeMl, average.distanceKm)
    val values = describe(points, R.string.a11y_value_consumption) {
        FrenchFormat.dayMonth(it.at.toLocalDate()) to FrenchNumbers.consumption(it.value.volumeMl, it.value.distanceKm)
    }
    TimeLineChart(
        points = points.map {
            ChartPoint(it.at.toLocalDate(), it.value.volumeMl / (LITRES_PER_100_KM_FACTOR * it.value.distanceKm))
        },
        months = dashboard.months.months,
        yLabel = { oneDecimal(it) },
        description = stringResource(R.string.a11y_consumption_chart, values, averageText),
        reference = average.volumeMl / (LITRES_PER_100_KM_FACTOR * average.distanceKm),
        referenceLabel = stringResource(R.string.chart_average, averageText),
    )
}

@Composable
internal fun UnitPriceChart(dashboard: Dashboard) {
    val points = dashboard.unitPricePoints
    if (points.isEmpty()) {
        MutedLine(stringResource(R.string.home_no_data))
        return
    }
    val values = describe(points, R.string.a11y_value_unit_price) {
        FrenchFormat.dayMonth(it.at.toLocalDate()) to FrenchNumbers.unitPrice(it.value)
    }
    TimeLineChart(
        points = points.map { ChartPoint(it.at.toLocalDate(), it.value / MILLI) },
        months = dashboard.months.months,
        yLabel = { FrenchNumbers.unitPrice(Math.round(it * MILLI).toInt()) },
        description = stringResource(R.string.a11y_unit_price_chart, values),
        lastLabel = stringResource(R.string.chart_last_unit_price, FrenchNumbers.unitPrice(points.last().value)),
    )
}

@Composable
internal fun KmChart(dashboard: Dashboard) {
    val distances = dashboard.monthDistances
    if (distances.all { it.km == 0.0 }) {
        MutedLine(stringResource(R.string.home_no_data))
        return
    }
    val values = describe(distances, R.string.a11y_value_km) {
        FrenchMonths.name(it.month) to FrenchStats.kmRounded(it.km)
    }
    MonthColumnChart(
        values = distances.map { it.km },
        months = distances.map { it.month },
        yLabel = { FrenchStats.kmRounded(it) },
        description = stringResource(R.string.a11y_km_chart, values),
    )
}

@Composable
internal fun OdometerChart(dashboard: Dashboard) {
    val points = dashboard.odometerPoints
    if (points.isEmpty()) {
        MutedLine(stringResource(R.string.home_no_data))
        return
    }
    val values = describe(points, R.string.a11y_value_km) {
        FrenchFormat.dayMonth(it.at.toLocalDate()) to FrenchNumbers.km(it.value)
    }
    TimeLineChart(
        points = points.map { ChartPoint(it.at.toLocalDate(), it.value.toDouble()) },
        months = dashboard.months.months,
        yLabel = { FrenchStats.kmRounded(it) },
        description = stringResource(R.string.a11y_odometer_chart, values),
        lastLabel = stringResource(R.string.chart_last_km, FrenchNumbers.km(points.last().value)),
    )
}

/** "janvier 52,00 euros ; février 61,47 euros": each item through the two-argument [template], for TalkBack. */
@Composable
internal fun <T> describe(items: List<T>, @StringRes template: Int, parts: (T) -> Pair<String, String>): String {
    val pattern = stringResource(template)
    // Items are split by semicolons: their figures already hold decimal commas.
    return items.joinToString(" ; ") { item ->
        val (first, second) = parts(item)
        String.format(FrenchFormat.locale, pattern, first, second)
    }
}

/** 6,4: a chart axis value with one decimal. */
private fun oneDecimal(value: Double): String =
    BigDecimal(value).setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',')
