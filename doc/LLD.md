# Low-Level Design (LLD)
## Offline-First Android finman — MVP

---

### 1. Package Structure

```
com.example.finman
├── data
│   ├── local
│   │   ├── db
│   │   │   ├── AppDatabase.kt
│   │   │   ├── TransactionEntity.kt
│   │   │   └── dao
│   │   │       └── TransactionDao.kt
│   │   ├── datastore
│   │   │   ├── PreferencesKeys.kt
│   │   │   └── AppPreferencesRepository.kt
│   │   └── repository
│   │       └── TransactionRepository.kt
│   └── model
│       ├── Transaction.kt
│       └── ParsedTransaction.kt
├── domain
│   ├── parser
│   │   ├── TransactionParser.kt
│   │   ├── RegexRule.kt
│   │   └── BankRegexRegistry.kt
│   └── usecase
│       ├── SaveTransactionUseCase.kt
│       ├── GetTransactionsUseCase.kt
│       ├── GetMonthlySummaryUseCase.kt
│       ├── ExportTransactionsUseCase.kt
│       └── ToggleAppMonitoringUseCase.kt
├── presentation
│   ├── onboarding
│   │   ├── OnboardingScreen.kt
│   │   ├── OnboardingViewModel.kt
│   │   └── AppPickerScreen.kt
│   ├── home
│   │   ├── HomeScreen.kt
│   │   ├── HomeViewModel.kt
│   │   ├── TransactionItem.kt
│   │   └── SummaryCard.kt
│   ├── overlay
│   │   ├── OverlayService.kt
│   │   ├── FloatingInputDialog.kt
│   │   └── OverlayViewModel.kt
│   ├── manualentry
│   │   ├── ManualEntryDialog.kt
│   │   └── ManualEntryViewModel.kt
│   ├── settings
│   │   ├── SettingsScreen.kt
│   │   └── SettingsViewModel.kt
│   └── export
│       └── ExportHelper.kt
├── service
│   ├── NotificationListener.kt
│   └── OverlayForegroundService.kt
├── di
│   └── AppContainer.kt
└── FinanceTrackerApplication.kt
```

---

### 2. Data Layer — Room Database

#### 2.1 TransactionEntity.kt
```kotlin
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestamp"], name = "idx_timestamp"),
        Index(value = ["type"], name = "idx_type"),
        Index(value = ["category"], name = "idx_category")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,                    // Always positive
    val type: TransactionType,             // CREDIT / DEBIT
    val merchant: String?,                 // Extracted from notification
    val note: String?,                     // User-entered description
    val category: TransactionCategory,     // FOOD, TRAVEL, BILLS, SHOPPING, TRANSFER, OTHER
    val sourcePackage: String,             // e.g., "com.google.android.apps.nbu.paisa.user"
    val timestamp: Long,                   // Transaction time (epoch ms)
    val createdAt: Long = System.currentTimeMillis() // Entry creation time
)

enum class TransactionType { CREDIT, DEBIT }

enum class TransactionCategory {
    FOOD, TRAVEL, BILLS, SHOPPING, TRANSFER, OTHER
}
```

#### 2.2 TransactionDao.kt
```kotlin
@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    // Reactive queries — return Flow for auto-UI updates
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE strftime('%Y-%m', timestamp/1000, 'unixepoch') = :month ORDER BY timestamp DESC")
    fun getTransactionsForMonth(month: String): Flow<List<TransactionEntity>>  // month = "2025-01"

    @Query("""
        SELECT
            SUM(CASE WHEN type = 'DEBIT' THEN amount ELSE 0 END) as totalSpent,
            SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END) as totalReceived
        FROM transactions
        WHERE strftime('%Y-%m', timestamp/1000, 'unixepoch') = :month
    """)
    fun getMonthlySummary(month: String): Flow<MonthlySummary>

    @Query("SELECT DISTINCT strftime('%Y-%m', timestamp/1000, 'unixepoch') as month FROM transactions ORDER BY month DESC")
    fun getAvailableMonths(): Flow<List<String>>

    data class MonthlySummary(
        val totalSpent: Double,
        val totalReceived: Double
    ) {
        val netFlow: Double get() = totalReceived - totalSpent
    }
}
```

#### 2.3 AppDatabase.kt
```kotlin
@Database(
    entities = [TransactionEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "finman_db"
                )
                    .fallbackToDestructiveMigration() // MVP only; replace with migrations later
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
```

---

### 3. Data Layer — DataStore Preferences

