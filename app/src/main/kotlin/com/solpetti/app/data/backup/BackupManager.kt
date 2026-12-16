package com.solpetti.app.data.backup

import android.content.Context
import android.net.Uri
import com.solpetti.app.data.datastore.AppSettings
import com.solpetti.app.data.datastore.SettingsDataStore
import com.solpetti.app.data.local.db.AppDatabase
import com.solpetti.app.data.local.db.entity.AchievementEntity
import com.solpetti.app.data.local.db.entity.AppStatsEntity
import com.solpetti.app.data.local.db.entity.CollectionEntity
import com.solpetti.app.data.local.db.entity.CollectionWordCrossRef
import com.solpetti.app.data.local.db.entity.FavoriteEntity
import com.solpetti.app.data.local.db.entity.SearchHistoryEntity
import com.solpetti.app.data.local.db.entity.WordProgressEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/** Everything a backup contains: user data (never the bundled dictionary, which is static and
 * re-derivable from the APK/asset) plus app settings. Versioned so a future schema change can
 * still read an older backup file, or refuse it cleanly rather than crash. */
@Serializable
data class BackupPayload(
    val backupVersion: Int = CURRENT_VERSION,
    val exportedAtMillis: Long,
    val favorites: List<FavoriteEntity> = emptyList(),
    val collections: List<CollectionEntity> = emptyList(),
    val collectionWords: List<CollectionWordCrossRef> = emptyList(),
    val history: List<SearchHistoryEntity> = emptyList(),
    val progress: List<WordProgressEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val stats: AppStatsEntity? = null,
    val settings: AppSettings? = null,
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

sealed class BackupResult {
    data object Success : BackupResult()
    data class Failure(val reason: String) : BackupResult()
}

/**
 * Exports/imports all user data (favourites, collections, history, progress, achievements,
 * stats, settings) as a single JSON file the user can save/share and later restore from -
 * entirely offline, no server round-trip. A corrupt or foreign-format file is rejected with a
 * clear [BackupResult.Failure] rather than partially applied or crashing mid-import.
 */
class BackupManager(private val context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val settingsDataStore = SettingsDataStore(context)
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    suspend fun export(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        runCatching {
            val payload = BackupPayload(
                exportedAtMillis = System.currentTimeMillis(),
                favorites = db.favoriteDao().getAllOnce(),
                collections = db.collectionDao().getAllOnce(),
                collectionWords = db.collectionDao().getAllCrossRefsOnce(),
                history = db.historyDao().getAllOnce(),
                progress = db.progressDao().getAllOnce(),
                achievements = db.achievementDao().getAllOnce(),
                stats = db.statsDao().getStats(),
                settings = settingsDataStore.settingsFlow.first(),
            )
            val text = json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult.Failure("Could not open the destination file")
            BackupResult.Success
        }.getOrElse { e -> BackupResult.Failure(e.message ?: "Unknown error") }
    }

    suspend fun import(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: return@withContext BackupResult.Failure("Could not read the backup file")
            val payload = runCatching { json.decodeFromString<BackupPayload>(text) }
                .getOrElse { return@withContext BackupResult.Failure("This file isn't a valid SolPetti backup") }
            if (payload.backupVersion > BackupPayload.CURRENT_VERSION) {
                return@withContext BackupResult.Failure("This backup was made with a newer version of SolPetti")
            }
            applyPayload(payload)
            BackupResult.Success
        }.getOrElse { e -> BackupResult.Failure(e.message ?: "Unknown error") }
    }

    private suspend fun applyPayload(payload: BackupPayload) {
        // Replace rather than merge, so restoring is deterministic and never leaves duplicate
        // rows behind from whatever was on the device before the restore.
        db.favoriteDao().clear()
        payload.favorites.forEach { db.favoriteDao().add(it) }

        db.collectionDao().clearAll()
        payload.collections.forEach { db.collectionDao().restoreCollection(it) }
        payload.collectionWords.forEach { db.collectionDao().addWordToCollection(it) }

        db.historyDao().clear()
        payload.history.forEach { db.historyDao().restoreItem(it) }

        db.progressDao().clear()
        payload.progress.forEach { db.progressDao().upsert(it) }

        db.achievementDao().clear()
        payload.achievements.forEach { db.achievementDao().upsert(it) }

        payload.stats?.let { db.statsDao().upsert(it) }

        payload.settings?.let { settings ->
            settingsDataStore.setInterfaceLanguage(settings.interfaceLanguage)
            settingsDataStore.setFontScale(settings.fontScale)
            settingsDataStore.setThemeMode(settings.themeMode)
            settingsDataStore.setNotificationsEnabled(settings.notificationsEnabled)
            settingsDataStore.setNotificationTime(settings.notificationHour, settings.notificationMinute)
            settingsDataStore.setPronunciationEnabled(settings.pronunciationEnabled)
            settingsDataStore.setSoundEffectsEnabled(settings.soundEffectsEnabled)
            settingsDataStore.setVibrationEnabled(settings.vibrationEnabled)
        }
    }
}
