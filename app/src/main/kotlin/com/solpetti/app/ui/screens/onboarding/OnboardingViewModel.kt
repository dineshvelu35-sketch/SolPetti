package com.solpetti.app.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import com.solpetti.app.di.AppContainer
import kotlinx.coroutines.launch

class OnboardingViewModel(private val container: AppContainer) : ViewModel() {
    /** Runs in the app scope so the write survives this ViewModel being cleared by navigation
     * (otherwise onboarding could reappear on next launch). Also arms the daily reminder, which
     * is enabled by default but was previously only scheduled after visiting Settings. */
    fun completeOnboarding(notificationsAllowed: Boolean) {
        container.appScope.launch {
            if (!notificationsAllowed) container.settingsDataStore.setNotificationsEnabled(false)
            container.settingsDataStore.setOnboardingCompleted(true)
            runCatching { container.notificationScheduler.scheduleFromSettings() }
        }
    }
}
