package com.solpetti.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-arms the daily word-of-day reminder after a device reboot or an app update, both of which
 * can otherwise silently drop previously-scheduled work on some OEM Android builds.
 * Registered in the manifest for BOOT_COMPLETED and MY_PACKAGE_REPLACED.
 */
class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON",
            -> runCatching { NotificationScheduler(context.applicationContext).scheduleFromSettings() }
        }
    }
}
