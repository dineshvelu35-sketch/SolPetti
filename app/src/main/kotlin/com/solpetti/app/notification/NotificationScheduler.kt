package com.solpetti.app.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.solpetti.app.data.datastore.SettingsDataStore

/**
 * Schedules the recurring word-of-day reminder as a self-rescheduling chain of unique
 * [androidx.work.OneTimeWorkRequest]s (rather than a 24h [androidx.work.PeriodicWorkRequest]),
 * so it can fire at an exact, user-editable clock time instead of only an approximate interval.
 */
class NotificationScheduler(private val context: Context) {
    companion object {
        const val UNIQUE_WORK_NAME = "solpetti_word_of_day"
    }

    /** Reads the user's configured hour/minute from DataStore and (re)schedules accordingly.
     * Safe to call repeatedly (uses REPLACE policy) - e.g. right after the user changes the
     * reminder time in Settings. */
    fun scheduleFromSettings() {
        val settings = runBlocking { SettingsDataStore(context).settingsFlow.first() }
        if (!settings.notificationsEnabled) {
            cancel()
            return
        }
        schedule(settings.notificationHour, settings.notificationMinute)
    }

    /** Called by the worker itself after it runs, to queue tomorrow's reminder at the same
     * configured time (re-reads settings in case the user changed the time meanwhile). */
    fun scheduleNext() = scheduleFromSettings()

    private fun schedule(hour: Int, minute: Int) {
        val delay = millisUntilNext(hour, minute)
        val request = OneTimeWorkRequestBuilder<WordOfDayWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    private fun millisUntilNext(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        return (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }
}
