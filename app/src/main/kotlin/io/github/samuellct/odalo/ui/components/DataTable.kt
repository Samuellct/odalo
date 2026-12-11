package io.github.samuellct.odalo.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.samuellct.odalo.ui.theme.OdaloTextStyles

/** Row height of a dense table: read-only rows, so no touch target to honour. */
private val DenseRowHeight = 36.dp

/**
 * Plain table: capital headers, hairline between rows, first column left-aligned and
 * figures right-aligned. [weights] sets each column's share of the width. A [dense] table has
 * short rows without rules between them, for read-only summaries.
 */
@Composable
fun DataTable(
    headers: List<String>,
    rows: List<List<String>>,
    weights: List<Float>,
    modifier: Modifier = Modifier,
    rowHeight: Dp = RowMinHeight,
    dense: Boolean = false,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = RowMinHeight / 2 + SpaceMd),
        ) {
            headers.forEachIndexed { index, header ->
                Cell(header, index, weights, OdaloTextStyles.tableHeader, header = true)
            }
        }
        Hairline()
        rows.forEachIndexed { rowIndex, row ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (dense) DenseRowHeight else rowHeight),
            ) {
                row.forEachIndexed { index, cell ->
                    Cell(cell, index, weights, MaterialTheme.typography.bodyLarge, header = false)
                }
            }
            // A dense table, read only, keeps a single rule under its last row.
            if (!dense || rowIndex == rows.lastIndex) Hairline()
        }
    }
}

@Composable
private fun RowScope.Cell(
    text: String,
    index: Int,
    weights: List<Float>,
    style: TextStyle,
    header: Boolean,
) {
    Text(
        text = text,
        style = style,
        color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
        textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
        maxLines = 1,
        modifier = Modifier.weight(weights[index]),
    )
}
