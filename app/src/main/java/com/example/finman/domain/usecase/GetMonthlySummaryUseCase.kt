package com.example.finman.domain.usecase

import com.example.finman.data.local.db.dao.TransactionDao
import com.example.finman.data.transactionrepository.TransactionRepository
import kotlinx.coroutines.flow.Flow

class GetMonthlySummaryUseCase(private val repository: TransactionRepository) {
    operator fun invoke(month: String): Flow<TransactionDao.MonthlySummary> =
        repository.getMonthlySummary(month)
}
