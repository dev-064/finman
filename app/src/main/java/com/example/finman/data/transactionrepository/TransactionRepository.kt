package com.example.finman.data.transactionrepository

import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.local.db.dao.TransactionDao
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    suspend fun insert(transaction: TransactionEntity): Long
    suspend fun update(transaction: TransactionEntity)
    suspend fun delete(transaction: TransactionEntity)
    suspend fun deleteById(id: Long): Int
    fun getAllTransactions(): Flow<List<TransactionEntity>>
    fun getTransactionsForMonth(month: String): Flow<List<TransactionEntity>>
    fun getMonthlySummary(month: String): Flow<TransactionDao.MonthlySummary>
    fun getAvailableMonths(): Flow<List<String>>
}

class TransactionRepositoryImpl(private val dao: TransactionDao) : TransactionRepository {
    override suspend fun insert(transaction: TransactionEntity): Long = dao.insert(transaction)
    override suspend fun update(transaction: TransactionEntity) = dao.update(transaction)
    override suspend fun delete(transaction: TransactionEntity) = dao.delete(transaction)
    override suspend fun deleteById(id: Long): Int = dao.deleteById(id)
    override fun getAllTransactions(): Flow<List<TransactionEntity>> = dao.getAllTransactions()
    override fun getTransactionsForMonth(month: String): Flow<List<TransactionEntity>> = dao.getTransactionsForMonth(month)
    override fun getMonthlySummary(month: String): Flow<TransactionDao.MonthlySummary> = dao.getMonthlySummary(month)
    override fun getAvailableMonths(): Flow<List<String>> = dao.getAvailableMonths()
}
