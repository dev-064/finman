package com.dev064.finman.domain.usecase

import com.dev064.finman.data.local.db.TransactionEntity
import com.dev064.finman.data.transactionrepository.TransactionRepository

class DeleteTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(transaction: TransactionEntity) = repository.delete(transaction)
}