#### 3.1 PreferencesKeys.kt
```kotlin
object PreferencesKeys {
    // Universal RegexRule - applied to all notifications
    val REGEX_RULES = stringPreferencesKey("regex_rules")

    // JSON string: List<String> custom categories
    val CUSTOM_CATEGORIES = stringPreferencesKey("custom_categories")

    // Boolean: onboarding completed
    val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

    // Default regex rules seeded on first install
    const val DEFAULT_REGEX_RULES_JSON = """
    const val DEFAULT_REGEX_RULES_JSON = """{
          "amount": "₹\\s*([\\d,]+(?:\\.\\d{1,2})?)",
          "merchant": "(?:to|at|paid to)\\s+([A-Za-z0-9\\s&.-]+?)(?:\\.|\\s+via|\\s+on|$)",
          "typeDebit": "debited|paid|sent",
          "typeCredit": "credited|received"
        }""".trimIndent()
    """
}
```

#### 3.2 AppPreferencesRepository.kt
```kotlin
class AppPreferencesRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val dataStore: DataStore<Preferences> = context.preferencesDataStore("app_prefs")

    // Regex rules - universal rules applied to all notifications
    val regexRules: Flow<Map<String, RegexRule>>
    val regexRules: Flow<Map<String, RegexRule>> = dataStore.data
        .map { prefs ->
            val json = prefs[PreferencesKeys.REGEX_RULES] ?: PreferencesKeys.DEFAULT_REGEX_RULES_JSON
            parseRegexRules(json)
        }
        .distinctUntilChanged()

    suspend fun updateRegexRules(rules: Map<String, RegexRule>) {
        dataStore.edit { it[PreferencesKeys.REGEX_RULES] = toJson(rules) }
    }

    // Custom categories
    val customCategories: Flow<List<String>> = dataStore.data
        .map { prefs ->
            val json = prefs[PreferencesKeys.CUSTOM_CATEGORIES] ?: "[]"
            parseCategories(json)
        }
        .distinctUntilChanged()

    suspend fun addCustomCategory(category: String) {
        dataStore.edit { prefs ->
            val current = prefs[PreferencesKeys.CUSTOM_CATEGORIES]?.let { parseCategories(it) } ?: emptyList()
            if (category !in current) {
                it[PreferencesKeys.CUSTOM_CATEGORIES] = toJson(current + category)
            }
        }
    }

    // Onboarding flag
    val onboardingComplete: Flow<Boolean> = dataStore.data
        .map { it[PreferencesKeys.ONBOARDING_COMPLETE] ?: false }
        .distinctUntilChanged()

    suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[PreferencesKeys.ONBOARDING_COMPLETE] = complete }
    }
}

@Serializable
data class RegexRule(
    val amount: String,
    val merchant: String,
    val typeDebit: String,
    val typeCredit: String
)
```

---

### 4. Domain Layer — Transaction Parser

#### 4.1 ParsedTransaction.kt
```kotlin
data class ParsedTransaction(
    val amount: Double,
    val type: TransactionType,
    val merchant: String?,
    val sourcePackage: String,
    val rawText: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toEntity(
        note: String? = null,
        category: TransactionCategory = TransactionCategory.OTHER
    ): TransactionEntity = TransactionEntity(
        amount = amount,
        type = type,
        merchant = merchant,
        note = note,
        category = category,
        sourcePackage = sourcePackage,
        timestamp = timestamp
    )
}
```

#### 4.2 BankRegexRegistry.kt
```kotlin
class BankRegexRegistry @Inject constructor(
    private val prefsRepo: AppPreferencesRepository
) {
    private var cachedRules: Map<String, RegexRule> = emptyMap()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    init {
        scope.launch {
            prefsRepo.regexRules.collect { rules ->
                cachedRules = rules
            }
        }
    }

    suspend fun parse(notification: StatusBarNotification): ParsedTransaction? {
        val pkg = notification.packageName
        val rule = cachedRules[pkg] ?: return null

        // Privacy: whitelist checked by caller (NotificationListener)
        val bundle = notification.notification.extras
        val bigText = bundle.getString(Notification.EXTRA_BIG_TEXT)
        val text = bundle.getString(Notification.EXTRA_TEXT)
        val title = bundle.getString(Notification.EXTRA_TITLE) ?: ""

        val content = bigText ?: text ?: return null
        val fullText = "$title. $content"

        // Skip group summary notifications (phantom transactions)
        if ((notification.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            return null
        }

        // Negative filter: OTP, failed, promo, verification
        val lower = fullText.lowercase()
        val negativeKeywords = listOf("otp", "verification", "code", "failed", "insufficient", "reversed", "promo", "offer", "cashback")
        if (negativeKeywords.any { lower.contains(it) }) {
            return null
        }

        // Extract amount
        val amountMatch = Regex(rule.amount).find(fullText)
            ?: return null
        val amountStr = amountMatch.groupValues[1].replace(",", "")
        val amount = amountStr.toDoubleOrNull() ?: return null

        // Determine type (credit/debit)
        val type = when {
            Regex(rule.typeDebit, RegexOption.IGNORE_CASE).containsMatchIn(fullText) -> TransactionType.DEBIT
            Regex(rule.typeCredit, RegexOption.IGNORE_CASE).containsMatchIn(fullText) -> TransactionType.CREDIT
            else -> return null // Unknown type
        }

        // Extract merchant (optional)
        val merchant = Regex(rule.merchant).find(fullText)?.groupValues?.get(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        return ParsedTransaction(
            amount = amount,
            type = type,
            merchant = merchant,
            sourcePackage = pkg,
            rawText = fullText
        )
    }
}
```

