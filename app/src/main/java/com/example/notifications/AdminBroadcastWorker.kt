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
        var sent = false
        if (prefs.adminBroadcastEnabled && prefs.adminBroadcastMessage.isNotBlank()) {
            sent = ReminderScheduler.showAdminBroadcastNotification(ctx, prefs.adminBroadcastMessage.trim()) || sent
        }
        if (prefs.broadcastHaditsEnabled) {
            sent = ReminderScheduler.showAdminBroadcastNotification(
                ctx, BroadcastMessages.haditsMessage(), "Pengingat Hadits • Kramat Inget", 9101
            ) || sent
        }
        if (prefs.broadcastAdzanEnabled) {
            sent = ReminderScheduler.showAdminBroadcastNotification(
                ctx, BroadcastMessages.adzanMessage(), "Pengingat Adzan • Kramat Inget", 9102
            ) || sent
        }
        if (prefs.broadcastSahurEnabled) {
            BroadcastMessages.sahurMessage()?.let { msg ->
                sent = ReminderScheduler.showAdminBroadcastNotification(
                    ctx, msg, "Pengingat Sahur • Kramat Inget", 9103
                ) || sent
            }
        }
        if (prefs.broadcastJatuhTempoEnabled) {
            runCatching {
                val dao = com.example.data.local.TagihKuDatabase.getInstance(ctx).dao()
                val cal = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
                }
                val start = cal.timeInMillis
                val msg = BroadcastMessages.jatuhTempoMessage(
                    dao.countBillsDueBetween(start, start + 86_400_000L),
                    dao.countBillsOverdue(start),
                    dao.countActiveBills()
                )
                sent = ReminderScheduler.showAdminBroadcastNotification(
                    ctx, msg, "Cek Pengingat • Kramat Inget", 9104
                ) || sent
            }
        }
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