package com.solpetti.app.di

import android.content.Context
import com.solpetti.app.data.backup.BackupManager
import com.solpetti.app.data.datastore.SettingsDataStore
import com.solpetti.app.data.repository.DictionaryRepository
import com.solpetti.app.data.repository.UserDataRepository
import com.solpetti.app.notification.NotificationScheduler
import com.solpetti.app.tts.TtsManager

/**
 * Deliberately simple, hand-written dependency container instead of a DI framework
 * (Hilt/Koin) - this app's dependency graph is small and flat, so a manual container keeps
 * the dependency count and build time down per the "minimise dependencies" goal.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(appContext) }
    val dictionaryRepository: DictionaryRepository by lazy { DictionaryRepository(appContext) }
    val userDataRepository: UserDataRepository by lazy { UserDataRepository(appContext) }
    val ttsManager: TtsManager by lazy { TtsManager(appContext) }
    val notificationScheduler: NotificationScheduler by lazy { NotificationScheduler(appContext) }
    val backupManager: BackupManager by lazy { BackupManager(appContext) }

    /** Process-wide scope for writes that must outlive a screen (e.g. finishing onboarding while
     * its ViewModel is being cleared by navigation). */
    val appScope: kotlinx.coroutines.CoroutineScope =
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
}
