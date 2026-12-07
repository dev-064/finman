package com.example.finman.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.finman.data.local.db.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE strftime('%Y-%m', timestamp/1000, 'unixepoch') = :month ORDER BY timestamp DESC")
    fun getTransactionsForMonth(month: String): Flow<List<TransactionEntity>>

    @Query("""
        SELECT
            SUM(CASE WHEN type = 'DEBIT' THEN amount ELSE 0 END) AS totalSpent,
            SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END) AS totalReceived
        FROM transactions
        WHERE strftime('%Y-%m', timestamp/1000, 'unixepoch') = :month
    """)
    fun getMonthlySummary(month: String): Flow<MonthlySummary>

    @Query("SELECT DISTINCT strftime('%Y-%m', timestamp/1000, 'unixepoch') AS month FROM transactions ORDER BY month DESC")
    fun getAvailableMonths(): Flow<List<String>>

    data class MonthlySummary(
        val totalSpent: Double?,
        val totalReceived: Double?
    )
}
