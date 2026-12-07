package com.example.finman.presentation.overlay

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.finman.data.model.ParsedTransaction

interface OverlayLauncher {
    fun showOverlay(transaction: ParsedTransaction)
}

class OverlayLauncherImpl(private val context: Context) : OverlayLauncher {
    override fun showOverlay(transaction: ParsedTransaction) {
        val intent = Intent(context, OverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(OverlayActivity.EXTRA_AMOUNT, transaction.amount)
            putExtra(OverlayActivity.EXTRA_TYPE, transaction.type.name)
            putExtra(OverlayActivity.EXTRA_MERCHANT, transaction.merchant)
            putExtra(OverlayActivity.EXTRA_PACKAGE, transaction.sourcePackage)
            putExtra(OverlayActivity.EXTRA_RAWTEXT, transaction.rawText)
            putExtra(OverlayActivity.EXTRA_TIMESTAMP, transaction.timestamp)
        }
        try {
            context.startActivity(intent)
            Log.i(TAG, "startActivity ok amount=${transaction.amount} type=${transaction.type}")
        } catch (t: Throwable) {
            // Android 10+ blocks background activity starts without SYSTEM_ALERT_WINDOW
            // (adb shell appops set <pkg> SYSTEM_ALERT_WINDOW allow).
            Log.e(TAG, "startActivity failed amount=${transaction.amount} type=${t.javaClass.simpleName}", t)
        }
    }

    companion object {
        private const val TAG = "FinmanOverlay"
    }
}
