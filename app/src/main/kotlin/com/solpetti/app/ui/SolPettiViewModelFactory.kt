package com.solpetti.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.solpetti.app.di.AppContainer

/** Single hand-written ViewModelProvider.Factory used by every screen: constructs the requested
 * ViewModel class with the shared [AppContainer] (no DI framework needed for a graph this small). */
class SolPettiViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val creator = creators[modelClass]
            ?: error("No creator registered for ${modelClass.simpleName}")
        return creator(container) as T
    }

    companion object {
        private val creators: Map<Class<*>, (AppContainer) -> ViewModel> = mapOf(
            com.solpetti.app.ui.screens.home.HomeViewModel::class.java to { c -> com.solpetti.app.ui.screens.home.HomeViewModel(c) },
            com.solpetti.app.ui.screens.dictionary.DictionaryViewModel::class.java to { c -> com.solpetti.app.ui.screens.dictionary.DictionaryViewModel(c) },
            com.solpetti.app.ui.screens.worddetail.WordDetailViewModel::class.java to { c -> com.solpetti.app.ui.screens.worddetail.WordDetailViewModel(c) },
            com.solpetti.app.ui.screens.practice.PracticeViewModel::class.java to { c -> com.solpetti.app.ui.screens.practice.PracticeViewModel(c) },
            com.solpetti.app.ui.screens.saved.SavedViewModel::class.java to { c -> com.solpetti.app.ui.screens.saved.SavedViewModel(c) },
            com.solpetti.app.ui.screens.settings.SettingsViewModel::class.java to { c -> com.solpetti.app.ui.screens.settings.SettingsViewModel(c) },
            com.solpetti.app.ui.screens.onboarding.OnboardingViewModel::class.java to { c -> com.solpetti.app.ui.screens.onboarding.OnboardingViewModel(c) },
        )
    }
}
