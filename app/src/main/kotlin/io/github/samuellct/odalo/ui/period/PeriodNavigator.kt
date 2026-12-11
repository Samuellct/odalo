package io.github.samuellct.odalo.ui.period

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.period.DateWindow
import io.github.samuellct.odalo.ui.format.FrenchFormat

/** The period on screen between arrows to the previous and next ones. */
@Composable
fun PeriodNavigator(
    window: DateWindow,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        IconButton(onClick = onPrevious, enabled = hasPrevious) {
            Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.action_previous_period))
        }
        Text(
            FrenchFormat.window(window),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onNext, enabled = hasNext) {
            Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.action_next_period))
        }
    }
}
