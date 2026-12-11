package io.github.samuellct.odalo.ui.expense

import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExpenseFormTest {
    private val today = LocalDate.of(2026, 12, 11)
    private val valid = ExpenseForm.new(today).copy(amount = "412,80", category = ExpenseCategory.INSURANCE)

    @Test
    fun `a new form needs an amount and a category`() {
        assertEquals(
            setOf(ExpenseFieldError.AMOUNT_REQUIRED, ExpenseFieldError.CATEGORY_REQUIRED),
            ExpenseForm.new(today).errors(),
        )
        assertTrue(valid.errors().isEmpty())
    }

    @Test
    fun `amounts take two decimals at most and must be positive`() {
        assertEquals(setOf(ExpenseFieldError.AMOUNT_INVALID), valid.copy(amount = "12,345").errors())
        assertEquals(setOf(ExpenseFieldError.AMOUNT_INVALID), valid.copy(amount = "abc").errors())
        assertEquals(setOf(ExpenseFieldError.AMOUNT_REQUIRED), valid.copy(amount = "  ").errors())
        assertEquals(1_250, valid.copy(amount = "12.5").toExpense(0, 1)?.amountCents)
    }

    @Test
    fun `the odometer is optional but must be a whole number when typed`() {
        assertNull(valid.toExpense(0, 1)?.odometerKm)
        assertEquals(84_312, valid.copy(odometer = "84 312").toExpense(0, 1)?.odometerKm)
        assertEquals(setOf(ExpenseFieldError.ODOMETER_INVALID), valid.copy(odometer = "84,5").errors())
    }

    @Test
    fun `a blank note is stored as none, a typed one trimmed`() {
        assertNull(valid.copy(note = "   ").toExpense(0, 1)?.note)
        assertEquals("Contrat 2027", valid.copy(note = " Contrat 2027 ").toExpense(0, 1)?.note)
    }

    @Test
    fun `an invalid form gives no expense`() {
        assertNull(valid.copy(category = null).toExpense(0, 1))
    }

    @Test
    fun `only a stored photo goes into the expense, a staged one waits for the id`() {
        val stored = valid.copy(photo = FormPhoto.Stored("photos/expense-3-1.jpg"))
        assertEquals("photos/expense-3-1.jpg", stored.toExpense(3, 1)?.photoPath)
        assertNull(valid.copy(photo = FormPhoto.Staged("/cache/staged/a.jpg")).toExpense(3, 1)?.photoPath)
        assertNull(valid.toExpense(3, 1)?.photoPath)
    }

    @Test
    fun `a stored expense reads back to the same values`() {
        val expense = Expense(
            id = 7,
            vehicleId = 1,
            date = today,
            amountCents = 123_456,
            category = ExpenseCategory.GARAGE_SERVICE,
            odometerKm = 84_312,
            note = "Vidange",
            photoPath = "photos/expense-7-1.jpg",
        )
        assertEquals(expense, ExpenseForm.from(expense).toExpense(7, 1))
    }
}
