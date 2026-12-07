package com.example.finman.domain.usecase

import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.transactionrepository.TransactionRepository

class SaveTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(transaction: TransactionEntity): Long = repository.insert(transaction)
}
