interface TransactionRepository {
    suspend fun insert(transaction: TransactionEntity): Long
    suspend fun update(transaction: TransactionEntity)
    suspend fun delete(transaction: TransactionEntity)
    suspend fun deleteById(id: Long): Int
    fun getAllTransactions(): Flow<List<TransactionEntity>>
    fun getTransactionsForMonth(month: String): Flow<List<TransactionEntity>>
    fun getMonthlySummary(month: String): Flow<TransactionDao.MonthlySummary>
    fun getAvailableMonths(): Flow<List<String>>
    fun getTransactionsForMonthBlocking(month: String): List<TransactionEntity>
    fun getAllTransactionsBlocking(): List<TransactionEntity>
}

class TransactionRepositoryImpl @Inject constructor(
    private val dao: TransactionDao
) : TransactionRepository {
    override suspend fun insert(transaction: TransactionEntity): Long = dao.insert(transaction)

    override suspend fun update(transaction: TransactionEntity) = dao.update(transaction)

    override suspend fun delete(transaction: TransactionEntity) = dao.delete(transaction)

    override suspend fun deleteById(id: Long): Int = dao.deleteById(id)

    override fun getAllTransactions(): Flow<List<TransactionEntity>> = dao.getAllTransactions()

    override fun getTransactionsForMonth(month: String): Flow<List<TransactionEntity>> =
        dao.getTransactionsForMonth(month)

    override fun getMonthlySummary(month: String): Flow<TransactionDao.MonthlySummary> =
        dao.getMonthlySummary(month)

    override fun getAvailableMonths(): Flow<List<String>> = dao.getAvailableMonths()

    override fun getTransactionsForMonthBlocking(month: String): List<TransactionEntity> =
        dao.getTransactionsForMonth(month).firstOrNull() ?: emptyList().toFlow().first()

    override fun getAllTransactionsBlocking(): List<TransactionEntity> =
        dao.getAllTransactions().firstOrNull() ?: emptyList()
}