package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.prefs.AppPrefsStore
import java.util.concurrent.TimeUnit

/**
 * Mengirim "Pesan Admin" secara berkala (mis. tiap 3 jam) ke semua akun
 * di perangkat ini, sesuai setelan yang diisi Admin.
 */
class AdminBroadcastWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val prefs = AppPrefsStore.ensureLoaded(ctx)
        if (!prefs.adminBroadcastEnabled) return Result.success()
        val message = prefs.adminBroadcastMessage.trim()
        if (message.isEmpty()) return Result.success()

        val sent = ReminderScheduler.showAdminBroadcastNotification(ctx, message)
        if (sent) {
            AppPrefsStore.update(ctx) {
                it.copy(adminBroadcastLastSentAtMillis = System.currentTimeMillis())
            }
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "kramat_inget_admin_broadcast"

        /** Menjadwalkan (atau memperbarui) pesan berkala tiap [intervalHours] jam. */
        fun schedule(context: Context, intervalHours: Long) {
            val appCtx = context.applicationContext
            val hours = intervalHours.coerceIn(1L, 24L)
            val request = PeriodicWorkRequestBuilder<AdminBroadcastWorker>(hours, TimeUnit.HOURS)
                .addTag(UNIQUE_WORK_NAME)
                .build()
            runCatching {
                WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
            }
        }

        fun cancel(context: Context) {
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .cancelUniqueWork(UNIQUE_WORK_NAME)
            }
        }

        /** Kirim sekali sekarang (manual oleh Admin) tanpa mengubah jadwal berkala. */
        fun sendNow(context: Context, message: String): Boolean {
            val appCtx = context.applicationContext
            val ok = ReminderScheduler.showAdminBroadcastNotification(appCtx, message)
            if (ok) {
                AppPrefsStore.update(appCtx) {
                    it.copy(adminBroadcastLastSentAtMillis = System.currentTimeMillis())
                }
            }
            return ok
        }
    }
}