package io.github.samuellct.odalo.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.samuellct.odalo.domain.model.ExpenseCategory
import java.time.LocalDate

/** A non-fuel expense. Amount in cents. */
@Entity(
    tableName = "expense",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId", "date")],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val date: LocalDate,
    val amountCents: Int,
    val category: ExpenseCategory,
    val odometerKm: Int?,
    val note: String?,
    /** Path relative to the app's private files directory. */
    val photoPath: String?,
)
