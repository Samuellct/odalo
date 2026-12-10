package io.github.samuellct.odalo.domain.model

import java.time.LocalDate

/** A non-fuel expense. Amount in cents. */
data class Expense(
    val id: Long = 0,
    val vehicleId: Long,
    val date: LocalDate,
    val amountCents: Int,
    val category: ExpenseCategory,
    val odometerKm: Int?,
    val note: String?,
    /** Path relative to the app's private files directory. */
    val photoPath: String?,
)
