class SaveTransactionUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(transaction: TransactionEntity) = repository.insert(transaction)
}

class GetTransactionsUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(month: String? = null): Flow<List<TransactionEntity>> =
        if (month != null) repository.getTransactionsForMonth(month)
        else repository.getAllTransactions()
}

class GetMonthlySummaryUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(month: String): Flow<TransactionDao.MonthlySummary> =
        repository.getMonthlySummary(month)
}

class ExportTransactionsUseCase @Inject constructor(
    private val repository: TransactionRepository,
    @ApplicationContext private val context: Context
) {
    operator fun invoke(month: String? = null): Result<Uri> = runCatching {
        val transactions = if (month != null) {
            repository.getTransactionsForMonthBlocking(month)
        } else {
            repository.getAllTransactionsBlocking()
        }
        val file = File(context.cacheDir, "expenses_${month ?: "all"}_${System.currentTimeMillis()}.csv")
        file.writeText(generateCsv(transactions))
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun generateCsv(list: List<TransactionEntity>): String {
        val header = "Date,Type,Amount,Merchant,Note,Category,Source App\n"
        val rows = list.map { t ->
            val date = Instant.ofEpochMilli(t.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            val type = t.type.name
            val amount = t.amount
            val merchant = t.merchant ?: ""
            val note = t.note?.replace("\"", "\"\"") ?: ""
            val category = t.category.name
            val source = t.sourcePackage
            "\"$date\",\"$type\",$amount,\"$merchant\",\"$note\",\"$category\",\"$source\""
        }.joinToString("\n")
        return header + rows
    }
}