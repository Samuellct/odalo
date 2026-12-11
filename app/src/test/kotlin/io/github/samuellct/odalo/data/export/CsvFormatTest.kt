package io.github.samuellct.odalo.data.export

import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import io.github.samuellct.odalo.domain.model.FuelEntry
import io.github.samuellct.odalo.domain.model.FuelType
import io.github.samuellct.odalo.domain.model.Trip
import io.github.samuellct.odalo.domain.model.TripState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CsvFormatTest {
    private val names = mapOf(1L to "Nissan Note")
    private val paris = ZoneId.of("Europe/Paris")

    @Test
    fun headersAreTheDocumentedColumns() {
        val text = CsvFormat.document(CsvFormat.EXPENSE_HEADER, emptyList())

        assertEquals("vehicule,date,categorie,montant_eur,kilometrage,note\r\n", text)
    }

    @Test
    fun plainFieldsStayUnquotedAndNullIsEmpty() {
        assertEquals("h\r\na,,b\r\n", CsvFormat.document(listOf("h"), listOf(listOf("a", null, "b"))))
        assertEquals("", CsvFormat.field(null))
        assertEquals("Total Access", CsvFormat.field("Total Access"))
    }

    @Test
    fun commaQuoteAndLineBreakAreQuotedWithInnerQuotesDoubled() {
        assertEquals("\"Vidange, filtre\"", CsvFormat.field("Vidange, filtre"))
        assertEquals("\"Pneu \"\"hiver\"\"\"", CsvFormat.field("Pneu \"hiver\""))
        assertEquals("\"ligne 1\nligne 2\"", CsvFormat.field("ligne 1\nligne 2"))
    }

    @Test
    fun fillUpsUsePointDecimalsIsoDatesAndConsumptionOrReason() {
        val first = fill(id = 1, day = 1, km = 10_000, ml = 40_000, full = true)
        val partial = fill(id = 2, day = 8, km = 10_300, ml = 15_250, full = false)
        val second = fill(id = 3, day = 15, km = 10_550, ml = 20_120, full = true)

        val rows = CsvFormat.fuelRows(listOf(second, first, partial), names)

        assertEquals(
            listOf(
                "Nissan Note",
                "2026-11-01T08:30",
                "10000",
                "40",
                "1.799",
                "71.96",
                "SP95_E10",
                null,
                "true",
                "false",
                null,
                "FIRST_FULL",
            ),
            rows[0],
        )
        assertEquals("15.25", rows[1][3])
        assertEquals(listOf(null, "PARTIAL"), rows[1].takeLast(2))
        // (15 250 + 20 120) mL over 550 km = 6.4309... L/100 km, rounded half up to 6.43.
        assertEquals(listOf("6.43", null), rows[2].takeLast(2))
    }

    @Test
    fun expensesKeepCentsAndEmptyOptionalFields() {
        val expense = Expense(
            id = 1,
            vehicleId = 1,
            date = LocalDate.of(2026, 12, 3),
            amountCents = 4_505,
            category = ExpenseCategory.GARAGE_SERVICE,
            odometerKm = null,
            note = "Vidange, filtre",
            photoPath = null,
        )

        val text = CsvFormat.document(CsvFormat.EXPENSE_HEADER, CsvFormat.expenseRows(listOf(expense), names))

        assertEquals("Nissan Note,2026-12-03,GARAGE_SERVICE,45.05,,\"Vidange, filtre\"", text.lines()[1])
    }

    @Test
    fun tripTimesCarryThePhoneOffsetInSummerAndWinter() {
        val summer = trip(Instant.parse("2026-07-01T06:00:00Z"), Instant.parse("2026-07-01T06:25:30Z"), 12_345)
        val winter = trip(Instant.parse("2026-12-01T07:00:00Z"), null, 0, TripState.RECORDING)

        val rows = CsvFormat.tripRows(listOf(winter, summer), names, paris)

        assertEquals(
            listOf(
                "Nissan Note",
                "2026-07-01T08:00:00+02:00",
                "2026-07-01T08:25:30+02:00",
                "12.345",
                "25",
                "FINISHED",
            ),
            rows[0],
        )
        assertEquals(listOf("2026-12-01T08:00:00+01:00", null, "0", null, "RECORDING"), rows[1].drop(1))
    }

    private fun fill(
        id: Long,
        day: Int,
        km: Int,
        ml: Int,
        full: Boolean,
    ) = FuelEntry(
        id = id,
        vehicleId = 1,
        dateTime = LocalDateTime.of(2026, 11, day, 8, 30),
        odometerKm = km,
        volumeMl = ml,
        unitPriceMilli = 1_799,
        // mL x thousandths of a euro per litre / 10 000 = cents.
        totalCents = ml * 1_799 / 10_000,
        fuelType = FuelType.SP95_E10,
        station = null,
        isFull = full,
        previousMissed = false,
    )

    private fun trip(
        start: Instant,
        end: Instant?,
        metres: Int,
        state: TripState = TripState.FINISHED,
    ) = Trip(id = 0, vehicleId = 1, startedAt = start, endedAt = end, distanceM = metres, state = state)
}
