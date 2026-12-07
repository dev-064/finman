package com.dev064.finman.domain.usecase

import com.dev064.finman.data.local.db.dao.TransactionDao
import com.dev064.finman.data.transactionrepository.TransactionRepository
import kotlinx.coroutines.flow.Flow

class GetMonthlySummaryUseCase(private val repository: TransactionRepository) {
    operator fun invoke(month: String): Flow<TransactionDao.MonthlySummary> =
        repository.getMonthlySummary(month)
}
