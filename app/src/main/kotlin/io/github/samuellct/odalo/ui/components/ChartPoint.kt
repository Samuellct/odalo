package io.github.samuellct.odalo.ui.components

import java.time.LocalDate

/** One value of a time series: [value] on [date]. */
data class ChartPoint(val date: LocalDate, val value: Double)
