@Entity(
    tableName = "transactions",
    indices = [Index(value = ["timestamp"], name = "idx_timestamp"),
        Index(value = ["type"], name = "idx_type"),
        Index(value = ["category"], name = "idx_category")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,                    // Always positive
    val type: TransactionType,             // CREDIT / DEBIT
    val merchant: String?,                 // Extracted from notification
    val note: String?,                     // User-entered description
    val category: TransactionCategory,     // FOOD, TRAVEL, BILLS, SHOPPING, TRANSFER, OTHER
    val sourcePackage: String,             // e.g., "com.google.android.apps.nbu.paisa.user"
    val timestamp: Long,                   // Transaction time (epoch ms)
    val createdAt: Long = System.currentTimeMillis() // Entry creation time
)

enum class TransactionType { CREDIT, DEBIT }

enum class TransactionCategory {
    FOOD, TRAVEL, BILLS, SHOPPING, TRANSFER, OTHER
}