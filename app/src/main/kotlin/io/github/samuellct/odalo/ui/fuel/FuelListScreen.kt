package io.github.samuellct.odalo.ui.fuel

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.consumption.FillConsumption
import io.github.samuellct.odalo.domain.consumption.NoConsumptionReason
import io.github.samuellct.odalo.ui.components.FabClearance
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.RowMinHeight
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SectionLabel
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.components.TableRowHeight
import io.github.samuellct.odalo.ui.format.FrenchFormat
import io.github.samuellct.odalo.ui.format.FrenchNumbers
import io.github.samuellct.odalo.ui.theme.OdaloTextStyles

/** Table columns, with their share of the width. */
private enum class FuelColumn(@StringRes val header: Int, val weight: Float) {
    DATE(R.string.column_date, 0.8f),
    KM(R.string.column_km, 1.05f),
    LITRES(R.string.column_litres, 0.95f),
    EUROS(R.string.column_euros, 0.95f),

    // Wide enough for a reason such as "plein manquant" on one line.
    CONSUMPTION(R.string.column_consumption, 1.55f),
}

/** The Pleins tab: one table row per fill-up, newest first; a tap opens the fill-up. */
@Composable
fun FuelListScreen(
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FuelListViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize()) {
        TableRow(Modifier.heightIn(min = RowMinHeight)) {
            FuelColumn.entries.forEach { column ->
                Cell(stringResource(column.header).uppercase(), column, OdaloTextStyles.tableHeader, muted = true)
            }
        }
        Hairline()
        LazyColumn(contentPadding = PaddingValues(bottom = FabClearance), modifier = Modifier.fillMaxSize()) {
            items(items.orEmpty(), key = { it.key() }) { item ->
                when (item) {
                    is FuelListItem.Year -> YearRow(item.year)
                    is FuelListItem.Fill -> FillRow(item, onClick = { onOpen(item.id) })
                }
            }
        }
    }
}

private fun FuelListItem.key(): String = when (this) {
    is FuelListItem.Year -> "year-$year"
    is FuelListItem.Fill -> "fill-$id"
}

@Composable
private fun YearRow(year: Int) {
    Column {
        SectionLabel(
            text = year.toString(),
            modifier = Modifier.padding(start = ScreenMargin, top = SpaceMd + SpaceSm, bottom = SpaceSm),
        )
        Hairline()
    }
}

@Composable
private fun FillRow(fill: FuelListItem.Fill, onClick: () -> Unit) {
    val body = MaterialTheme.typography.bodyLarge
    Column {
        FillCells(fill, body, onClick)
        Hairline()
    }
}

@Composable
private fun FillCells(fill: FuelListItem.Fill, body: TextStyle, onClick: () -> Unit) {
    val description = fill.spokenDescription()
    TableRow(
        Modifier
            .height(TableRowHeight)
            .clickable(onClickLabel = stringResource(R.string.action_edit_fill), onClick = onClick)
            // Read as one sentence with units instead of five bare figures.
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Cell(FrenchFormat.dayMonth(fill.date), FuelColumn.DATE, body)
        Cell(FrenchNumbers.km(fill.odometerKm), FuelColumn.KM, body)
        Cell(FrenchNumbers.litresTwoDecimals(fill.volumeMl), FuelColumn.LITRES, body)
        Cell(FrenchNumbers.euros(fill.totalCents), FuelColumn.EUROS, body)
        when (val consumption = fill.consumption) {
            is FillConsumption.Measured -> Cell(
                FrenchNumbers.consumption(consumption.volumeMl, consumption.distanceKm),
                FuelColumn.CONSUMPTION,
                body.copy(fontWeight = FontWeight.Bold),
            )
            // The figure is missing: its place says why, in the muted ink.
            is FillConsumption.Missing -> Cell(
                stringResource(consumption.reason.label()),
                FuelColumn.CONSUMPTION,
                MaterialTheme.typography.bodySmall,
                muted = true,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun FuelListItem.Fill.spokenDescription(): String {
    val consumptionText = when (val value = consumption) {
        is FillConsumption.Measured ->
            stringResource(R.string.a11y_consumption, FrenchNumbers.consumption(value.volumeMl, value.distanceKm))
        is FillConsumption.Missing -> stringResource(value.reason.label())
    }
    return stringResource(
        R.string.a11y_fill_row,
        FrenchFormat.date(date),
        FrenchNumbers.km(odometerKm),
        FrenchNumbers.litresTwoDecimals(volumeMl),
        FrenchNumbers.euros(totalCents),
        consumptionText,
    )
}

@StringRes
private fun NoConsumptionReason.label(): Int = when (this) {
    NoConsumptionReason.PARTIAL -> R.string.reason_partial
    NoConsumptionReason.FIRST_FULL -> R.string.reason_first_full
    NoConsumptionReason.PREVIOUS_MISSED -> R.string.reason_previous_missed
    NoConsumptionReason.INVALID_DISTANCE -> R.string.reason_invalid_distance
}

@Composable
private fun TableRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenMargin),
        content = content,
    )
}

/** First column left-aligned, figures right-aligned. */
@Composable
private fun RowScope.Cell(
    text: String,
    column: FuelColumn,
    style: TextStyle,
    muted: Boolean = false,
    maxLines: Int = 1,
) {
    Text(
        text = text,
        style = style,
        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
        textAlign = if (column == FuelColumn.DATE) TextAlign.Start else TextAlign.End,
        maxLines = maxLines,
        modifier = Modifier.weight(column.weight),
    )
}
