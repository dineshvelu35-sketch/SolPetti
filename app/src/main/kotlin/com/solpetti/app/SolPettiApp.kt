package com.solpetti.app

import android.app.Application
import com.solpetti.app.di.AppContainer
import com.solpetti.app.notification.NotificationHelper

class SolPettiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Channel creation is idempotent and cheap; doing it at process start means it exists
        // before the user ever opens Settings or receives the first reminder.
        NotificationHelper.ensureChannel(this)
    }
}
