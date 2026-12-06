@Composable
fun SummaryCard(summary: TransactionDao.MonthlySummary?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Monthly Summary",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (summary != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Spent: -₹${summary.totalSpent}",
                        style = MaterialTheme.typrology.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        "Received: +₹${summary.totalReceived}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Net: ${summary.netFlow >= 0 ? "+" : ""}${summary.netFlow}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (summary.netFlow >= 0) MaterialTheme.colorScheme.primary
                              else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    "No data for current month",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}