---

### 5. Domain Layer — Use Cases

#### 5.1 SaveTransactionUseCase.kt
```kotlin
class SaveTransactionUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(transaction: TransactionEntity) = repository.insert(transaction)
}
```

#### 5.2 GetTransactionsUseCase.kt
```kotlin
class GetTransactionsUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(month: String? = null): Flow<List<TransactionEntity>> =
        if (month != null) repository.getTransactionsForMonth(month)
        else repository.getAllTransactions()
}
```

#### 5.3 GetMonthlySummaryUseCase.kt
```kotlin
class GetMonthlySummaryUseCase @Inject constructor(
    private val repository: TransactionRepository
) {
    operator fun invoke(month: String): Flow<TransactionDao.MonthlySummary> =
        repository.getMonthlySummary(month)
}
```

#### 5.4 ExportTransactionsUseCase.kt
```kotlin
class ExportTransactionsUseCase @Inject constructor(
    private val repository: TransactionRepository,
    @ApplicationContext private val context: Context
) {
    operator fun invoke(month: String? = null): Result<Uri> = runCatching {
        val transactions = if (month != null) {
            repository.getTransactionsForMonthBlocking(month)
        } else {
            repository.getAllTransactionsBlocking()
        }

        val file = File(context.cacheDir, "expenses_${month ?: "all"}_${System.currentTimeMillis()}.csv")
        file.writeText(generateCsv(transactions))
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun generateCsv(list: List<TransactionEntity>): String {
        val header = "Date,Type,Amount,Merchant,Note,Category,Source App\n"
        val rows = list.map { t ->
            val date = Instant.ofEpochMilli(t.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            val type = t.type.name
            val amount = t.amount
            val merchant = t.merchant ?: ""
            val note = t.note?.replace("\"", "\"\"") ?: ""
            val category = t.category.name
            val source = t.sourcePackage
            "\"$date\",\"$type\",$amount,\"$merchant\",\"$note\",\"$category\",\"$source\""
        }.joinToString("\n")
        return header + rows
    }
}
```

---

### 6. Service Layer — NotificationListener

#### 6.1 NotificationListener.kt
```kotlin
class TransactionNotificationListener : NotificationListenerService() {

    private lateinit var parser: BankRegexRegistry
    private lateinit var repository: TransactionRepository
    private lateinit var overlayLauncher: OverlayLauncher

    override fun onCreate() {
        super.onCreate()
        // Manual DI — AppContainer provides instances
        val container = (application as FinanceTrackerApplication).container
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
                // Launch overlay on main thread (universal parsing, no whitelist)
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
```

**Manifest entry:**
```xml
<service
    android:name=".service.TransactionNotificationListener"
    android:label="@string/notification_listener_label"
    android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
    android:exported="true">
    <intent-filter>
        <action android:name="android.service.notification.NotificationListenerService" />
    </intent-filter>
</service>
```

---

### 7. Service Layer — Floating Overlay

