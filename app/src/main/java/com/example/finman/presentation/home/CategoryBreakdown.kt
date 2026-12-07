package com.example.finman.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.model.TransactionType
import com.example.finman.presentation.format.categoryLabel
import com.example.finman.presentation.format.formatRupees

data class CategorySlice(
    val category: String,
    val amount: Double,
    val share: Float,
    val count: Int
)

/** Spending per category, biggest first. Credits are excluded: this is a spend view. */
fun categorySpend(transactions: List<TransactionEntity>): List<CategorySlice> {
    val byCategory = transactions
        .filter { it.type == TransactionType.DEBIT }
        .groupBy { it.category.name }
        .mapValues { (_, rows) -> rows.sumOf { it.amount } }

    val total = byCategory.values.sum()
    if (total <= 0.0) return emptyList()

    return byCategory
        .map { (category, amount) ->
            CategorySlice(
                category = category,
                amount = amount,
                share = (amount / total).toFloat(),
                count = transactions.count {
                    it.type == TransactionType.DEBIT && it.category.name == category
                }
            )
        }
        .sortedByDescending { it.amount }
}

@Composable
fun CategoryBreakdown(
    slices: List<CategorySlice>,
    caption: String
) {
    if (slices.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val total = slices.sumOf { it.amount }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "By category",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))

            slices.forEach { slice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = categoryLabel(slice.category),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatRupees(slice.amount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurface
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${(slice.share * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.width(36.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(scheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(slice.share.coerceIn(0f, 1f))
                                    .height(5.dp)
                                    .background(scheme.primary)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Total spend ${formatRupees(total)}",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}
