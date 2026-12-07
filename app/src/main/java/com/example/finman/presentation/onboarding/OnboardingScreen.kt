package com.example.finman.presentation.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * First-run screen. Two required abilities, both one tap away from the right
 * Settings page, with live status so the user can see the switch flip.
 */
@Composable
fun OnboardingScreen(
    onStart: () -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val status = rememberPermissionStatus()
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 24.dp)
    ) {
        Text(
            text = "Finman",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Two switches,\nthen you're set.",
            style = MaterialTheme.typography.headlineMedium,
            color = scheme.onBackground
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Finman reads your bank notifications and shows a one-tap confirmation sheet. " +
                "Android keeps both abilities behind Settings, so each step opens the exact page.",
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onSurfaceVariant
        )

        Spacer(Modifier.height(26.dp))

        PermissionStep(
            index = 1,
            title = "Notification access",
            body = "Lets Finman see a bank message the moment it arrives.",
            granted = status.notificationAccess,
            onClick = { context.startActivity(notificationAccessIntent(context)) }
        )

        Spacer(Modifier.height(12.dp))

        PermissionStep(
            index = 2,
            title = "Display over other apps",
            body = "Lets the amount sheet appear on top of your bank app. " +
                "If a list opens, tap Finman and allow.",
            granted = status.overlay,
            onClick = { context.startActivity(overlayIntent(context)) }
        )

        Spacer(Modifier.height(22.dp))

        Text(
            text = "${status.grantedCount} of 2 enabled",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(2) { index ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp),
                    shape = CircleShape,
                    color = if (index < status.grantedCount) scheme.primary else scheme.outline
                ) {}
            }
        }

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = onStart,
            enabled = status.allGranted,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
                disabledContainerColor = scheme.surfaceVariant,
                disabledContentColor = scheme.onSurfaceVariant
            )
        ) {
            Text(
                text = if (status.allGranted) "Start tracking" else "Enable both to continue",
                style = MaterialTheme.typography.labelLarge
            )
        }

        TextButton(
            onClick = onSkip,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Skip for now",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "Finman has no internet permission. Everything stays on this phone.",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PermissionStep(
    index: Int,
    title: String,
    body: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = if (granted) scheme.primary else scheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (granted) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = index.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.size(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }

                StatusPill(granted = granted)
            }

            if (!granted) {
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, scheme.outline)
                ) {
                    Text(
                        text = "Open settings",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(granted: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (granted) scheme.primaryContainer else scheme.surface,
        border = if (granted) null else BorderStroke(1.dp, scheme.outline)
    ) {
        Text(
            text = if (granted) "On" else "Off",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
