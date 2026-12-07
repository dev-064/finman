package com.example.finman.presentation.overlay

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.example.finman.FinmanApplication
import com.example.finman.data.model.ParsedTransaction
import com.example.finman.data.model.TransactionType
import com.example.finman.presentation.theme.FinmanTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class OverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val transaction = ParsedTransaction(
            amount = intent.getDoubleExtra(EXTRA_AMOUNT, 0.0),
            type = TransactionType.valueOf(intent.getStringExtra(EXTRA_TYPE) ?: TransactionType.DEBIT.name),
            merchant = intent.getStringExtra(EXTRA_MERCHANT),
            sourcePackage = intent.getStringExtra(EXTRA_PACKAGE) ?: "",
            rawText = intent.getStringExtra(EXTRA_RAWTEXT) ?: "",
            timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, System.currentTimeMillis())
        )

        val container = (application as FinmanApplication).container

        Log.i(
            TAG,
            "shown amount=${transaction.amount} type=${transaction.type} " +
                "merchant=${transaction.merchant} raw=${transaction.rawText.take(MAX_LOG_TEXT)}"
        )

        setContent {
            FinmanTheme {
                var visible by remember { mutableStateOf(false) }
                var saving by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) { visible = true }
                LaunchedEffect(visible) {
                    if (!visible) {
                        delay(EXIT_MILLIS)
                        finish()
                    }
                }

                fun close() {
                    if (!saving) visible = false
                }

                val scrimInteraction = remember { MutableInteractionSource() }
                val sheetInteraction = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = scrimInteraction,
                            indication = null,
                            onClick = {
                                Log.i(TAG, "dismissed amount=${transaction.amount}")
                                close()
                            }
                        )
                ) {
                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn(tween(160)) + slideInVertically(tween(240)) { it },
                        exit = fadeOut(tween(120)) + slideOutVertically(tween(180)) { it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        Box(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .imePadding()
                                // Swallows taps so the scrim only closes on the area behind the sheet.
                                .clickable(
                                    interactionSource = sheetInteraction,
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            FloatingInputDialog(
                                transaction = transaction,
                                onSave = { note, category ->
                                    if (!saving) {
                                        saving = true
                                        lifecycleScope.launch {
                                            try {
                                                val entity = transaction.toEntity(note, category)
                                                val id = container.saveTransaction(entity)
                                                Log.i(
                                                    TAG,
                                                    "saved id=$id amount=${entity.amount} category=${entity.category}"
                                                )
                                            } catch (t: Throwable) {
                                                Log.e(TAG, "save failed at=${t.javaClass.simpleName}", t)
                                            } finally {
                                                saving = false
                                                visible = false
                                            }
                                        }
                                    }
                                },
                                onDismiss = {
                                    Log.i(TAG, "dismissed amount=${transaction.amount}")
                                    close()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "FinmanOverlay"
        private const val MAX_LOG_TEXT = 200
        private const val EXIT_MILLIS = 190L

        const val EXTRA_AMOUNT = "extra_amount"
        const val EXTRA_TYPE = "extra_type"
        const val EXTRA_MERCHANT = "extra_merchant"
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_RAWTEXT = "extra_rawtext"
        const val EXTRA_TIMESTAMP = "extra_timestamp"
    }
}
