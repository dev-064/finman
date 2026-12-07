package com.example.finman.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finman.data.local.datastore.AppPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

data class AppInfo(val packageName: String, val label: String)

class OnboardingViewModel(
    private val prefsRepo: AppPreferencesRepository
) : ViewModel() {

    val onboardingComplete: Flow<Boolean> = prefsRepo.onboardingComplete

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingComplete(true) }
    }
}
