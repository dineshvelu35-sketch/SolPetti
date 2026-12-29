package com.solpetti.app.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.solpetti.app.data.datastore.SettingsDataStore
import com.solpetti.app.data.repository.DictionaryRepository
import kotlinx.coroutines.flow.first

/**
 * Fires once a day at the user's chosen time, shows the "word of the day" notification, then
 * re-enqueues itself for the next occurrence (see [NotificationScheduler]). All failures
 * (missing permission, disabled notifications, dictionary not ready yet) are swallowed so the
 * worker always finishes successfully and the daily chain is never broken by one bad run.
 */
class WordOfDayWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching {
            val settings = SettingsDataStore(applicationContext).settingsFlow.first()
            if (!settings.notificationsEnabled) return@runCatching
            val repo = DictionaryRepository(applicationContext)
            val word = repo.getWordOfTheDay() ?: return@runCatching
            NotificationHelper.showWordOfDay(
                applicationContext, word.headword,
                word.primaryMeaning?.let { com.solpetti.app.domain.practice.MeaningText.short(it, maxLen = 80) },
            )
        }
        // Always reschedule the next day's reminder, win or lose, so a single failure doesn't
        // silently end the daily reminder chain.
        runCatching { NotificationScheduler(applicationContext).scheduleNext() }
        return Result.success()
    }
}
