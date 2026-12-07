package com.example.finman.presentation.home

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.di.AppContainer
import com.example.finman.presentation.format.dayLabel
import com.example.finman.presentation.format.formatMonthLong
import com.example.finman.presentation.format.formatMonthShort
import com.example.finman.presentation.onboarding.PermissionStatus
import com.example.finman.presentation.onboarding.notificationAccessIntent
import com.example.finman.presentation.onboarding.overlayIntent
import com.example.finman.presentation.onboarding.rememberPermissionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(container: AppContainer) {
    val vm: HomeViewModel = viewModel(factory = HomeViewModelFactory(container))
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()
    val month by vm.selectedMonth.collectAsStateWithLifecycle()
    val activeDate by vm.activeDate.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }

    val grouped = remember(transactions) { groupByDay(transactions) }
    val categories = remember(transactions) { categorySpend(transactions) }
    val permissions = rememberPermissionStatus()
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(vm) {
        vm.exported.collect { uri ->
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Finman transactions $month")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(share, "Export transactions"))
        }
    }

    if (showDatePicker) {
        val initial = activeDate ?: LocalDate.now()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        vm.setDate(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        )
                    }
                    showDatePicker = false
                }) { Text("Go to date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState, showModeToggle = false)
        }
    }

    Scaffold(containerColor = scheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HomeHeader(
                month = month,
                onPrevious = { vm.setMonth(shiftMonth(month, -1)) },
                onNext = { vm.setMonth(shiftMonth(month, 1)) }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!permissions.allGranted) {
                    item(key = "permissions") {
                        PermissionBanner(
                            status = permissions,
                            onOpen = {
                                context.startActivity(
                                    if (!permissions.notificationAccess) notificationAccessIntent(context)
                                    else overlayIntent(context)
                                )
                            }
                        )
                    }
                }
                item(key = "summary") {
                    SummaryCard(summary = summary, month = month)
                }
                item(key = "filter") {
                    FilterRow(
                        date = activeDate,
                        onAllMonth = { vm.setDate(null) },
                        onPickDate = { showDatePicker = true },
                        onExport = { vm.export(month) }
                    )
                }
                item(key = "category") {
                    CategoryBreakdown(
                        slices = categories,
                        caption = activeDate?.let { dayLabel(it) } ?: formatMonthLong(month)
                    )
                }
                item(key = "section") {
                    SectionHeader(count = transactions.size, filtered = activeDate != null)
                }
                if (grouped.isEmpty()) {
                    item(key = "empty") { EmptyState(date = activeDate) }
                } else {
                    grouped.forEach { (date, dayTransactions) ->
                        item(key = "day-$date") {
                            DayGroup(
                                date = date,
                                transactions = dayTransactions,
                                onDelete = { vm.delete(it) },
                                showDateHeader = activeDate == null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBanner(status: PermissionStatus, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = scheme.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Finish setup",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onPrimaryContainer
                )
                Text(
                    text = when {
                        !status.notificationAccess && !status.overlay ->
                            "Notification access and display-over-apps are off."
                        !status.notificationAccess -> "Notification access is off."
                        else -> "Display over other apps is off."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            TextButton(onClick = onOpen) {
                Text(
                    text = "Fix",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(
    month: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Finman",
            style = MaterialTheme.typography.headlineSmall,
            color = scheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        MonthSwitcher(month = month, onPrevious = onPrevious, onNext = onNext)
    }
}

@Composable
private fun MonthSwitcher(
    month: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous month",
                    tint = scheme.onSurfaceVariant
                )
            }
            Text(
                text = formatMonthShort(month),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 78.dp)
            )
            IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowRight,
                    contentDescription = "Next month",
                    tint = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FilterRow(
    date: LocalDate?,
    onAllMonth: () -> Unit,
    onPickDate: () -> Unit,
    onExport: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterPill(
            label = "All month",
            selected = date == null,
            onClick = onAllMonth
        )
        FilterPill(
            label = date?.let { dayLabel(it) } ?: "Pick a date",
            selected = date != null,
            onClick = onPickDate,
            leadingIcon = true
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onExport, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = "Export this month as CSV",
                tint = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) scheme.primary else scheme.surface,
        border = if (selected) null else BorderStroke(1.dp, scheme.outline),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (leadingIcon) 12.dp else 16.dp,
                end = 16.dp,
                top = 9.dp,
                bottom = 9.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    tint = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) scheme.onPrimary else scheme.onSurface
            )
        }
    }
}

@Composable
private fun SectionHeader(count: Int, filtered: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (filtered) "On this day" else "Transactions",
            style = MaterialTheme.typography.titleLarge,
            color = scheme.onBackground
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = if (count == 1) "1 entry" else "$count entries",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyState(date: LocalDate?) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = date?.let { "Nothing logged on ${dayLabel(it)}" } ?: "Nothing logged this month",
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Bank messages land here the moment they arrive.",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

private fun shiftMonth(month: String, delta: Long): String = runCatching {
    YearMonth.parse(month).plusMonths(delta).format(DateTimeFormatter.ofPattern("yyyy-MM"))
}.getOrDefault(month)

private fun groupByDay(
    transactions: List<TransactionEntity>
): List<Pair<LocalDate, List<TransactionEntity>>> {
    val zone = ZoneId.systemDefault()
    return transactions
        .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
        .toSortedMap(compareByDescending { it })
        .map { (date, list) -> date to list }
}
