package com.solpetti.app.ui.screens.settings

import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solpetti.app.R
import com.solpetti.app.di.AppContainer
import com.solpetti.app.ui.SolPettiViewModelFactory
import com.solpetti.app.ui.components.SolPettiCard
import com.solpetti.app.ui.theme.AppThemeMode
import com.solpetti.app.ui.theme.SolPetti

@Composable
fun SettingsScreen(container: AppContainer, onOpenAbout: () -> Unit) {
    val viewModel: SettingsViewModel = viewModel(factory = SolPettiViewModelFactory(container))
    val state by viewModel.uiState.collectAsState()
    val settings = state.settings
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { viewModel.exportBackup(it) }
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setNotificationsEnabled(granted)
        if (!granted) {
            android.widget.Toast.makeText(context, context.getString(R.string.settings_notification_permission_denied), android.widget.Toast.LENGTH_LONG).show()
        }
    }
    val onNotificationsToggle: (Boolean) -> Unit = { enable ->
        if (enable && com.solpetti.app.notification.NotificationPermission.needsRequest(context)) {
            notifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setNotificationsEnabled(enable)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importBackup(it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SolPetti.colors.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
        }

        item {
            SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                var langMenuOpen by remember { mutableStateOf(false) }
                SettingsRow(stringResource(R.string.settings_language)) {
                    Column {
                        TextButton(onClick = { langMenuOpen = true }) {
                            Text(if (settings.interfaceLanguage == "ta") "தமிழ்" else "English", color = SolPetti.colors.primaryVariant)
                        }
                        DropdownMenu(expanded = langMenuOpen, onDismissRequest = { langMenuOpen = false }) {
                            DropdownMenuItem(text = { Text("English") }, onClick = { viewModel.setLanguage("en"); langMenuOpen = false })
                            DropdownMenuItem(text = { Text("தமிழ்") }, onClick = { viewModel.setLanguage("ta"); langMenuOpen = false })
                        }
                    }
                }

                SettingsRow(stringResource(R.string.settings_font_size)) {}
                Slider(
                    value = settings.fontScale,
                    onValueChange = { viewModel.setFontScale(it) },
                    valueRange = 0.85f..1.4f,
                    steps = 4,
                )
            }
        }

        item {
            SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SolPetti.colors.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeOption(stringResource(R.string.settings_theme_light), settings.themeMode == AppThemeMode.LIGHT) { viewModel.setThemeMode(AppThemeMode.LIGHT) }
                    ThemeOption(stringResource(R.string.settings_theme_dark), settings.themeMode == AppThemeMode.DARK) { viewModel.setThemeMode(AppThemeMode.DARK) }
                    ThemeOption(stringResource(R.string.settings_theme_system), settings.themeMode == AppThemeMode.SYSTEM) { viewModel.setThemeMode(AppThemeMode.SYSTEM) }
                }
            }
        }

        item {
            SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                SettingsSwitchRow(stringResource(R.string.settings_notifications), settings.notificationsEnabled && com.solpetti.app.notification.NotificationPermission.isGranted(context), onNotificationsToggle)
                if (settings.notificationsEnabled) {
                    SettingsRow(stringResource(R.string.settings_notification_time)) {
                        TextButton(onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute -> viewModel.setNotificationTime(hour, minute) },
                                settings.notificationHour,
                                settings.notificationMinute,
                                false,
                            ).show()
                        }) {
                            Text(String.format("%02d:%02d", settings.notificationHour, settings.notificationMinute))
                        }
                    }
                }
                SettingsSwitchRow(stringResource(R.string.settings_pronunciation), settings.pronunciationEnabled, viewModel::setPronunciationEnabled)
                SettingsSwitchRow(stringResource(R.string.settings_sound), settings.soundEffectsEnabled, viewModel::setSoundEffectsEnabled)
                SettingsSwitchRow(stringResource(R.string.settings_vibration), settings.vibrationEnabled, viewModel::setVibrationEnabled)
            }
        }

        item {
            SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { exportLauncher.launch("solpetti_backup.json") }) { Text(stringResource(R.string.settings_backup)) }
                TextButton(onClick = { importLauncher.launch(arrayOf("application/json")) }) { Text(stringResource(R.string.settings_restore)) }
                TextButton(onClick = { viewModel.requestReset() }) { Text(stringResource(R.string.settings_reset)) }
            }
        }

        item {
            SolPettiCard(modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onOpenAbout) { Text(stringResource(R.string.settings_about)) }
            }
        }

        state.backupMessage.takeIf { it != BackupMessage.NONE }?.let { message ->
            item {
                val text = when (message) {
                    BackupMessage.EXPORT_SUCCESS -> stringResource(R.string.settings_backup_success)
                    BackupMessage.EXPORT_FAILED -> stringResource(R.string.settings_backup_failed)
                    BackupMessage.RESTORE_SUCCESS -> stringResource(R.string.settings_restore_success)
                    BackupMessage.RESTORE_FAILED -> stringResource(R.string.settings_restore_failed)
                    BackupMessage.NONE -> ""
                }
                Text(text, color = SolPetti.colors.textSecondary)
                androidx.compose.runtime.LaunchedEffect(message) {
                    kotlinx.coroutines.delay(3000)
                    viewModel.dismissBackupMessage()
                }
            }
        }
    }

    if (state.showResetConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::dismissReset,
            confirmButton = { TextButton(onClick = viewModel::confirmReset) { Text(stringResource(R.string.action_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissReset) { Text(stringResource(R.string.action_cancel)) } },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
        )
    }
}

@Composable
private fun SettingsRow(label: String, trailing: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = SolPetti.colors.textPrimary, style = MaterialTheme.typography.bodyLarge)
        trailing()
    }
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    SettingsRow(label) {
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThemeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}
