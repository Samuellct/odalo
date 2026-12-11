package io.github.samuellct.odalo.ui.expense

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.ui.components.FabClearance
import io.github.samuellct.odalo.ui.components.Hairline
import io.github.samuellct.odalo.ui.components.HeroFigure
import io.github.samuellct.odalo.ui.components.RowMinHeight
import io.github.samuellct.odalo.ui.components.ScreenMargin
import io.github.samuellct.odalo.ui.components.SpaceMd
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.components.TableRowHeight
import io.github.samuellct.odalo.ui.format.FrenchFormat
import io.github.samuellct.odalo.ui.format.FrenchNumbers
import io.github.samuellct.odalo.ui.period.PeriodNavigator
import io.github.samuellct.odalo.ui.theme.OdaloTextStyles

/** Table columns, with their share of the width. */
private enum class ExpenseColumn(@StringRes val header: Int, val weight: Float, val alignEnd: Boolean) {
    DATE(R.string.column_date, 1.1f, alignEnd = false),
    CATEGORY(R.string.column_category, 1.6f, alignEnd = false),
    EUROS(R.string.column_euros, 1f, alignEnd = true),
}

/** The Dépenses tab: one period at a time, its total, then one row per expense; a tap opens it. */
@Composable
fun ExpenseListScreen(
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExpenseListViewModel = hiltViewModel(),
) {
    val view by viewModel.view.collectAsStateWithLifecycle()
    val current = view ?: return
    Column(modifier.fillMaxSize()) {
        PeriodNavigator(
            window = current.window,
            hasPrevious = current.hasPrevious,
            hasNext = current.hasNext,
            onPrevious = viewModel::previous,
            onNext = viewModel::next,
            modifier = Modifier.padding(horizontal = SpaceSm, vertical = SpaceSm),
        )
        HeroFigure(
            label = stringResource(R.string.label_total),
            value = FrenchNumbers.euros(Math.toIntExact(current.totalCents)),
            unit = stringResource(R.string.unit_euro),
            modifier = Modifier.padding(horizontal = ScreenMargin),
        )
        Spacer(Modifier.height(SpaceMd))
        TableRow(Modifier.heightIn(min = RowMinHeight)) {
            ExpenseColumn.entries.forEach { column ->
                Cell(stringResource(column.header).uppercase(), column, OdaloTextStyles.tableHeader, muted = true)
            }
        }
        Hairline()
        LazyColumn(contentPadding = PaddingValues(bottom = FabClearance), modifier = Modifier.fillMaxSize()) {
            items(current.expenses, key = { it.id }) { expense ->
                Column {
                    ExpenseRow(expense, onClick = { onOpen(expense.id) })
                    Hairline()
                }
            }
        }
    }
}

@Composable
private fun ExpenseRow(expense: Expense, onClick: () -> Unit) {
    val body = MaterialTheme.typography.bodyLarge
    val category = stringResource(expense.category.label())
    val description = stringResource(
        R.string.a11y_expense_row,
        FrenchFormat.date(expense.date),
        category,
        FrenchNumbers.euros(expense.amountCents),
    )
    TableRow(
        Modifier
            .height(TableRowHeight)
            .clickable(onClickLabel = stringResource(R.string.action_edit_expense), onClick = onClick)
            // Read as one sentence with its unit instead of three bare cells.
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Cell(FrenchFormat.date(expense.date), ExpenseColumn.DATE, body)
        Cell(category, ExpenseColumn.CATEGORY, body)
        Cell(FrenchNumbers.euros(expense.amountCents), ExpenseColumn.EUROS, body)
    }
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

@Composable
private fun RowScope.Cell(
    text: String,
    column: ExpenseColumn,
    style: TextStyle,
    muted: Boolean = false,
) {
    Text(
        text = text,
        style = style,
        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
        textAlign = if (column.alignEnd) TextAlign.End else TextAlign.Start,
        maxLines = 1,
        modifier = Modifier.weight(column.weight),
    )
}
