package com.example.finman.domain.usecase

import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.transactionrepository.TransactionRepository
import kotlinx.coroutines.flow.Flow

class GetTransactionsUseCase(private val repository: TransactionRepository) {
    operator fun invoke(month: String? = null): Flow<List<TransactionEntity>> =
        if (month != null) repository.getTransactionsForMonth(month)
        else repository.getAllTransactions()
}
