package com.solpetti.app.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solpetti.app.data.backup.BackupResult
import com.solpetti.app.data.datastore.AppSettings
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class BackupMessage { NONE, EXPORT_SUCCESS, EXPORT_FAILED, RESTORE_SUCCESS, RESTORE_FAILED }

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val backupMessage: BackupMessage = BackupMessage.NONE,
    val showResetConfirm: Boolean = false,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.settingsDataStore.settingsFlow.collect { settings ->
                _uiState.value = _uiState.value.copy(settings = settings)
            }
        }
    }

    fun setLanguage(lang: String) = viewModelScope.launch { container.settingsDataStore.setInterfaceLanguage(lang) }
    fun setFontScale(scale: Float) = viewModelScope.launch { container.settingsDataStore.setFontScale(scale) }
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { container.settingsDataStore.setThemeMode(mode) }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setNotificationsEnabled(enabled)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { container.notificationScheduler.scheduleFromSettings() }
        }
    }

    fun setNotificationTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            container.settingsDataStore.setNotificationTime(hour, minute)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { container.notificationScheduler.scheduleFromSettings() }
        }
    }

    fun setPronunciationEnabled(enabled: Boolean) = viewModelScope.launch { container.settingsDataStore.setPronunciationEnabled(enabled) }
    fun setSoundEffectsEnabled(enabled: Boolean) = viewModelScope.launch { container.settingsDataStore.setSoundEffectsEnabled(enabled) }
    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch { container.settingsDataStore.setVibrationEnabled(enabled) }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = container.backupManager.export(uri)
            _uiState.value = _uiState.value.copy(
                backupMessage = if (result is BackupResult.Success) BackupMessage.EXPORT_SUCCESS else BackupMessage.EXPORT_FAILED,
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = container.backupManager.import(uri)
            _uiState.value = _uiState.value.copy(
                backupMessage = if (result is BackupResult.Success) BackupMessage.RESTORE_SUCCESS else BackupMessage.RESTORE_FAILED,
            )
        }
    }

    fun dismissBackupMessage() {
        _uiState.value = _uiState.value.copy(backupMessage = BackupMessage.NONE)
    }

    fun requestReset() {
        _uiState.value = _uiState.value.copy(showResetConfirm = true)
    }

    fun dismissReset() {
        _uiState.value = _uiState.value.copy(showResetConfirm = false)
    }

    fun confirmReset() {
        viewModelScope.launch {
            container.userDataRepository.resetAllUserData()
            container.settingsDataStore.resetAll()
            _uiState.value = _uiState.value.copy(showResetConfirm = false)
        }
    }
}
