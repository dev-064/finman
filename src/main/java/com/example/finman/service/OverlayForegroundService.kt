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