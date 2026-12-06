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