package com.example.finman.data.model

import com.example.finman.data.local.db.TransactionEntity

data class ParsedTransaction(
    val amount: Double,
    val type: TransactionType,
    val merchant: String?,
    val sourcePackage: String,
    val rawText: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toTransaction(
        note: String? = null,
        category: TransactionCategory = TransactionCategory.OTHER
    ): Transaction = Transaction(
        amount = amount,
        type = type,
        merchant = merchant,
        category = category,
        sourcePackage = sourcePackage,
        timestamp = timestamp,
        note = note
    )

    fun toEntity(
        note: String? = null,
        category: TransactionCategory = TransactionCategory.OTHER
    ): TransactionEntity = TransactionEntity(
        amount = amount,
        type = type,
        merchant = merchant,
        note = note,
        category = category,
        sourcePackage = sourcePackage,
        timestamp = timestamp
    )
}
