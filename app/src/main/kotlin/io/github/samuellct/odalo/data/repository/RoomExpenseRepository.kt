package io.github.samuellct.odalo.data.repository

import io.github.samuellct.odalo.data.local.dao.ExpenseDao
import io.github.samuellct.odalo.domain.model.Expense
import io.github.samuellct.odalo.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomExpenseRepository @Inject constructor(
    private val dao: ExpenseDao,
) : ExpenseRepository {
    override fun observeByVehicle(vehicleId: Long): Flow<List<Expense>> =
        dao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override fun observe(id: Long): Flow<Expense?> = dao.observe(id).map { it?.toDomain() }

    override suspend fun photoPaths(): Set<String> = dao.getAll().mapNotNull { it.photoPath }.toSet()

    override suspend fun add(expense: Expense): Long = dao.insert(expense.toEntity())

    override suspend fun update(expense: Expense) = dao.update(expense.toEntity())

    override suspend fun delete(expense: Expense) = dao.delete(expense.toEntity())
}
