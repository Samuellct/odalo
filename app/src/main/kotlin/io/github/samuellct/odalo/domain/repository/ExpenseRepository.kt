package io.github.samuellct.odalo.domain.repository

import io.github.samuellct.odalo.domain.model.Expense
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {
    /** Expenses of a vehicle, most recent first. */
    fun observeByVehicle(vehicleId: Long): Flow<List<Expense>>

    fun observe(id: Long): Flow<Expense?>

    suspend fun add(expense: Expense): Long

    suspend fun update(expense: Expense)

    suspend fun delete(expense: Expense)
}
