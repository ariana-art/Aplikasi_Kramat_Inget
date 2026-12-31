package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.example.data.prefs.AppPrefsStore
import java.util.concurrent.TimeUnit

/**
 * Battery-friendly, network-constrained, Doze-resilient background sync worker
 * backed by Jetpack WorkManager.
 *
 * Replaces frequent AlarmManager wake-locks with OS-scheduled work that only
 * runs when network connectivity is available.
 */
class BackgroundSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val outcome = BackgroundSyncRunner.runSync(applicationContext)
        return when {
            outcome.shouldRetry && runAttemptCount < MAX_RETRY_ATTEMPTS -> Result.retry()
            else -> Result.success()
        }
    }

    companion object {
        private const val TAG = "BackgroundSyncWorker"
        const val UNIQUE_PERIODIC_WORK_NAME = "kramat_inget_periodic_bg_sync"
        const val UNIQUE_IMMEDIATE_WORK_NAME = "kramat_inget_immediate_bg_sync"
        const val MIN_PERIODIC_INTERVAL_MINUTES = PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS / 60_000L
        private const val MAX_RETRY_ATTEMPTS = 5

        private fun networkConstraints(): Constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun schedulePeriodicSync(context: Context, intervalMinutes: Long? = null) {
            val appCtx = context.applicationContext
            val chosenMinutes = (intervalMinutes ?: AppPrefsStore.ensureLoaded(appCtx).bgSyncIntervalMinutes)
                .coerceIn(15L, 120L)
            val request = PeriodicWorkRequestBuilder<BackgroundSyncWorker>(
                chosenMinutes,
                TimeUnit.MINUTES
            )
                .setConstraints(networkConstraints())
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .addTag(UNIQUE_PERIODIC_WORK_NAME)
                .build()

            runCatching {
                WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
            }.onFailure {
                Log.w(TAG, "Failed to enqueue periodic WorkManager sync", it)
            }
        }

        fun enqueueImmediateSync(context: Context, initialDelayMinutes: Long = 0L) {
            val appCtx = context.applicationContext
            val builder = OneTimeWorkRequestBuilder<BackgroundSyncWorker>()
                .setConstraints(networkConstraints())
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    30_000L,
                    TimeUnit.MILLISECONDS
                )
                .addTag(UNIQUE_IMMEDIATE_WORK_NAME)

            if (initialDelayMinutes > 0L) {
                builder.setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            }

            runCatching {
                // APPEND_OR_REPLACE: input baru saat sinkronisasi sedang berjalan
                // tidak membatalkan proses yang ada, melainkan mengantre satu
                // putaran lagi setelahnya agar data terbaru ikut terkirim.
                // Constraint jaringan membuat WorkManager menunggu sendiri
                // sampai sinyal kembali, walau aplikasi ditutup.
                WorkManager.getInstance(appCtx).enqueueUniqueWork(
                    UNIQUE_IMMEDIATE_WORK_NAME,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    builder.build()
                )
            }.onFailure {
                Log.w(TAG, "Failed to enqueue immediate WorkManager sync", it)
            }
        }

        fun cancelAllSyncWork(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                val wm = WorkManager.getInstance(appCtx)
                wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
                wm.cancelUniqueWork(UNIQUE_IMMEDIATE_WORK_NAME)
            }.onFailure {
                Log.w(TAG, "Failed to cancel WorkManager sync", it)
            }
        }
    }
}
