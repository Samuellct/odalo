package io.github.samuellct.odalo.ui.format

import java.time.YearMonth
import java.time.format.TextStyle

/** Month names and initials, in French. */
object FrenchMonths {
    private const val INITIALS = "JFMAMJJASOND"

    /** janvier */
    fun name(month: YearMonth): String = month.month.getDisplayName(TextStyle.FULL_STANDALONE, FrenchFormat.locale)

    /** Janvier, at the start of a table row. */
    fun nameCapitalized(month: YearMonth): String = name(month).replaceFirstChar { it.titlecase(FrenchFormat.locale) }

    /** J for janvier, under a month chart. */
    fun initial(month: YearMonth): String = INITIALS[month.monthValue - 1].toString()
}
