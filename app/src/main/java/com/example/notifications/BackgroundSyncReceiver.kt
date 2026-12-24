package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Legacy broadcast entry point preserved for compatibility with existing triggers.
 * Delegates all background sync work to [BackgroundSyncWorker] (Jetpack WorkManager)
 * so execution respects network constraints, Doze mode, and battery optimization
 * without holding manual WakeLocks.
 */
class BackgroundSyncReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        // Ensure any leftover legacy AlarmManager schedule is cleared and handed over to WorkManager
        ReminderScheduler.cancelLegacyBackgroundSyncAlarm(appCtx)
        BackgroundSyncWorker.enqueueImmediateSync(appCtx)
        BackgroundSyncWorker.schedulePeriodicSync(appCtx)
    }

    companion object {
        fun triggerImmediateCheck(context: Context) {
            BackgroundSyncWorker.enqueueImmediateSync(context.applicationContext)
        }
    }
}
