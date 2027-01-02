package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.prefs.AppPrefs
import com.example.data.prefs.AppPrefsStore
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Mengirim pesan Admin dan pesan otomatis ke semua akun di perangkat ini.
 *
 * Pesan manual berkala mengikuti interval jam. Pesan otomatis (hadits,
 * adzan, sahur, cek jatuh tempo) masing-masing terkirim sekali sehari
 * pada jam yang diatur Admin, selama saklar utama "Kirim berkala
 * otomatis" hidup.
 */
class AdminBroadcastWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val prefs = AppPrefsStore.ensureLoaded(ctx)
        val kind = inputData.getString(KEY_KIND) ?: KIND_MANUAL
        if (!prefs.adminBroadcastEnabled) return Result.success()

        var sent = false
        when (kind) {
            KIND_MANUAL -> {
                if (prefs.adminBroadcastMessage.isNotBlank()) {
                    sent = ReminderScheduler.showAdminBroadcastNotification(
                        ctx, prefs.adminBroadcastMessage.trim()
                    )
                }
            }
            KIND_HADITS -> if (prefs.broadcastHaditsEnabled) {
                sent = ReminderScheduler.showAdminBroadcastNotification(
                    ctx, BroadcastMessages.haditsMessage(), "Pengingat Hadits • Kramat Inget", 9101
                )
            }
            KIND_ADZAN -> if (prefs.broadcastAdzanEnabled) {
                sent = ReminderScheduler.showAdminBroadcastNotification(
                    ctx, BroadcastMessages.adzanMessage(), "Pengingat Adzan • Kramat Inget", 9102
                )
            }
            KIND_SAHUR -> if (prefs.broadcastSahurEnabled) {
                BroadcastMessages.sahurMessage()?.let { msg ->
                    sent = ReminderScheduler.showAdminBroadcastNotification(
                        ctx, msg, "Pengingat Sahur • Kramat Inget", 9103
                    )
                }
            }
            KIND_JATUH_TEMPO -> if (prefs.broadcastJatuhTempoEnabled) {
                runCatching {
                    val dao = com.example.data.local.TagihKuDatabase.getInstance(ctx).dao()
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }
                    val start = cal.timeInMillis
                    val msg = BroadcastMessages.jatuhTempoMessage(
                        dao.countBillsDueBetween(start, start + 86_400_000L),
                        dao.countBillsOverdue(start),
                        dao.countActiveBills()
                    )
                    sent = ReminderScheduler.showAdminBroadcastNotification(
                        ctx, msg, "Cek Pengingat • Kramat Inget", 9104
                    )
                }
            }
        }
        if (sent) {
            AppPrefsStore.update(ctx) {
                it.copy(adminBroadcastLastSentAtMillis = System.currentTimeMillis())
            }
        }
        // Jadwalkan lagi untuk besok pada jam yang sama.
        if (kind != KIND_MANUAL) scheduleDaily(ctx, kind, prefs, ExistingWorkPolicy.REPLACE)
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "kramat_inget_admin_broadcast"
        private const val KEY_KIND = "broadcast_kind"
        private const val KIND_MANUAL = "manual"
        private const val KIND_HADITS = "hadits"
        private const val KIND_ADZAN = "adzan"
        private const val KIND_SAHUR = "sahur"
        private const val KIND_JATUH_TEMPO = "jatuh_tempo"
        private val AUTO_KINDS = listOf(KIND_HADITS, KIND_ADZAN, KIND_SAHUR, KIND_JATUH_TEMPO)

        private fun workName(kind: String): String =
            if (kind == KIND_MANUAL) UNIQUE_WORK_NAME else "${UNIQUE_WORK_NAME}_$kind"

        private fun enabledAndTime(kind: String, prefs: AppPrefs): Pair<Boolean, Int> = when (kind) {
            KIND_HADITS -> prefs.broadcastHaditsEnabled to prefs.broadcastHaditsTimeMinutes
            KIND_ADZAN -> prefs.broadcastAdzanEnabled to prefs.broadcastAdzanTimeMinutes
            KIND_SAHUR -> prefs.broadcastSahurEnabled to prefs.broadcastSahurTimeMinutes
            else -> prefs.broadcastJatuhTempoEnabled to prefs.broadcastJatuhTempoTimeMinutes
        }

        /** Milidetik sampai jam [timeMinutes] berikutnya menurut zona waktu HP. */
        private fun delayUntilNext(timeMinutes: Int): Long {
            val now = Calendar.getInstance()
            val target = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, timeMinutes / 60)
                set(Calendar.MINUTE, timeMinutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (target.timeInMillis <= now.timeInMillis) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis - now.timeInMillis
        }

        private fun scheduleDaily(
            context: Context,
            kind: String,
            prefs: AppPrefs,
            policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
        ) {
            val appCtx = context.applicationContext
            val (enabled, timeMinutes) = enabledAndTime(kind, prefs)
            if (!prefs.adminBroadcastEnabled || !enabled) {
                runCatching { WorkManager.getInstance(appCtx).cancelUniqueWork(workName(kind)) }
                return
            }
            val request = OneTimeWorkRequestBuilder<AdminBroadcastWorker>()
                .setInitialDelay(delayUntilNext(timeMinutes), TimeUnit.MILLISECONDS)
                .setInputData(Data.Builder().putString(KEY_KIND, kind).build())
                .addTag(workName(kind))
                .build()
            runCatching {
                WorkManager.getInstance(appCtx).enqueueUniqueWork(
                    workName(kind),
                    policy,
                    request
                )
            }
        }

        /**
         * Menyamakan semua jadwal dengan setelan terakhir. Saklar utama
         * mati berarti tidak ada kiriman otomatis sama sekali.
         */
        fun scheduleAll(context: Context, forceDailyReplace: Boolean = false) {
            val appCtx = context.applicationContext
            val prefs = AppPrefsStore.ensureLoaded(appCtx)
            if (!prefs.adminBroadcastEnabled) {
                cancel(appCtx)
                return
            }
            if (prefs.adminBroadcastMessage.isNotBlank()) {
                val hours = prefs.adminBroadcastIntervalHours.coerceIn(1L, 24L)
                val request = PeriodicWorkRequestBuilder<AdminBroadcastWorker>(hours, TimeUnit.HOURS)
                    .setInputData(Data.Builder().putString(KEY_KIND, KIND_MANUAL).build())
                    .addTag(UNIQUE_WORK_NAME)
                    .build()
                runCatching {
                    WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
                        UNIQUE_WORK_NAME,
                        ExistingPeriodicWorkPolicy.UPDATE,
                        request
                    )
                }
            } else {
                runCatching { WorkManager.getInstance(appCtx).cancelUniqueWork(UNIQUE_WORK_NAME) }
            }
            AUTO_KINDS.forEach {
                scheduleDaily(
                    appCtx, it, prefs,
                    if (forceDailyReplace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
                )
            }
        }

        /** Kompatibilitas pemanggil lama: jadwalkan ulang semuanya. */
        fun schedule(context: Context, intervalHours: Long) {
            scheduleAll(context)
        }

        fun cancel(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                val wm = WorkManager.getInstance(appCtx)
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                AUTO_KINDS.forEach { wm.cancelUniqueWork(workName(it)) }
            }
        }

        /** Kirim sekali sekarang (manual oleh Admin) tanpa mengubah jadwal. */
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
