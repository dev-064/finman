@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getTransactions: GetTransactionsUseCase,
    private val getSummary: GetMonthlySummaryUseCase,
    private val exportUseCase: ExportTransactionsUseCase,
    private val deleteTransaction: DeleteTransactionUseCase
) : ViewModel() {

    private val currentMonth = MutableStateFlow(
        YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
    )

    val selectedMonth: StateFlow<String> = currentMonth
    val transactions: StateFlow<List<TransactionEntity>> =
        currentMonth.flatMapLatest { getTransactions(it) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    val summary: StateFlow<TransactionDao.MonthlySummary?> =
        currentMonth.flatMapLatest { getSummary(it) }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun setMonth(month: String) {
        currentMonth.value = month
    }

    fun delete(transaction: TransactionEntity) {
        viewModelScope.launch { deleteTransaction(transaction) }
    }

    fun export(month: String? = null): Result<Uri> = exportUseCase(month)

    // For month picker
    val availableMonths: Flow<List<String>> = getTransactions(null)
        .map { list ->
            list.map { it.timestamp }
                .map { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
                .map { YearMonth.from(it).format(DateTimeFormatter.ofPattern("yyyy-MM")) }
                .distinct()
                .sortedDescending()
        }
}