#### 7.1 OverlayForegroundService.kt
```kotlin
class OverlayForegroundService : LifecycleService(), SavedStateRegistryOwner {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private var composeView: ComposeView? = null
    private var currentTransaction: ParsedTransaction? = null
    private val viewModel: OverlayViewModel by viewModels()

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)

        // Foreground service notification (required API 34+)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("finman Active")
            .setContentText("Monitoring transactions")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

        startForeground(SERVICE_ID, notification, FOREGROUND_SERVICE_TYPE_SPECIAL_USE)

        // Prepare ComposeView host
        composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@OverlayForegroundService)
            setViewTreeSavedStateRegistryOwner(this@OverlayForegroundService)
        }

        WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            format = PixelFormat.TRANSLUCENT
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            width = 0
            height = 0
            gravity = Gravity.TOP or Gravity.START
        }.also { params ->
            getSystemService(WindowManager::class.java).addView(composeView!!, params)
        }
    }

    fun showOverlay(transaction: ParsedTransaction) {
        currentTransaction = transaction
        composeView?.setContent {
            var visible by remember { mutableStateOf(true) }
            if (visible) {
                Dialog(
                    onDismissRequest = { visible = false; stopSelf() },
                    properties = DialogProperties(
                        windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        windowToken = null,
                        usePlatformDefaultWidth = false
                    )
                ) {
                    FloatingInputDialog(
                        transaction = transaction,
                        onSave = { note, category ->
                            viewModel.saveTransaction(transaction, note, category)
                            visible = false
                            stopSelf()
                        },
                        onDismiss = {
                            visible = false
                            stopSelf()
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        composeView?.let { view ->
            try {
                getSystemService(WindowManager::class.java).removeView(view)
            } catch (e: IllegalArgumentException) {
                // Already removed
            }
        }
        super.onDestroy()
        savedStateRegistryController.performSave(Bundle())
    }

    companion object {
        const val CHANNEL_ID = "overlay_channel"
        const val SERVICE_ID = 1001
    }
}
```

#### 7.2 FloatingInputDialog.kt
```kotlin
@Composable
fun FloatingInputDialog(
    transaction: ParsedTransaction,
    onSave: (String?, TransactionCategory) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TransactionCategory.OTHER) }
    val categories = TransactionCategory.values()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .wrapContentHeight(),
        elevation = CardDefaults.cardElevation(8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "New Transaction",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pre-filled amount & type
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "${if (transaction.type == TransactionType.CREDIT) "+" else "-"}₹${transaction.amount}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (transaction.type == TransactionType.CREDIT) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
                Text(
                    transaction.type.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            transaction.merchant?.let { merchant ->
                Text(
                    merchant,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Note field
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category chips
            Text("Category", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = (category == cat),
                        onClick = { category = cat },
                        label = { Text(cat.name.capitalize()) },
                        selectedIcon = { Icon(Icons.Default.Check, contentDescription = "") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.end
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSave(note.takeIf { it.isNotBlank() }, category) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Save")
                }
            }
        }
    }
}
```

---

### 8. Presentation Layer — ViewModels

#### 8.1 HomeViewModel.kt
```kotlin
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
```

#### 8.2 OnboardingViewModel.kt
```kotlin
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefsRepo: AppPreferencesRepository,
    private val toggleMonitoring: ToggleAppMonitoringUseCase
) : ViewModel() {

    val onboardingComplete: Flow<Boolean> = prefsRepo.onboardingComplete        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptySet())

    val installedApps: List<AppInfo> = getMonitorableApps() // PackageManager query

    fun toggleApp(pkg: String, enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) toggleMonitoring.enable(pkg) else toggleMonitoring.disable(pkg)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingComplete(true) }
    }

    private fun getMonitorableApps(): List<AppInfo> {
        // Query PackageManager for apps that can send transaction notifications
        // Filter by known UPI/bank package prefixes or user selection
    }
}
```

---

### 9. Presentation Layer — Compose Screens

#### 9.1 HomeScreen.kt (Key Components)
```kotlin
@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val months by viewModel.availableMonths.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("finman") },
                actions = {
                    IconButton(onClick = { /* open month picker */ }) {
                        Icon(Icons.Default.CalendarMonth, "Month")
                    }
                    IconButton(onClick = { /* open settings */ }) {
                        Icon(Icons.Default.Settings, "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { /* open manual entry */ }) {
                Icon(Icons.Default.Add, "Add Manual")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // Summary Card
            SummaryCard(summary = summary)

            // Transaction List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions) { transaction ->
                    TransactionItem(
                        transaction = transaction,
                        onEdit = { /* open edit dialog */ },
                        onDelete = { viewModel.delete(transaction) }
                    )
                }
            }
        }
    }
}
```

#### 9.2 TransactionItem.kt
```kotlin
@Composable
fun TransactionItem(
    transaction: TransactionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val typeColor = if (transaction.type == TransactionType.CREDIT)
        MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxWidth()
            .padding(horizontal = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${if (transaction.type == TransactionType.CREDIT) "+" else "-"}₹${transaction.amount}",
                        style = MaterialTheme.typography.titleMedium,
                        color = typeColor,
                        fontWeight = FontWeight.Bold
                    )
                    transaction.merchant?.let { m ->
                        Text(m, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                transaction.note?.let { n ->
                    Text(n, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    transaction.category.name.capitalize(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                Instant.ofEpochMilli(transaction.timestamp)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
```

