package com.example.finman.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.model.TransactionType
import com.example.finman.presentation.format.categoryLabel
import com.example.finman.presentation.format.dayLabel
import com.example.finman.presentation.format.formatRupees
import com.example.finman.presentation.format.timeLabel
import java.time.LocalDate

/** One calendar day, one card: header above, rows split by a hairline. */
@Composable
fun DayGroup(
    date: LocalDate,
    transactions: List<TransactionEntity>,
    onDelete: (TransactionEntity) -> Unit,
    showDateHeader: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showDateHeader) {
            Text(
                text = dayLabel(date),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outline)
        ) {
            Column {
                transactions.forEachIndexed { index, transaction ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            thickness = 1.dp,
                            color = scheme.outline
                        )
                    }
                    TransactionRow(transaction = transaction, onDelete = onDelete)
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(
    transaction: TransactionEntity,
    onDelete: (TransactionEntity) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isCredit = transaction.type == TransactionType.CREDIT
    val amountColor = if (isCredit) scheme.primary else scheme.onSurface
    val sign = if (isCredit) "+" else "\u2212"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(category = transaction.category.name, isCredit = isCredit)

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.merchant?.takeIf { it.isNotBlank() }
                    ?: categoryLabel(transaction.category.name),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append(categoryLabel(transaction.category.name))
                    transaction.note?.takeIf { it.isNotBlank() }?.let { append(" \u00b7 ").append(it) }
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = sign + formatRupees(transaction.amount),
                style = MaterialTheme.typography.titleMedium,
                color = amountColor,
                maxLines = 1
            )
            Text(
                text = timeLabel(transaction.timestamp),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }

        IconButton(
            onClick = { onDelete(transaction) },
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Delete transaction",
                tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Typographic stand-in for a category icon: one letter on the tint. */
@Composable
private fun CategoryBadge(category: String, isCredit: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.size(38.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(12.dp),
            color = if (isCredit) scheme.primaryContainer else scheme.surfaceVariant
        ) {}
        Text(
            text = category.take(1),
            style = MaterialTheme.typography.labelMedium,
            color = if (isCredit) scheme.onPrimaryContainer else scheme.onSurfaceVariant
        )
    }
}
