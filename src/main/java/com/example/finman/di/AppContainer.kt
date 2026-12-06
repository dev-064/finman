class AppContainer @Inject constructor(@ApplicationContext context: Context) {
    val appDatabase: AppDatabase = AppDatabase.getDatabase(context)
    val transactionDao: TransactionDao = appDatabase.transactionDao()
    val transactionRepository: TransactionRepository = TransactionRepositoryImpl(transactionDao)
    val bankRegexRegistry: BankRegexRegistry = BankRegexRegistry()
    val overlayLauncher: OverlayLauncher = OverlayLauncherImpl(context)

    // Use cases
    val saveTransaction = SaveTransactionUseCase(transactionRepository)
    val getTransactions = GetTransactionsUseCase(transactionRepository)
    val getMonthlySummary = GetMonthlySummaryUseCase(transactionRepository)
    val exportTransactions = ExportTransactionsUseCase(transactionRepository, context)
    // toggleAppMonitoring removed - universal notification parsing, no whitelist needed
    val deleteTransaction = DeleteTransactionUseCase(transactionRepository)
}

// Application class
class FinmanApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Create notification channel for foreground service
        createOverlayChannel()
    }

    private fun createOverlayChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                OverlayForegroundService.CHANNEL_ID,
                "Transaction Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Shows transaction input overlay" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}