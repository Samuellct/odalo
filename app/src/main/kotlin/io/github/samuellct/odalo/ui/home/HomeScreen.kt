package io.github.samuellct.odalo.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.stats.Dashboard
import io.github.samuellct.odalo.domain.stats.RecentEvent
import io.github.samuellct.odalo.ui.components.DataTable
import io.github.samuellct.odalo.ui.components.EventRow
import io.github.samuellct.odalo.ui.components.FabClearance
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.HeroFigure
import io.github.samuellct.odalo.ui.components.MonthBars
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SectionLabel
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.expense.label
import io.github.samuellct.odalo.ui.format.FrenchFormat
import io.github.samuellct.odalo.ui.format.FrenchMonths
import io.github.samuellct.odalo.ui.format.FrenchNumbers
import io.github.samuellct.odalo.ui.format.FrenchStats

/** Number of months in the table under the month chart, the current one first. */
private const val TABLE_MONTHS = 3

/** Shares of the width of the month table: the month name is a little wider. */
private val MONTH_TABLE_WEIGHTS = listOf(1.2f, 1f, 1f, 1f)

/**
 * The Accueil tab: the last twelve months at a glance, then every chart below. [onScrolledChange]
 * tells whether the page has left its top, so the floating button can shrink to its icon.
 */
@Composable
fun HomeScreen(
    onOpenFill: (Long) -> Unit,
    onOpenExpense: (Long) -> Unit,
    onScrolledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    LaunchedEffect(scroll) { snapshotFlow { scroll.value > 0 }.collect(onScrolledChange) }
    val current = dashboard ?: return
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = ScreenMargin),
    ) {
        Spacer(Modifier.height(SpaceMd))
        Average(current)
        Section(R.string.home_latest_events, visible = current.latestEvents.isNotEmpty()) {
            current.latestEvents.forEach { event ->
                Event(event, onOpenFill, onOpenExpense)
                Hairline()
            }
        }
        Section(R.string.home_cost_per_month, ruleAbove = current.latestEvents.isEmpty()) { CostPerMonth(current) }
        Section(R.string.home_consumption_chart, ruleAbove = false) { ConsumptionChart(current) }
        Section(R.string.home_expenses_by_category) { ExpenseSummary(current) }
        Section(R.string.home_unit_price_chart) { UnitPriceChart(current) }
        Section(R.string.home_km_chart) { KmChart(current) }
        Section(R.string.home_odometer_chart) { OdometerChart(current) }
        Spacer(Modifier.height(FabClearance))
    }
}

/**
 * A titled section under a hairline. [ruleAbove] is false after a block that already ends with
 * one (event rows, a table), so two rules never stack.
 */
@Composable
private fun Section(title: Int, visible: Boolean = true, ruleAbove: Boolean = true, content: @Composable () -> Unit) {
    if (!visible) return
    if (ruleAbove) {
        Spacer(Modifier.height(SpaceMd))
        Hairline()
    }
    Spacer(Modifier.height(SpaceMd))
    SectionLabel(stringResource(title))
    Spacer(Modifier.height(SpaceSm))
    content()
}

@Composable
private fun Average(dashboard: Dashboard) {
    val average = dashboard.averageConsumption
    if (average != null) {
        HeroFigure(
            label = stringResource(R.string.home_average),
            value = FrenchNumbers.consumption(average.volumeMl, average.distanceKm),
            unit = stringResource(R.string.unit_consumption),
        )
    } else {
        SectionLabel(stringResource(R.string.home_average))
        Spacer(Modifier.height(SpaceSm))
        MutedLine(stringResource(R.string.home_average_missing))
    }
}

@Composable
internal fun MutedLine(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Event(event: RecentEvent, onOpenFill: (Long) -> Unit, onOpenExpense: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    when (event) {
        is RecentEvent.Fill -> EventRow(
            kind = stringResource(R.string.event_fill),
            kindColor = colors.primary,
            summary = stringResource(
                R.string.event_fill_summary,
                FrenchFormat.dayShortMonth(event.entry.dateTime.toLocalDate()),
                FrenchNumbers.litresTwoDecimals(event.entry.volumeMl),
                FrenchNumbers.euros(event.entry.totalCents),
            ),
            onClick = { onOpenFill(event.entry.id) },
        )
        is RecentEvent.Spend -> EventRow(
            kind = stringResource(R.string.event_expense),
            kindColor = colors.secondary,
            summary = stringResource(
                R.string.event_expense_summary,
                FrenchFormat.dayShortMonth(event.expense.date),
                stringResource(event.expense.category.label()),
                FrenchNumbers.euros(event.expense.amountCents),
            ),
            onClick = { onOpenExpense(event.expense.id) },
        )
    }
}

@Composable
private fun CostPerMonth(dashboard: Dashboard) {
    val costs = dashboard.monthCosts
    val highest = costs.maxOf { it.totalCents }.coerceAtLeast(1)
    val values = describe(costs, R.string.a11y_value_euros) {
        FrenchMonths.name(it.month) to FrenchStats.amount(it.totalCents)
    }
    Spacer(Modifier.height(SpaceSm))
    MonthBars(
        values = costs.map { it.totalCents.toFloat() / highest },
        currentIndex = costs.lastIndex,
        initials = costs.map { FrenchMonths.initial(it.month) },
        description = stringResource(R.string.a11y_cost_per_month, values),
    )
    Spacer(Modifier.height(SpaceMd))
    DataTable(
        headers = listOf(R.string.column_month, R.string.column_fuel, R.string.column_expenses, R.string.column_total)
            .map { stringResource(it).uppercase() },
        rows = costs.takeLast(TABLE_MONTHS).reversed().map {
            listOf(
                FrenchMonths.nameCapitalized(it.month),
                euroCell(it.fuelCents),
                euroCell(it.expenseCents),
                euroCell(it.totalCents),
            )
        },
        weights = MONTH_TABLE_WEIGHTS,
    )
}

/** 69,59 € in a table cell. */
@Composable
internal fun euroCell(cents: Long): String = FrenchStats.amount(cents) + " " + stringResource(R.string.unit_euro)
