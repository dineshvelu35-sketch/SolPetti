package com.solpetti.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.solpetti.app.MainActivity
import com.solpetti.app.R

object NotificationHelper {
    const val CHANNEL_ID = "word_of_day"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.home_word_of_day),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Daily word of the day reminder"
        }
        manager.createNotificationChannel(channel)
    }

    /** Returns false (and shows nothing) if the app has no POST_NOTIFICATIONS permission on
     * API 33+, or if notifications are otherwise disabled - never throws a SecurityException. */
    fun showWordOfDay(context: Context, headword: String, meaning: String?): Boolean {
        ensureChannel(context)
        val notificationManagerCompat = NotificationManagerCompat.from(context)
        if (!notificationManagerCompat.areNotificationsEnabled()) return false

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_WORD_OF_DAY, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(headword)
            .setContentText(meaning?.take(120) ?: context.getString(R.string.home_word_of_day))
            .setStyle(NotificationCompat.BigTextStyle().bigText(meaning ?: ""))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        return runCatching {
            notificationManagerCompat.notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }
}
