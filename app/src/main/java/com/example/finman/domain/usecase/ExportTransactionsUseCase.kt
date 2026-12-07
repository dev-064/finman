package com.example.finman.domain.usecase

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.transactionrepository.TransactionRepository
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.first

class ExportTransactionsUseCase(
    private val repository: TransactionRepository,
    private val context: Context
) {
    suspend operator fun invoke(month: String? = null): Uri {
        val transactions = if (month != null) {
            repository.getTransactionsForMonth(month).first()
        } else {
            repository.getAllTransactions().first()
        }

        val file = File(context.cacheDir, "expenses_${month ?: "all"}_${System.currentTimeMillis()}.csv")
        file.writeText(generateCsv(transactions))

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun generateCsv(list: List<TransactionEntity>): String {
        val header = "Date,Type,Amount,Merchant,Note,Category,Source App\n"
        val rows = list.joinToString("\n") { t ->
            val date = Instant.ofEpochMilli(t.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            val merchant = t.merchant?.replace("\"", "\"\"") ?: ""
            val note = t.note?.replace("\"", "\"\"") ?: ""
            "\"$date\",\"${t.type.name}\",${t.amount},\"$merchant\",\"$note\",\"${t.category.name}\",\"${t.sourcePackage}\""
        }
        return header + rows
    }
}
