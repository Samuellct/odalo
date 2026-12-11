package io.github.samuellct.odalo.ui.expense

import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.period.AnalysisWindows
import io.github.samuellct.odalo.domain.period.DateWindow
import java.time.LocalDate

/**
 * The expenses of one analysis period, newest first, with their total. [hasPrevious] and [hasNext]
 * say whether an expense exists before or after it (or, for later periods, whether today does).
 */
data class ExpensePeriodView(
    val window: DateWindow,
    val expenses: List<Expense>,
    val totalCents: Long,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
)

/** The period [offset] steps away from the one holding [today] (earlier when negative). */
fun expensePeriodView(
    expenses: List<Expense>,
    windows: AnalysisWindows,
    today: LocalDate,
    offset: Int,
): ExpensePeriodView {
    val window = windows.shift(windows.containing(today), offset)
    val inWindow = expenses
        .filter { it.date in window }
        .sortedWith(compareByDescending<Expense> { it.date }.thenByDescending { it.id })
    return ExpensePeriodView(
        window = window,
        expenses = inWindow,
        totalCents = inWindow.sumOf { it.amountCents.toLong() },
        hasPrevious = expenses.any { it.date < window.start },
        hasNext = window.endInclusive < today || expenses.any { it.date > window.endInclusive },
    )
}
