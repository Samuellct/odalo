package io.github.samuellct.odalo.ui.expense

import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import io.github.samuellct.odalo.ui.format.FrenchNumbers
import io.github.samuellct.odalo.ui.format.NumberInput
import java.time.LocalDate

/** Errors block saving. */
enum class ExpenseFieldError {
    AMOUNT_REQUIRED,
    AMOUNT_INVALID,
    CATEGORY_REQUIRED,
    ODOMETER_INVALID,
}

/** The invoice photo shown by the form. */
sealed interface FormPhoto {
    /** The photo already stored with the expense, relative to the app's files directory. */
    data class Stored(val relativePath: String) : FormPhoto

    /** A new photo, reduced and waiting in the staging folder until the expense is saved. */
    data class Staged(val absolutePath: String) : FormPhoto
}

/** What the expense form holds while it is being typed. Numbers are kept as typed text. */
data class ExpenseForm(
    val date: LocalDate,
    val amount: String = "",
    val category: ExpenseCategory? = null,
    val odometer: String = "",
    val note: String = "",
    val photo: FormPhoto? = null,
) {
    /** One error per invalid field; empty when the form can be saved. */
    fun errors(): Set<ExpenseFieldError> = buildSet {
        when {
            amount.isBlank() -> add(ExpenseFieldError.AMOUNT_REQUIRED)
            NumberInput.parseEuros(amount) == null -> add(ExpenseFieldError.AMOUNT_INVALID)
        }
        if (category == null) add(ExpenseFieldError.CATEGORY_REQUIRED)
        if (odometer.isNotBlank() && NumberInput.parseKm(odometer) == null) add(ExpenseFieldError.ODOMETER_INVALID)
    }

    /**
     * The expense to store, or null while the form has errors. [id] is 0 for a new expense. A new
     * photo is not in it yet: it is placed once the expense has its id.
     */
    fun toExpense(id: Long, vehicleId: Long): Expense? {
        val cents = NumberInput.parseEuros(amount)
        val chosen = category
        return if (errors().isNotEmpty() || cents == null || chosen == null) {
            null
        } else {
            Expense(
                id = id,
                vehicleId = vehicleId,
                date = date,
                amountCents = cents,
                category = chosen,
                odometerKm = odometer.takeIf { it.isNotBlank() }?.let(NumberInput::parseKm),
                note = note.trim().ifEmpty { null },
                photoPath = (photo as? FormPhoto.Stored)?.relativePath,
            )
        }
    }

    companion object {
        fun new(date: LocalDate) = ExpenseForm(date = date)

        fun from(expense: Expense) = ExpenseForm(
            date = expense.date,
            amount = FrenchNumbers.euros(expense.amountCents),
            category = expense.category,
            odometer = expense.odometerKm?.let(FrenchNumbers::km).orEmpty(),
            note = expense.note.orEmpty(),
            photo = expense.photoPath?.let(FormPhoto::Stored),
        )
    }
}
