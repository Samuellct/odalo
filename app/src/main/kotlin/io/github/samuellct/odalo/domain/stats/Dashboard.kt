package io.github.samuellct.odalo.domain.stats

import io.github.samuellct.odalo.domain.consumption.Consumption
import io.github.samuellct.odalo.domain.consumption.FillConsumption
import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.period.DateWindow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/** The last [count] calendar months, the current one included, cut at [today]. */
data class RollingMonths(val months: List<YearMonth>, val today: LocalDate) {
    val window: DateWindow get() = DateWindow(months.first().atDay(1), today)

    companion object {
        const val DEFAULT_COUNT = 12

        fun endingAt(today: LocalDate, count: Int = DEFAULT_COUNT): RollingMonths {
            val current = YearMonth.from(today)
            return RollingMonths((count - 1 downTo 0).map { current.minusMonths(it.toLong()) }, today)
        }
    }
}

/** Fuel and other expenses of one month, in cents. */
data class MonthCost(val month: YearMonth, val fuelCents: Long, val expenseCents: Long) {
    val totalCents: Long get() = fuelCents + expenseCents
}

/** Kilometres driven during one month. */
data class MonthDistance(val month: YearMonth, val km: Double)

/** One category of expenses with its share of all expenses, in thousandths. */
data class CategoryTotal(val category: ExpenseCategory, val cents: Long, val sharePerMille: Int)

/** A cost over a distance; the ratio is computed only for display, so nothing is rounded twice. */
data class CostPerKm(val cents: Long, val km: Double) {
    val eurosPerKm: Double get() = cents / CENTS_PER_EURO / km

    private companion object {
        const val CENTS_PER_EURO = 100.0
    }
}

/** A point of a time series: [value] at [at]. */
data class TimePoint<T>(val at: LocalDateTime, val value: T)

/** A fill-up or an expense, for the list of latest events. */
sealed interface RecentEvent {
    val at: LocalDateTime

    data class Fill(val entry: FuelEntry) : RecentEvent {
        override val at: LocalDateTime get() = entry.dateTime
    }

    data class Spend(val expense: Expense) : RecentEvent {
        override val at: LocalDateTime get() = expense.date.atTime(EXPENSE_TIME)
    }
}

/** Everything the home screen shows, over the rolling months. */
data class Dashboard(
    val months: RollingMonths,
    /** Average consumption over the valid intervals of the window, null when there is none. */
    val averageConsumption: FillConsumption.Measured?,
    val latestEvents: List<RecentEvent>,
    /** One entry per month of the window, oldest first. */
    val monthCosts: List<MonthCost>,
    /** L/100 km of each valid interval ending in the window, dated by its closing fill-up. */
    val consumptionPoints: List<TimePoint<FillConsumption.Measured>>,
    /** Unit price in thousandths of a euro per litre, one point per fill-up. */
    val unitPricePoints: List<TimePoint<Int>>,
    val monthDistances: List<MonthDistance>,
    val odometerPoints: List<TimePoint<Int>>,
    /** Categories with expenses, largest first. */
    val categoryTotals: List<CategoryTotal>,
    val fuelCents: Long,
    val expenseCents: Long,
    val distanceKm: Double,
) {
    val totalCents: Long get() = fuelCents + expenseCents

    /** Fuel cost over the distance driven, null without distance. */
    val fuelCostPerKm: CostPerKm? get() = costPerKm(fuelCents)

    /** Fuel and expenses over the distance driven, null without distance. */
    val totalCostPerKm: CostPerKm? get() = costPerKm(totalCents)

    private fun costPerKm(cents: Long) = if (distanceKm > 0.0) CostPerKm(cents, distanceKm) else null

    companion object {
        const val LATEST_EVENT_COUNT = 3
        private const val PER_MILLE = 1_000

        fun of(
            fills: List<FuelEntry>,
            expenses: List<Expense>,
            today: LocalDate,
            monthCount: Int = RollingMonths.DEFAULT_COUNT,
        ): Dashboard {
            val months = RollingMonths.endingAt(today, monthCount)
            val window = months.window
            val from = window.start.atStartOfDay()
            val until = today.plusDays(1).atStartOfDay()
            val to = until.minusNanos(1)
            val fillsIn = fills.filter { it.dateTime >= from && it.dateTime < until }.sortedBy { it.dateTime }
            val expensesIn = expenses.filter { it.date in window }
            val timeline = OdometerTimeline(readings(fills, expenses))

            return Dashboard(
                months = months,
                averageConsumption = Consumption.longTermAverage(fills, from, to),
                latestEvents = latestEvents(fills, expenses),
                monthCosts = months.months.map { month ->
                    MonthCost(
                        month = month,
                        fuelCents = fillsIn.filter { YearMonth.from(it.dateTime) == month }.fuelCents(),
                        expenseCents = expensesIn.filter { YearMonth.from(it.date) == month }.expenseCents(),
                    )
                },
                consumptionPoints = Consumption.intervals(fills, from, to)
                    .map { TimePoint(it.end.dateTime, it.measured) },
                unitPricePoints = fillsIn.map { TimePoint(it.dateTime, it.unitPriceMilli) },
                monthDistances = months.months.map { month ->
                    val start = month.atDay(1).atStartOfDay()
                    val end = minOf(month.plusMonths(1).atDay(1).atStartOfDay(), until)
                    MonthDistance(month, timeline.distanceKm(start, end))
                },
                odometerPoints = timeline.readings
                    .filter { it.at >= from && it.at < until }
                    .map { TimePoint(it.at, it.odometerKm) },
                categoryTotals = categoryTotals(expensesIn),
                fuelCents = fillsIn.fuelCents(),
                expenseCents = expensesIn.expenseCents(),
                distanceKm = timeline.distanceKm(from, until),
            )
        }

        private fun List<FuelEntry>.fuelCents(): Long = sumOf { it.totalCents.toLong() }

        private fun List<Expense>.expenseCents(): Long = sumOf { it.amountCents.toLong() }

        private fun categoryTotals(expenses: List<Expense>): List<CategoryTotal> {
            val all = expenses.expenseCents()
            return expenses
                .groupBy { it.category }
                .map { (category, list) -> category to list.expenseCents() }
                .filter { (_, cents) -> cents > 0 }
                .sortedWith(compareByDescending<Pair<ExpenseCategory, Long>> { it.second }.thenBy { it.first.ordinal })
                .map { (category, cents) ->
                    CategoryTotal(category, cents, Math.round(cents * PER_MILLE.toDouble() / all).toInt())
                }
        }

        private fun readings(fills: List<FuelEntry>, expenses: List<Expense>): List<OdometerReading> =
            fills.map { OdometerReading(it.dateTime, it.odometerKm) } +
                expenses.mapNotNull { expense ->
                    expense.odometerKm?.let { OdometerReading(expense.date.atTime(EXPENSE_TIME), it) }
                }

        private fun latestEvents(fills: List<FuelEntry>, expenses: List<Expense>): List<RecentEvent> =
            (fills.map(RecentEvent::Fill) + expenses.map(RecentEvent::Spend))
                .sortedWith(
                    compareByDescending<RecentEvent> { it.at }.thenByDescending {
                        when (it) {
                            is RecentEvent.Fill -> it.entry.id
                            is RecentEvent.Spend -> it.expense.id
                        }
                    },
                )
                .take(LATEST_EVENT_COUNT)
    }
}

/** An expense has a date only: it is placed at noon among the fill-ups of that day. */
private val EXPENSE_TIME: LocalTime = LocalTime.NOON
