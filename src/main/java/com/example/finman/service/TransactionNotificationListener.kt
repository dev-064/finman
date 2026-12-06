class TransactionNotificationListener : NotificationListenerService() {
    private lateinit var parser: BankRegexRegistry
    private lateinit var repository: TransactionRepository
    private lateinit var overlayLauncher: OverlayLauncher

    override fun onCreate() {
        super.onCreate()
        // Manual DI — AppContainer provides instances
        val container = (application as FinmanApplication).container
        parser = container.bankRegexRegistry
        repository = container.transactionRepository
        overlayLauncher = container.overlayLauncher
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // Must be fast — runs on main thread of system-bound service
        // Offload parsing to IO dispatcher immediately
        CoroutineScope(Dispatchers.IO).launch {
            val parsed = parser.parse(sbn)
            parsed?.let { transaction ->
                // Launch overlay on main thread (no whitelist check - universal parsing)
                runOnUiThread {
                    overlayLauncher.showOverlay(transaction)
                }
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: NotificationRankingMap?) {
        // Optional: clean up if needed
    }

    companion object {
        fun createEnableIntent(context: Context): Intent =
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }
}