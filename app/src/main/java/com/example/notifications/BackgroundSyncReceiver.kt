package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.local.TagihKuDatabase
import com.example.data.model.AccountRole
import com.example.data.model.BillStatus
import com.example.data.prefs.AppPrefsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Periodically wakes up via AlarmManager (setAndAllowWhileIdle) while the app is closed
 * to pull live DATA JADWAL & DATA CHAT updates for the currently signed-in account,
 * fire per-account notifications, and keep local scheduled alarms up to date.
 */
class BackgroundSyncReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            var shouldReschedule = true
            try {
                ReminderScheduler.ensureNotificationChannels(appCtx)
                AppPrefsStore.ensureLoaded(appCtx)
                NotificationPrefsStore.ensureLoaded(appCtx)

                val dao = TagihKuDatabase.getInstance(appCtx).dao()
                val repo = OfflineTagihKuRepository(dao)
                val activeAccount = repo.getActiveAccountDomainOnce()
                if (activeAccount == null) {
                    shouldReschedule = false
                    ReminderScheduler.cancelBackgroundSync(appCtx)
                    return@launch
                }

                val isAdmin = activeAccount.role == AccountRole.ADMIN
                val accountName = activeAccount.displayName.trim()

                // 1. Sync DATA JADWAL (best-effort online pull)
                val jadwalResult = repo.syncJadwalOnly(fallbackPetugas = accountName)
                val allBills = repo.getAllBillsDomainOnce()

                // Admin-only incoming Tagihan/Kunjungan notification
                if (isAdmin && jadwalResult.isSuccess) {
                    val initialized = AppPrefsStore.isAdminSeenBillsInitialized(appCtx)
                    val currentIds = allBills.map { it.id }.toSet()
                    if (!initialized) {
                        AppPrefsStore.saveAdminSeenBillIds(appCtx, currentIds)
                    } else {
                        val seenIds = AppPrefsStore.getAdminSeenBillIds(appCtx)
                        val newlyArrived = allBills.filter { bill ->
                            bill.id !in seenIds &&
                                !bill.syncPending &&
                                bill.parsedStatus != BillStatus.PAID &&
                                !bill.createdBy.trim().equals(accountName, ignoreCase = true)
                        }
                        if (newlyArrived.isNotEmpty()) {
                            ReminderScheduler.showAdminIncomingDataNotification(appCtx, newlyArrived)
                        }
                        AppPrefsStore.saveAdminSeenBillIds(appCtx, seenIds + currentIds)
                    }
                }

                // 2. Keep scheduled alarms strictly per account (Admin additionally gets 30-min advance alarms)
                val myBills = allBills.filter {
                    it.createdBy.trim().equals(accountName, ignoreCase = true)
                }
                ReminderScheduler.syncUpcomingBillAlarms(appCtx, myBills)
                ReminderScheduler.syncAdminAdvanceBillAlarms(appCtx, allBills, isAdmin)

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

                // 3. Sync DATA CHAT & notify only unread messages for this active account
                val chatResult = repo.syncChatMessages()
                if (chatResult.isSuccess) {
                    val messages = repo.getAllChatMessagesDomainOnce()
                    if (messages.isNotEmpty()) {
                        val latestTs = messages.maxOf { it.createdAtMillis }
                        val lastReadTs = AppPrefsStore.getLastReadChatMillis(appCtx, activeAccount.id)
                        val lastNotifiedTs = AppPrefsStore.getLastNotifiedChatMillis(appCtx, activeAccount.id)
                        if (lastReadTs == 0L && lastNotifiedTs == 0L) {
                            // First-ever background sync for this account: seed baseline silently
                            AppPrefsStore.setLastNotifiedChatMillis(appCtx, activeAccount.id, latestTs)
                        } else {
                            val baselineTs = maxOf(lastReadTs, lastNotifiedTs)
                            val unread = messages.filter { msg ->
                                val isMine = msg.senderName.trim().equals(accountName, ignoreCase = true) &&
                                    msg.senderRole == activeAccount.role
                                !isMine && msg.createdAtMillis > baselineTs
                            }
                            if (unread.isNotEmpty()) {
                                ReminderScheduler.showTeamChatNotification(appCtx, unread)
                                AppPrefsStore.setLastNotifiedChatMillis(
                                    appCtx,
                                    activeAccount.id,
                                    unread.maxOf { it.createdAtMillis }
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Keep quiet on transient network/OS errors; retry on next cycle
            } finally {
                if (shouldReschedule) {
                    ReminderScheduler.scheduleNextBackgroundSync(appCtx, delayMinutes = 15L)
                }
                pendingResult.finish()
            }
        }
    }
}
