package com.example.finman.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.finman.data.local.db.dao.TransactionDao
import com.example.finman.presentation.format.formatMonthLong
import com.example.finman.presentation.format.formatRupees
import kotlin.math.abs

/**
 * The one saturated block on the page: this month's spend as the hero figure,
 * income and net as the two supporting facts.
 */
@Composable
fun SummaryCard(
    summary: TransactionDao.MonthlySummary?,
    month: String
) {
    val spent = summary?.totalSpent ?: 0.0
    val received = summary?.totalReceived ?: 0.0
    val net = received - spent
    val total = spent + received
    val spentFraction = if (total > 0.0) (spent / total).toFloat() else 0f

    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = scheme.primary
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Spent in ${formatMonthLong(month)}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onPrimary.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = formatRupees(spent),
                style = MaterialTheme.typography.displayLarge,
                color = scheme.onPrimary,
                maxLines = 1
            )

            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(scheme.onPrimary.copy(alpha = 0.24f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(spentFraction.coerceIn(0f, 1f))
                        .height(4.dp)
                        .background(scheme.onPrimary)
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.Top
            ) {
                SummaryStat(
                    label = "Received",
                    value = formatRupees(received),
                    modifier = Modifier.weight(1f)
                )
                SummaryStat(
                    label = "Net",
                    value = (if (net < 0) "\u2212" else "+") + formatRupees(abs(net)),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onPrimary.copy(alpha = 0.66f)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = scheme.onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
