data class ParsedTransaction(
    val amount: Double,
    val type: TransactionType,
    val merchant: String?,
    val sourcePackage: String,
    val rawText: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toEntity(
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
}