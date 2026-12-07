package com.example.finman.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.finman.data.model.TransactionCategory
import com.example.finman.data.model.TransactionType

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestamp"], name = "idx_timestamp"),
        Index(value = ["type"], name = "idx_type"),
        Index(value = ["category"], name = "idx_category")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val type: TransactionType,
    val merchant: String?,
    val note: String?,
    val category: TransactionCategory,
    val sourcePackage: String,
    val timestamp: Long,
    val createdAt: Long = System.currentTimeMillis()
)
