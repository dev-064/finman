package com.example.finman.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.finman.di.AppContainer
import com.example.finman.FinmanApplication
import com.example.finman.presentation.home.HomeScreen
import com.example.finman.presentation.onboarding.OnboardingScreen
import com.example.finman.presentation.theme.FinmanTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as FinmanApplication).container

        setContent {
            FinmanTheme {
                // null while DataStore is read, so an existing user never sees a flash of onboarding.
                var onboardingDone by remember { mutableStateOf<Boolean?>(null) }

                LaunchedEffect(Unit) {
                    onboardingDone = container.preferencesRepository.onboardingComplete.first()
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (onboardingDone) {
                        null -> Unit
                        false -> OnboardingScreen(
                            onStart = { finishOnboarding(container) { onboardingDone = true } },
                            onSkip = { finishOnboarding(container) { onboardingDone = true } }
                        )
                        true -> HomeScreen(container)
                    }
                }
            }
        }
    }

    /** The flag only gates this screen; permissions themselves are re-checked on every launch. */
    private fun finishOnboarding(container: AppContainer, onDone: () -> Unit) {
        onDone()
        lifecycleScope.launch {
            container.preferencesRepository.setOnboardingComplete(true)
        }
    }
}
