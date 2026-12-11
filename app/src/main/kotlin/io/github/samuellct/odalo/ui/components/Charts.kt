package io.github.samuellct.odalo.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.component.TextComponent
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import io.github.samuellct.odalo.ui.format.FrenchMonths
import java.time.YearMonth

/** Height of the plotting area of every chart: modest and equal, as in the approved comp. */
private val PlotHeight = 120.dp
private val InkPointSize = 5.dp
private val CurrentPointSize = 8.dp
private val LineThickness = 1.5.dp
private val ColumnThickness = 12.dp

/**
 * A series over [months] drawn as a thin ink line, the latest point in the primary colour, with an
 * optional dashed [reference] (an average). The start axis shows only the lowest and highest values
 * ([yLabel] formats them), the bottom axis the month initials, and the right margin [lastLabel] at
 * the latest value and [referenceLabel] at the reference. TalkBack reads [description].
 */
@Composable
fun TimeLineChart(
    points: List<ChartPoint>,
    months: List<YearMonth>,
    yLabel: (Double) -> String,
    description: String,
    modifier: Modifier = Modifier,
    reference: Double? = null,
    referenceLabel: String? = null,
    lastLabel: String? = null,
) {
    val producer = remember { CartesianChartModelProducer() }
    val start = months.first().atDay(1).toEpochDay().toDouble()
    // The axis runs to the end of the current month, so its initial has a month's room like the others.
    val last = months.last().atEndOfMonth().toEpochDay().toDouble()
    val latest = points.maxByOrNull { it.date }
    val endLabels = buildMap {
        if (latest != null && lastLabel != null) put(latest.value, lastLabel)
        if (reference != null && referenceLabel != null) put(reference, referenceLabel)
    }
    LaunchedEffect(points, start, last, reference, endLabels) {
        producer.runTransaction {
            lineModel {
                series(points.map { it.date.toEpochDay() }, points.map { it.value })
                if (reference != null) series(listOf(start, last), listOf(reference, reference))
            }
            extras { store ->
                store[XStartKey] = start
                store[XEndKey] = last
                latest?.let { store[LastXKey] = it.date.toEpochDay().toDouble() }
                store[MonthsKey] = months
                store[MinMaxKey] = listOfNotNull(points.minOfOrNull { it.value }, points.maxOfOrNull { it.value })
                store[EndLabelsKey] = endLabels
            }
        }
    }
    val lines = rememberSeriesLines()
    ChartBox(description, modifier) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    lineProvider = LineCartesianLayer.LineProvider.series(lines),
                    rangeProvider = WindowRange,
                ),
                startAxis = rememberMinMaxAxis(yLabel, MinMaxPlacer),
                endAxis = rememberEndLabelAxis(),
                bottomAxis = rememberMonthAxis(MonthMidPlacer, ::monthOfDay),
            ),
            modelProducer = producer,
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
            chartAreaHeight = PlotHeight,
        )
    }
}

/** The data line in ink with its points, then the dashed reference line in the muted colour. */
@Composable
private fun rememberSeriesLines(): List<LineCartesianLayer.Line> {
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary
    val inkPoint = LineCartesianLayer.Point(rememberShapeComponent(Fill(ink), CircleShape), InkPointSize)
    val currentPoint = LineCartesianLayer.Point(rememberShapeComponent(Fill(primary), CircleShape), CurrentPointSize)
    val pointProvider = remember(inkPoint, currentPoint) { LatestPointHighlight(inkPoint, currentPoint) }
    return listOf(
        LineCartesianLayer.rememberLine(
            fill = LineCartesianLayer.LineFill.single(Fill(ink)),
            stroke = LineCartesianLayer.LineStroke.Continuous(LineThickness),
            pointProvider = pointProvider,
        ),
        LineCartesianLayer.rememberLine(
            fill = LineCartesianLayer.LineFill.single(Fill(muted)),
            stroke = LineCartesianLayer.LineStroke.Dashed(thickness = 1.dp),
        ),
    )
}

/** One ink column per month, the current (last) one in the primary colour, rising from zero. */
@Composable
fun MonthColumnChart(
    values: List<Double>,
    months: List<YearMonth>,
    yLabel: (Double) -> String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val producer = remember { CartesianChartModelProducer() }
    LaunchedEffect(values, months) {
        producer.runTransaction {
            columnModel { series(values) }
            extras { store -> store[MonthsKey] = months }
        }
    }
    val ink = rememberLineComponent(Fill(MaterialTheme.colorScheme.onBackground), ColumnThickness)
    val current = rememberLineComponent(Fill(MaterialTheme.colorScheme.primary), ColumnThickness)
    val columns = remember(ink, current) { LastColumnHighlight(ink, current) }
    ChartBox(description, modifier) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(columnProvider = columns, rangeProvider = FromZero),
                startAxis = rememberMinMaxAxis(yLabel, remember { VerticalAxis.ItemPlacer.count({ 2 }) }),
                bottomAxis = rememberMonthAxis(remember { HorizontalAxis.ItemPlacer.aligned() }, ::monthOfIndex),
            ),
            modelProducer = producer,
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
            chartAreaHeight = PlotHeight,
        )
    }
}

/** The chart is read by TalkBack as one sentence carrying its values. */
@Composable
private fun ChartBox(description: String, modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) { content() }
}

@Composable
private fun axisLabel(): TextComponent = rememberTextComponent(
    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
)

@Composable
private fun axisLine(): LineComponent = rememberLineComponent(Fill(MaterialTheme.colorScheme.outlineVariant), 1.dp)

/** A start axis with two labels only, the lowest and highest values, and no grid. */
@Composable
private fun rememberMinMaxAxis(
    yLabel: (Double) -> String,
    placer: VerticalAxis.ItemPlacer,
) = VerticalAxis.rememberStart(
    line = axisLine(),
    label = axisLabel(),
    valueFormatter = remember(yLabel) { CartesianValueFormatter { _, value, _ -> yLabel(value) } },
    tick = null,
    guideline = null,
    itemPlacer = placer,
)

/** The right margin: the labels stored by value under [EndLabelsKey], with no line. */
@Composable
private fun rememberEndLabelAxis() = VerticalAxis.rememberEnd(
    line = null,
    label = axisLabel(),
    valueFormatter = remember {
        CartesianValueFormatter { context, value, _ ->
            context.model.extraStore.getOrNull(EndLabelsKey)?.get(value) ?: " "
        }
    },
    tick = null,
    guideline = null,
    itemPlacer = EndLabelPlacer,
)

/** A bottom axis of month initials; [monthAt] finds the month of an x value. */
@Composable
private fun rememberMonthAxis(
    placer: HorizontalAxis.ItemPlacer,
    monthAt: (Double) -> (ExtraStore) -> YearMonth?,
) = HorizontalAxis.rememberBottom(
    line = axisLine(),
    label = axisLabel(),
    valueFormatter = remember {
        CartesianValueFormatter { context, value, _ ->
            monthAt(value)(context.model.extraStore)?.let(FrenchMonths::initial) ?: " "
        }
    },
    tick = null,
    guideline = null,
    itemPlacer = placer,
)
