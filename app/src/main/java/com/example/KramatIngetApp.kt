package com.example

import android.app.Application
import com.example.notifications.FcmTopicManager
import com.example.notifications.ReminderScheduler

/**
 * Ensures FirebaseApp and notification channels are initialized at process startup
 * before any Activity, FCM Service, or BroadcastReceiver executes.
 */
class KramatIngetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FcmTopicManager.ensureFirebaseInitialized(this)
        ReminderScheduler.ensureNotificationChannels(this)
    }
}
