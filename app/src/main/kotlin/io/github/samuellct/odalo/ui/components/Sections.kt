package io.github.samuellct.odalo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.ui.theme.OdaloTextStyles

/** Section title in spaced capitals, muted. */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = OdaloTextStyles.sectionLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** The large figure of a screen with its label above and its unit beside it. */
@Composable
fun HeroFigure(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SectionLabel(label)
        Spacer(Modifier.height(SpaceSm))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = OdaloTextStyles.figureHero, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.width(SpaceSm))
            Text(
                unit,
                style = OdaloTextStyles.figureUnit,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = SpaceXs),
            )
        }
    }
}

/** One recent event: coloured type label, summary, chevron. The whole row is tappable. */
@Composable
fun EventRow(
    kind: String,
    kindColor: Color,
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = kind.uppercase(),
            style = OdaloTextStyles.sectionLabel,
            color = kindColor,
            modifier = Modifier.width(EventKindWidth),
        )
        Text(
            summary,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val EventKindWidth = 88.dp
private val ChartHeight = 56.dp
private val BarWidth = 12.dp

/**
 * One thin bar per month, the current month in the primary colour.
 * [values] are relative heights between 0 and 1; [description] is read by TalkBack.
 */
@Composable
fun MonthBars(
    values: List<Float>,
    currentIndex: Int,
    initials: List<String>,
    description: String,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.onBackground
    Column(modifier.semantics { contentDescription = description }) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .height(ChartHeight),
        ) {
            values.forEachIndexed { index, value ->
                // Each month gets an equal slot; the thin bar sits at the bottom centre of it.
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Box(
                        Modifier
                            .width(BarWidth)
                            .fillMaxHeight(value.coerceIn(0f, 1f))
                            .background(if (index == currentIndex) MaterialTheme.colorScheme.primary else barColor),
                    )
                }
            }
        }
        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SpaceXs),
        ) {
            initials.forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
