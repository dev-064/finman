package com.example.finman.data.model

data class Transaction(
    val amount: Double,
    val type: TransactionType,
    val merchant: String?,
    val category: TransactionCategory,
    val sourcePackage: String,
    val timestamp: Long,
    val note: String? = null
)

enum class TransactionType { CREDIT, DEBIT }

enum class TransactionCategory {
    FOOD, TRAVEL, BILLS, SHOPPING, TRANSFER, OTHER
}
