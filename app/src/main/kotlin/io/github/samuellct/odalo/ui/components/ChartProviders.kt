package io.github.samuellct.odalo.ui.components

import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.compose.cartesian.axis.Axis
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerDimensions
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.common.Position
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import java.time.LocalDate
import java.time.YearMonth

/** First and last day of the window, in epoch days, for the x range of time charts. */
internal val XStartKey = ExtraStore.Key<Double>()
internal val XEndKey = ExtraStore.Key<Double>()

/** Epoch day of the latest point, drawn in the primary colour. */
internal val LastXKey = ExtraStore.Key<Double>()

/** The months of the window, oldest first. */
internal val MonthsKey = ExtraStore.Key<List<YearMonth>>()

/** The lowest and highest values of the data, the only labels of the start axis. */
internal val MinMaxKey = ExtraStore.Key<List<Double>>()

/** Labels of the end axis, by value: the latest value, the average. */
internal val EndLabelsKey = ExtraStore.Key<Map<Double, String>>()

/** Space added above and below the data, as a share of its span, so extreme points clear the axes. */
private const val Y_PADDING = 0.08

/** The x range is the whole window, not just the span of the points. */
internal val WindowRange = object : CartesianLayerRangeProvider {
    override fun getMinX(minX: Double, maxX: Double, extraStore: ExtraStore) = extraStore.getOrNull(XStartKey) ?: minX

    override fun getMaxX(minX: Double, maxX: Double, extraStore: ExtraStore) = extraStore.getOrNull(XEndKey) ?: maxX

    override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) =
        if (maxY > minY) minY - Y_PADDING * (maxY - minY) else minY - 1

    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
        if (maxY > minY) maxY + Y_PADDING * (maxY - minY) else maxY + 1
}

/** A vertical axis that labels exactly the values [values] reads from the model, and nothing else. */
internal class StoredValuesPlacer(private val values: (ExtraStore) -> List<Double>) : VerticalAxis.ItemPlacer {
    override fun getShiftTopLines(context: CartesianDrawingContext) = false

    override fun getLabelValues(
        context: CartesianDrawingContext,
        axisHeight: Float,
        maxLabelHeight: Float,
        position: Axis.Position.Vertical,
    ) = values(context.model.extraStore)

    override fun getWidthMeasurementLabelValues(
        context: CartesianMeasuringContext,
        axisHeight: Float,
        maxLabelHeight: Float,
        position: Axis.Position.Vertical,
    ) = values(context.model.extraStore)

    override fun getHeightMeasurementLabelValues(context: CartesianMeasuringContext, position: Axis.Position.Vertical) =
        values(context.model.extraStore)

    override fun getTopLayerMargin(
        context: CartesianMeasuringContext,
        verticalLabelPosition: Position.Vertical,
        maxLabelHeight: Float,
        maxLineThickness: Float,
    ) = maxLabelHeight / 2

    override fun getBottomLayerMargin(
        context: CartesianMeasuringContext,
        verticalLabelPosition: Position.Vertical,
        maxLabelHeight: Float,
        maxLineThickness: Float,
    ) = maxLabelHeight / 2
}

/** Columns rise from zero. */
internal val FromZero = object : CartesianLayerRangeProvider {
    override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) = 0.0

    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) = if (maxY > 0) maxY else 1.0
}

/** The start axis of time charts: the lowest and highest data values. */
internal val MinMaxPlacer = StoredValuesPlacer { it.getOrNull(MinMaxKey).orEmpty() }

/** The end axis of time charts: the values that carry a label in the right margin. */
internal val EndLabelPlacer = StoredValuesPlacer { it.getOrNull(EndLabelsKey)?.keys?.toList().orEmpty() }

/** The month of a column index, for the month axis of column charts. */
internal fun monthOfIndex(x: Double): (ExtraStore) -> YearMonth? = { it.getOrNull(MonthsKey)?.getOrNull(x.toInt()) }

/** The month of an epoch day, for the month axis of time charts. */
internal fun monthOfDay(x: Double): (ExtraStore) -> YearMonth? = { YearMonth.from(LocalDate.ofEpochDay(x.toLong())) }

/** Labels in the middle of each month of the window, on a time axis counted in epoch days. */
internal object MonthMidPlacer : HorizontalAxis.ItemPlacer {
    /** The middle of the part of each month inside the window, so the current month is labelled too. */
    private fun mids(extraStore: ExtraStore): List<Double> {
        val first = extraStore.getOrNull(XStartKey) ?: Double.NEGATIVE_INFINITY
        val last = extraStore.getOrNull(XEndKey) ?: Double.POSITIVE_INFINITY
        return extraStore.getOrNull(MonthsKey).orEmpty().map { month ->
            val start = maxOf(month.atDay(1).toEpochDay().toDouble(), first)
            val end = minOf(month.atEndOfMonth().toEpochDay().toDouble(), last)
            (start + end) / 2
        }
    }

    override fun getShiftExtremeLines(context: CartesianDrawingContext) = false

    override fun getLabelValues(
        context: CartesianDrawingContext,
        visibleXRange: ClosedFloatingPointRange<Double>,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float,
    ) = mids(context.model.extraStore).filter { it in fullXRange }

    override fun getWidthMeasurementLabelValues(
        context: CartesianMeasuringContext,
        layerDimensions: CartesianLayerDimensions,
        fullXRange: ClosedFloatingPointRange<Double>,
    ) = mids(context.model.extraStore)

    override fun getHeightMeasurementLabelValues(
        context: CartesianMeasuringContext,
        layerDimensions: CartesianLayerDimensions,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float,
    ) = mids(context.model.extraStore)

    override fun getStartLayerMargin(
        context: CartesianMeasuringContext,
        layerDimensions: CartesianLayerDimensions,
        tickThickness: Float,
        maxLabelWidth: Float,
    ) = 0f

    override fun getEndLayerMargin(
        context: CartesianMeasuringContext,
        layerDimensions: CartesianLayerDimensions,
        tickThickness: Float,
        maxLabelWidth: Float,
    ) = 0f
}

/** Ink points, the latest one of the first series larger and in the primary colour; no points on the reference. */
internal class LatestPointHighlight(
    private val ink: LineCartesianLayer.Point,
    private val current: LineCartesianLayer.Point,
) : LineCartesianLayer.PointProvider {
    override fun getPoint(entry: LineCartesianLayerModel.Entry, extraStore: ExtraStore): LineCartesianLayer.Point? =
        when {
            entry.seriesIndex != 0 -> null
            entry.x == extraStore.getOrNull(LastXKey) -> current
            else -> ink
        }

    override fun getLargestPoint(extraStore: ExtraStore) = current
}

/** Ink columns, the last one in the primary colour. */
internal class LastColumnHighlight(
    private val ink: LineComponent,
    private val current: LineComponent,
) : ColumnCartesianLayer.ColumnProvider {
    override fun getColumn(entry: ColumnCartesianLayerModel.Entry, extraStore: ExtraStore): LineComponent {
        val lastIndex = extraStore.getOrNull(MonthsKey)?.lastIndex?.toDouble()
        return if (entry.x == lastIndex) current else ink
    }

    override fun getWidestSeriesColumn(seriesKey: Any, seriesIndex: Int, extraStore: ExtraStore) = ink
}
