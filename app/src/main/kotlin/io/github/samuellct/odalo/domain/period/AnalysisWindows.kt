package io.github.samuellct.odalo.domain.period

import io.github.samuellct.odalo.domain.model.AnalysisPeriod
import java.time.LocalDate
import java.time.MonthDay

/** A span of whole days, both bounds included. */
data class DateWindow(val start: LocalDate, val endInclusive: LocalDate) {
    operator fun contains(date: LocalDate): Boolean = date in start..endInclusive
}

/**
 * Cuts time into consecutive yearly windows: calendar years, or insurance years running from the
 * contract anniversary to the day before the next one. Only the anniversary in force is used, for
 * past windows too: a new contract date recomputes every window.
 */
class AnalysisWindows private constructor(
    /** The period actually applied: an insurance year without an anniversary is a calendar year. */
    val period: AnalysisPeriod,
    private val anniversary: MonthDay,
) {
    /** The window that holds [date]. */
    fun containing(date: LocalDate): DateWindow {
        val startYear = if (date < startIn(date.year)) date.year - 1 else date.year
        return windowStartingIn(startYear)
    }

    /** The window [periods] steps after [window] (before it when negative). */
    fun shift(window: DateWindow, periods: Int): DateWindow =
        windowStartingIn(containing(window.start).start.year + periods)

    private fun windowStartingIn(year: Int) = DateWindow(startIn(year), startIn(year + 1).minusDays(1))

    /** February 29 falls back to February 28 in common years ([MonthDay.atYear] does this). */
    private fun startIn(year: Int): LocalDate = anniversary.atYear(year)

    companion object {
        private val JANUARY_FIRST = MonthDay.of(1, 1)

        fun of(period: AnalysisPeriod, insuranceAnniversary: LocalDate?): AnalysisWindows =
            if (period == AnalysisPeriod.INSURANCE_YEAR && insuranceAnniversary != null) {
                AnalysisWindows(period, MonthDay.from(insuranceAnniversary))
            } else {
                AnalysisWindows(AnalysisPeriod.CALENDAR_YEAR, JANUARY_FIRST)
            }
    }
}
