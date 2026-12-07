package com.example.finman.domain.usecase

import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.transactionrepository.TransactionRepository

class DeleteTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(transaction: TransactionEntity) = repository.delete(transaction)
}
