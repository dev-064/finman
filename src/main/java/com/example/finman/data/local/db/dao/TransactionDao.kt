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

    // Reactive queries — return Flow for auto-UI updates
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE strftime('%Y-%m', timestamp/1000, 'unixepoch') = :month ORDER BY timestamp DESC")
    fun getTransactionsForMonth(month: String): Flow<List<TransactionEntity>>  // month = "2025-01"

    @Query("""
        SELECT
            SUM(CASE WHEN type = 'DEBIT' THEN amount ELSE 0 END) as totalSpent,
            SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END) as totalReceived
        FROM transactions
        WHERE strftime('%Y-%m', timestamp/1000, 'unixepoch') = :month
    """)
    fun getMonthlySummary(month: String): Flow<MonthlySummary>

    @Query("SELECT DISTINCT strftime('%Y-%m', timestamp/1000, 'unixepoch') as month FROM transactions ORDER BY month DESC")
    fun getAvailableMonths(): Flow<List<String>>

    data class MonthlySummary(
        val totalSpent: Double,
        val totalReceived: Double
    ) {
        val netFlow: Double get() = totalReceived - totalSpent
    }
}