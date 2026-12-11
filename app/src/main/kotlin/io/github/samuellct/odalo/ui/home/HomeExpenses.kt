package io.github.samuellct.odalo.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.stats.Dashboard
import io.github.samuellct.odalo.ui.components.DataTable
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.expense.label
import io.github.samuellct.odalo.ui.format.FrenchStats

/** Shares of the width of the category table. */
private val CATEGORY_TABLE_WEIGHTS = listOf(1.6f, 1.2f, 0.8f)

/**
 * Expenses by category over the window, largest first, then the total cost (fuel and expenses)
 * and the cost per km over the distance driven.
 */
@Composable
internal fun ExpenseSummary(dashboard: Dashboard) {
    if (dashboard.totalCents == 0L) {
        MutedLine(stringResource(R.string.home_no_data))
        return
    }
    if (dashboard.categoryTotals.isNotEmpty()) {
        DataTable(
            headers = listOf(R.string.column_category, R.string.column_amount, R.string.column_share)
                .map { stringResource(it).uppercase() },
            rows = dashboard.categoryTotals.map {
                listOf(
                    stringResource(it.category.label()),
                    euroCell(it.cents),
                    FrenchStats.percent(it.sharePerMille),
                )
            },
            weights = CATEGORY_TABLE_WEIGHTS,
            dense = true,
        )
        Spacer(Modifier.height(SpaceSm))
    }
    TotalLine(
        label = stringResource(R.string.home_total_cost),
        value = euroCell(dashboard.totalCents),
        detail = stringResource(
            R.string.home_total_cost_detail,
            FrenchStats.amount(dashboard.fuelCents),
            FrenchStats.amount(dashboard.expenseCents),
        ),
    )
    dashboard.totalCostPerKm?.let { cost ->
        TotalLine(
            label = stringResource(R.string.home_cost_per_km),
            value = stringResource(R.string.home_cost_per_km_value, FrenchStats.eurosPerKm(cost.eurosPerKm)),
            detail = stringResource(R.string.home_cost_per_km_detail, FrenchStats.kmRounded(cost.km)),
        )
    }
}

/** A summary line: its label and the figure in bold, then where the figure comes from, in grey below. */
@Composable
private fun TotalLine(label: String, value: String, detail: String) {
    Column(Modifier.padding(vertical = SpaceSm)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.End,
                maxLines = 1,
            )
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
