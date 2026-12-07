package com.example.finman.service

import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.finman.FinmanApplication
import com.example.finman.domain.parser.BankRegexRegistry
import com.example.finman.presentation.overlay.OverlayLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TransactionNotificationListener : NotificationListenerService() {

    private lateinit var parser: BankRegexRegistry
    private lateinit var overlayLauncher: OverlayLauncher
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        val container = (application as FinmanApplication).container
        parser = container.bankRegexRegistry
        overlayLauncher = container.overlayLauncher
        Log.i(TAG, "listener created")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        Log.d(TAG, "posted pkg=${sbn.packageName} key=${sbn.key}")
        scope.launch {
            try {
                val parsed = parser.parse(sbn)
                if (parsed == null) {
                    Log.d(TAG, "drop pkg=${sbn.packageName} reason=parse_returned_null")
                    return@launch
                }
                Log.i(
                    TAG,
                    "overlay request amount=${parsed.amount} type=${parsed.type} " +
                        "merchant=${parsed.merchant} pkg=${parsed.sourcePackage}"
                )
                Handler(Looper.getMainLooper()).post {
                    overlayLauncher.showOverlay(parsed)
                }
            } catch (t: Throwable) {
                // Coroutine scope swallows exceptions otherwise; log the stack so logcat shows why.
                Log.e(TAG, "failed pkg=${sbn.packageName} at=${t.javaClass.simpleName}", t)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        Log.d(TAG, "removed pkg=${sbn.packageName} key=${sbn.key}")
    }

    companion object {
        private const val TAG = "FinmanNotify"
    }
}
