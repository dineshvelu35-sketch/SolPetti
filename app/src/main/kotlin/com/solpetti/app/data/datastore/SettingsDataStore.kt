package com.solpetti.app.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.solpetti.app.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.dataStore by preferencesDataStore(name = "solpetti_settings")

@Serializable
data class AppSettings(
    val interfaceLanguage: String = "en",
    val fontScale: Float = 1.0f,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val notificationHour: Int = 7,
    val notificationMinute: Int = 0,
    val pronunciationEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
)

/**
 * Thin wrapper over Jetpack DataStore (Preferences). All reads are exposed as a single [Flow]
 * of [AppSettings] so the UI layer never has to juggle a dozen individual flows, and a read
 * failure (e.g. a corrupt preferences file) degrades to in-memory defaults instead of crashing.
 */
class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("interface_language")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_HOUR = intPreferencesKey("notification_hour")
        val NOTIFICATION_MINUTE = intPreferencesKey("notification_minute")
        val PRONUNCIATION_ENABLED = booleanPreferencesKey("pronunciation_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            AppSettings(
                interfaceLanguage = prefs[Keys.LANGUAGE] ?: "en",
                fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
                themeMode = runCatching {
                    AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name)
                }.getOrDefault(AppThemeMode.SYSTEM),
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                notificationHour = prefs[Keys.NOTIFICATION_HOUR] ?: 7,
                notificationMinute = prefs[Keys.NOTIFICATION_MINUTE] ?: 0,
                pronunciationEnabled = prefs[Keys.PRONUNCIATION_ENABLED] ?: true,
                soundEffectsEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            )
        }

    suspend fun setInterfaceLanguage(lang: String) = context.dataStore.edit { it[Keys.LANGUAGE] = lang }
    suspend fun setFontScale(scale: Float) = context.dataStore.edit { it[Keys.FONT_SCALE] = scale }
    suspend fun setThemeMode(mode: AppThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setNotificationsEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }

    suspend fun setNotificationTime(hour: Int, minute: Int) = context.dataStore.edit {
        it[Keys.NOTIFICATION_HOUR] = hour
        it[Keys.NOTIFICATION_MINUTE] = minute
    }

    suspend fun setPronunciationEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.PRONUNCIATION_ENABLED] = enabled }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }

    suspend fun setVibrationEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }

    suspend fun setOnboardingCompleted(completed: Boolean) =
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }

    suspend fun resetAll() = context.dataStore.edit { it.clear() }
}
