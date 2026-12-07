package com.example.finman.presentation.onboarding

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.finman.service.TransactionNotificationListener

/**
 * Finman needs exactly two switches. Both live behind Settings screens, so the app
 * sends the user straight to the right page instead of making them hunt for it.
 */
data class PermissionStatus(
    val notificationAccess: Boolean,
    val overlay: Boolean
) {
    val allGranted: Boolean get() = notificationAccess && overlay
    val grantedCount: Int get() = listOf(notificationAccess, overlay).count { it }
}

fun readPermissionStatus(context: Context): PermissionStatus = PermissionStatus(
    notificationAccess = NotificationManagerCompat.getEnabledListenerPackages(context)
        .contains(context.packageName),
    overlay = Settings.canDrawOverlays(context)
)

/** Re-reads the switches every time the app comes back to the foreground. */
@Composable
fun rememberPermissionStatus(): PermissionStatus {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(readPermissionStatus(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = readPermissionStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return status
}

/**
 * Listener access has no runtime dialog: Android only exposes the toggle in Settings.
 * On API 30+ we can deep-link to Finman's own entry; the plain list screen is the fallback.
 */
fun notificationAccessIntent(context: Context): Intent {
    val component = ComponentName(context, TransactionNotificationListener::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                component.flattenToString()
            )
        if (detail.resolveActivity(context.packageManager) != null) return detail
    }
    return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
}

/** "Display over other apps" — also only reachable through Settings. */
fun overlayIntent(context: Context): Intent =
    Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    )
