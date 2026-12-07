package com.example.finman.presentation.home

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.local.db.dao.TransactionDao
import com.example.finman.di.AppContainer
import com.example.finman.domain.usecase.DeleteTransactionUseCase
import com.example.finman.domain.usecase.ExportTransactionsUseCase
import com.example.finman.domain.usecase.GetMonthlySummaryUseCase
import com.example.finman.domain.usecase.GetTransactionsUseCase
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val getTransactions: GetTransactionsUseCase,
    private val getSummary: GetMonthlySummaryUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
    private val exportTransactions: ExportTransactionsUseCase
) : ViewModel() {

    private val currentMonth = MutableStateFlow(YearMonth.now().format(FMT))
    val selectedMonth: StateFlow<String> = currentMonth.asStateFlow()

    /** Null means "the whole month"; a date narrows the list and the jump-to date. */
    private val selectedDate = MutableStateFlow<LocalDate?>(null)
    val activeDate: StateFlow<LocalDate?> = selectedDate.asStateFlow()

    val transactions: StateFlow<List<TransactionEntity>> =
        combine(
            currentMonth.flatMapLatest { getTransactions(it) },
            selectedDate
        ) { monthTransactions, date ->
            if (date == null) monthTransactions
            else monthTransactions.filter { it.localDate() == date }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val summary: StateFlow<TransactionDao.MonthlySummary?> =
        currentMonth.flatMapLatest { getSummary(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val availableMonths: StateFlow<List<String>> =
        getTransactions(null)
            .map { list ->
                list.map { YearMonth.from(it.localDate()).format(FMT) }
                    .distinct()
                    .sortedDescending()
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _exported = MutableSharedFlow<Uri>(extraBufferCapacity = 1)
    val exported: SharedFlow<Uri> = _exported.asSharedFlow()

    fun setMonth(month: String) {
        selectedDate.value = null
        currentMonth.value = month
    }

    /** Jump to a date: switches the month first so the row is always in the loaded list. */
    fun setDate(date: LocalDate?) {
        if (date != null) {
            currentMonth.value = YearMonth.from(date).format(FMT)
        }
        selectedDate.value = date
    }

    fun delete(transaction: TransactionEntity) {
        viewModelScope.launch { deleteTransaction(transaction) }
    }

    fun export(month: String) {
        viewModelScope.launch {
            runCatching { exportTransactions(month) }
                .onSuccess { _exported.emit(it) }
                .onFailure { Log.e(TAG, "export failed", it) }
        }
    }

    companion object {
        private const val TAG = "FinmanExport"
        private val FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
    }
}

private fun TransactionEntity.localDate(): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

class HomeViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return HomeViewModel(
            container.getTransactions,
            container.getMonthlySummary,
            container.deleteTransaction,
            container.exportTransactions
        ) as T
    }
}
