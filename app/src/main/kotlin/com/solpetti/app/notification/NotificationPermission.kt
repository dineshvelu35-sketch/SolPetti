package com.solpetti.app.notification

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** POST_NOTIFICATIONS is a runtime permission only on Android 13 (API 33) and newer. */
object NotificationPermission {
    fun isGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun needsRequest(context: Context): Boolean = !isGranted(context)
}
