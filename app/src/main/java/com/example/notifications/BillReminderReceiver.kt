package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.local.TagihKuDatabase
import com.example.data.model.AccountRole
import com.example.data.model.BillStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BillReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                ReminderScheduler.ensureNotificationChannels(context)
                val pendingResult = goAsync()
                val appCtx = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = OfflineTagihKuRepository(TagihKuDatabase.getInstance(appCtx).dao())
                        val activeAccount = repo.getActiveAccountDomainOnce()
                        if (activeAccount != null) {
                            val isAdmin = activeAccount.role == AccountRole.ADMIN
                            val accountName = activeAccount.displayName.trim()
                            val allBills = repo.getAllBillsDomainOnce()
                            val myBills = allBills.filter {
                                it.createdBy.trim().equals(accountName, ignoreCase = true)
                            }
                            ReminderScheduler.syncUpcomingBillAlarms(appCtx, myBills)
                            ReminderScheduler.syncAdminAdvanceBillAlarms(appCtx, allBills, isAdmin)
                            if (com.example.data.prefs.AppPrefsStore.isRembugReminderOptInMigrated(appCtx)) {
                                val allRembugs = repo.getAllRembugDomainOnce()
                                val scopedRembugs = if (isAdmin || activeAccount.rembugFilter.isBlank()) {
                                    allRembugs
                                } else {
                                    allRembugs.filter {
                                        com.example.data.model.matchesRembugFilter(it.name, activeAccount.rembugFilter)
                                    }
                                }
                                ReminderScheduler.syncRembugAlarms(appCtx, scopedRembugs)
                            }
                            val myPending = myBills.count { it.effectiveStatus() != BillStatus.PAID }
                            val myOverdue = myBills.count { it.effectiveStatus() == BillStatus.OVERDUE }
                            ReminderScheduler.scheduleDailySummary(
                                context = appCtx,
                                enabled = activeAccount.dailySummaryEnabled,
                                hour = activeAccount.reminderHour,
                                minute = activeAccount.reminderMinute,
                                pendingCount = myPending,
                                overdueCount = myOverdue
                            )
                            ReminderScheduler.scheduleNextBackgroundSync(appCtx, delayMinutes = 2L)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
                return
            }
            ReminderScheduler.ACTION_MARK_DONE -> {
                val notifId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIF_ID, -1)
                val billId = intent.getStringExtra(ReminderScheduler.EXTRA_BILL_ID)
                if (notifId != -1) {
                    NotificationManagerCompat.from(context).cancel(notifId)
                }
                if (!billId.isNullOrBlank()) {
                    ReminderScheduler.cancelBillReminder(context, billId)
                    val pendingResult = goAsync()
                    val appCtx = context.applicationContext
                    CoroutineScope(Dispatchers.IO).launch {
                        runCatching {
                            TagihKuDatabase.getInstance(appCtx).dao()
                                .markBillPaid(billId, System.currentTimeMillis())
                            com.example.widget.KramatWidgetUpdater.requestUpdate(appCtx)
                        }
                        pendingResult.finish()
                    }
                }
                return
            }
            ReminderScheduler.ACTION_SNOOZE -> {
                val notifId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIF_ID, -1)
                if (notifId != -1) {
                    NotificationManagerCompat.from(context).cancel(notifId)
                }
                val prefs = NotificationPrefsStore.ensureLoaded(context)
                val billId = intent.getStringExtra(ReminderScheduler.EXTRA_BILL_ID)
                val phone = intent.getStringExtra(ReminderScheduler.EXTRA_PHONE).orEmpty()
                val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: ReminderScheduler.TYPE_BILL
                val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Pengingat Kramat Inget"
                val message = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE)
                    ?: "Pengingat ditunda dari Aplikasi Kramat Inget."
                ReminderScheduler.scheduleSnoozeReminder(
                    context = context,
                    billId = billId,
                    type = type,
                    title = title,
                    message = message,
                    delayMinutes = prefs.snoozeMinutes,
                    phone = phone
                )
                return
            }
        }

        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: ReminderScheduler.TYPE_BILL
        val billId = intent.getStringExtra(ReminderScheduler.EXTRA_BILL_ID)
        val rembugId = intent.getStringExtra(ReminderScheduler.EXTRA_REMBUG_ID)
        val phone = intent.getStringExtra(ReminderScheduler.EXTRA_PHONE).orEmpty()
        val isPreReminder = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_PRE_REMINDER, false)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Pengingat Kramat Inget"
        val message = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE)
            ?: "Periksa Aplikasi Kramat Inget untuk jadwal tagihan & kunjungan terbaru."

        val channelId = when (type) {
            ReminderScheduler.TYPE_SUMMARY -> ReminderScheduler.CHANNEL_SUMMARY_ID
            ReminderScheduler.TYPE_REMBUG -> ReminderScheduler.CHANNEL_REMBUG_ID
            ReminderScheduler.TYPE_ADMIN_ADVANCE -> ReminderScheduler.CHANNEL_ADMIN_ADVANCE_ID
            ReminderScheduler.TYPE_ADMIN_INCOMING -> ReminderScheduler.CHANNEL_ADMIN_INCOMING_ID
            ReminderScheduler.TYPE_CHAT -> ReminderScheduler.CHANNEL_CHAT_ID
            else -> ReminderScheduler.CHANNEL_BILLS_ID
        }
        val notifId = when {
            type == ReminderScheduler.TYPE_ADMIN_ADVANCE -> ("adv30_${billId ?: title}").hashCode() and 0x7FFFFFFF
            type == ReminderScheduler.TYPE_REMBUG && isPreReminder -> ("pre15_rmb_${rembugId ?: title}").hashCode() and 0x7FFFFFFF
            type == ReminderScheduler.TYPE_REMBUG -> ("rmb_${rembugId ?: title}").hashCode() and 0x7FFFFFFF
            isPreReminder -> ("pre15_${billId ?: "$type:$title"}").hashCode() and 0x7FFFFFFF
            else -> (billId ?: "$type:$title").hashCode() and 0x7FFFFFFF
        }

        ReminderScheduler.showNotification(
            context = context,
            notificationId = notifId,
            channelId = channelId,
            title = title,
            message = message,
            openBillId = billId,
            type = type,
            phone = phone
        )

        if (type == ReminderScheduler.TYPE_REMBUG && !isPreReminder && !rembugId.isNullOrBlank()) {
            val pendingResult = goAsync()
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = OfflineTagihKuRepository(TagihKuDatabase.getInstance(appCtx).dao())
                    val rembug = repo.getRembugDomainById(rembugId)
                    if (rembug != null && rembug.reminderEnabled) {
                        ReminderScheduler.scheduleRembugReminder(appCtx, rembug)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
