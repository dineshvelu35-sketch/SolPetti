package com.solpetti.app.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solpetti.app.di.AppContainer
import kotlinx.coroutines.launch

class OnboardingViewModel(private val container: AppContainer) : ViewModel() {
    fun completeOnboarding() {
        viewModelScope.launch { container.settingsDataStore.setOnboardingCompleted(true) }
    }
}