---

### 10. CSV Export — FileProvider Setup

#### 10.1 res/xml/file_paths.xml
```xml
<?xml version="1.0" encoding="utf-8"?>
<paths xmlns:android="http://schemas.android.com/apk/res/android">
    <cache-path name="export_cache" path="." />
</paths>
```

#### 10.2 Manifest Provider Entry
```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>

<!-- Required for sharing CSV on Android 11+ -->
<queries>
    <intent>
        <action android:name="android.intent.action.SEND" />
        <data android:mimeType="text/csv" />
    </intent>
    <intent>
        <action android:name="android.intent.action.VIEW" />
        <data android:mimeType="text/csv" />
    </intent>
</queries>
```

---

### 11. DI Container (Manual — No Hilt/Koin)

```kotlin
// AppContainer.kt
class AppContainer @Inject constructor(@ApplicationContext context: Context) {
    val appDatabase: AppDatabase = AppDatabase.getDatabase(context)
    val transactionDao: TransactionDao = appDatabase.transactionDao()
    val preferencesRepository: AppPreferencesRepository = AppPreferencesRepository(context)
    val transactionRepository: TransactionRepository = TransactionRepositoryImpl(transactionDao)
    val bankRegexRegistry: BankRegexRegistry = BankRegexRegistry(preferencesRepository)
    val overlayLauncher: OverlayLauncher = OverlayLauncherImpl(context)

    // Use cases
    val saveTransaction = SaveTransactionUseCase(transactionRepository)
    val getTransactions = GetTransactionsUseCase(transactionRepository)
    val getMonthlySummary = GetMonthlySummaryUseCase(transactionRepository)
    val exportTransactions = ExportTransactionsUseCase(transactionRepository, context)
    val toggleAppMonitoring = ToggleAppMonitoringUseCase(preferencesRepository)
    val deleteTransaction = DeleteTransactionUseCase(transactionRepository)
}

// Application class
class FinanceTrackerApplication : Application() {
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
```

---

### 12. Gradle Dependencies (Key)

```kotlin
// build.gradle.kts (app module)
dependencies {
    // Core
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.0")

    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.runtime:runtime-livedata")
    implementation("androidx.compose.runtime:runtime-rxjava2")

    // Room
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    kapt("androidx.room:room-compiler:$roomVersion") // or ksp

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Serialization (for regex rules JSON)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

    // Accompanist (for FlowRow, etc.)
    implementation("com.google.accompanist:accompanist-flowlayout:0.32.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
}
```

---

### 13. Testing Strategy

| Layer | Approach |
|-------|----------|
| **Parser (BankRegexRegistry)** | Unit tests with real notification fixtures per bank; parameterized test for each regex rule |
| **Room DAO** | `Room.inMemoryDatabaseBuilder` instrumented tests; verify Flow emissions on insert/update/delete |
| **ViewModels** | Fake `TransactionRepository`; test state flows with `runTest` + `Turbine` |
| **Overlay Service** | Instrumented test launching service; verify `ComposeView` content via `ComposeTestRule` |
| **Integration** | End-to-end: post test notification → verify DB insert → verify UI list update |

---

### 14. Build & Release Checklist

- [ ] Min SDK 24, Target SDK 35
- [ ] ProGuard/R8 rules for Room, DataStore, Serialization
- [ ] `exportSchema = true` + schema directory committed
- [ ] App signing config (release)
- [ ] Play Console: "No ads", "No data collection", "Offline only" declarations
- [ ] Test on: API 24, 28, 30, 33, 34, 35 (emulators + physical)
- [ ] Verify `SYSTEM_ALERT_WINDOW` permission flow on each API
- [ ] Verify `NotificationListenerService` enable flow
- [ ] CSV export opens in Sheets/Excel/Drive
- [ ] App size < 5 MB (analyze with `./gradlew app:analyzeReleaseBundle`)

---

### 15. Future Extensibility Points

| Feature | Where to Extend |
|---------|-----------------|
| **Multi-currency** | Add `currency` column to `TransactionEntity`; ISO 4217 codes |
| **Budgets** | New `BudgetEntity` + DAO; monthly limit per category |
| **Recurring detection** | Background job (WorkManager) analyzing patterns monthly |
| **Charts** | Add `com.github.PhilJay:MPAndroidChart` or Compose Chart library |
| **Backup/Restore** | Encrypted CSV/JSON export to `Documents` via `ACTION_CREATE_DOCUMENT` |
| **Widget** | `Glance` app widget showing monthly total |
| **Quick Settings Tile** | `TileService` for one-tap manual entry |

---

*End of LLD*