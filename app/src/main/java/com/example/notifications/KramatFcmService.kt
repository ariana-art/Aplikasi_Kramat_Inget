package com.example.notifications

import android.util.Log
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.local.TagihKuDatabase
import com.example.data.model.AccountRole
import com.example.data.model.BillStatus
import com.example.data.prefs.AppPrefsStore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Receives real-time Firebase Cloud Messaging (FCM) pushes from Google Apps Script / server
 * so notifications appear within seconds AND data syncs directly into Room DB even when the app is closed.
 */
class KramatFcmService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FcmTopicManager.ensureFirebaseInitialized(applicationContext)
        Log.d(TAG, "Refreshed FCM token received")
        AppPrefsStore.update(applicationContext) {
            it.copy(
                fcmToken = token,
                fcmStatusText = "FCM Aktif & Terdaftar"
            )
        }
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val repo = OfflineTagihKuRepository(TagihKuDatabase.getInstance(applicationContext).dao())
                val activeAccount = repo.getActiveAccountDomainOnce()
                if (activeAccount != null) {
                    FcmTopicManager.syncForAccount(applicationContext, activeAccount)
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val appCtx = applicationContext
        FcmTopicManager.ensureFirebaseInitialized(appCtx)
        ReminderScheduler.ensureNotificationChannels(appCtx)
        AppPrefsStore.ensureLoaded(appCtx)
        NotificationPrefsStore.ensureLoaded(appCtx)

        val data = remoteMessage.data
        val type = data["type"]?.trim().orEmpty().ifBlank { ReminderScheduler.TYPE_ADMIN_INCOMING }
        val senderName = data["senderName"]?.trim().orEmpty()
        val billId = data["billId"]?.trim().takeIf { !it.isNullOrBlank() }
        val phone = data["phone"]?.trim().orEmpty()
        val title = data["title"]?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.title
            ?: "Aplikasi Kramat Inget"
        val body = data["body"]?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.body
            ?: "Ada pembaruan data terbaru di Kramat Inget."

        // Execute inside FCM's wake window so Android does not kill the process before
        // showing the notification and writing the incoming data straight into Room DB.
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(14_000L) {
                val repo = OfflineTagihKuRepository(TagihKuDatabase.getInstance(appCtx).dao())
                val activeAccount = repo.getActiveAccountDomainOnce() ?: return@withTimeoutOrNull
                val isAdmin = activeAccount.role == AccountRole.ADMIN
                val accountName = activeAccount.displayName.trim()

                // Keep Admin-only pushes strictly for Admin devices
                if (type == ReminderScheduler.TYPE_ADMIN_INCOMING && !isAdmin) {
                    return@withTimeoutOrNull
                }
                // Don't notify the sender about their own entry/chat
                if (senderName.isNotBlank() && senderName.equals(accountName, ignoreCase = true)) {
                    return@withTimeoutOrNull
                }

                // 1. Show notification immediately (do not wait on network pull)
                val channelId = when (type) {
                    ReminderScheduler.TYPE_CHAT -> ReminderScheduler.CHANNEL_CHAT_ID
                    ReminderScheduler.TYPE_ADMIN_ADVANCE -> ReminderScheduler.CHANNEL_ADMIN_ADVANCE_ID
                    ReminderScheduler.TYPE_ADMIN_INCOMING -> ReminderScheduler.CHANNEL_ADMIN_INCOMING_ID
                    ReminderScheduler.TYPE_REMBUG -> ReminderScheduler.CHANNEL_REMBUG_ID
                    ReminderScheduler.TYPE_SUMMARY -> ReminderScheduler.CHANNEL_SUMMARY_ID
                    else -> ReminderScheduler.CHANNEL_BILLS_ID
                }
                val notifId = when {
                    type == ReminderScheduler.TYPE_CHAT -> 802_001
                    !billId.isNullOrBlank() -> ("fcm_${type}_$billId").hashCode() and 0x7FFFFFFF
                    else -> (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
                }
                ReminderScheduler.showNotification(
                    context = appCtx,
                    notificationId = notifId,
                    channelId = channelId,
                    title = title,
                    message = body,
                    openBillId = billId,
                    type = type,
                    forceStyle = NotificationDisplayStyle.DETAILED,
                    phone = phone
                )

                // Record seen billId immediately so periodic sync won't emit a duplicate notification
                if (isAdmin && !billId.isNullOrBlank()) {
                    val seen = AppPrefsStore.getAdminSeenBillIds(appCtx)
                    AppPrefsStore.saveAdminSeenBillIds(appCtx, seen + billId)
                }

                // 2. Pull fresh data directly into Room DB while the app is still closed
                val syncSummary = runCatching {
                    if (type == ReminderScheduler.TYPE_CHAT) {
                        val chatRes = repo.syncChatMessages()
                        if (chatRes.isSuccess) {
                            val latestTs = repo.getAllChatMessagesDomainOnce()
                                .maxOfOrNull { it.createdAtMillis } ?: 0L
                            if (latestTs > 0L) {
                                AppPrefsStore.setLastNotifiedChatMillis(appCtx, activeAccount.id, latestTs)
                            }
                            "Push chat masuk • tersinkron otomatis"
                        } else {
                            "Push chat masuk • tunggu sinkron"
                        }
                    } else {
                        val jadwalRes = repo.syncJadwalOnly(fallbackPetugas = accountName)
                        if (jadwalRes.isSuccess) {
                            val allBills = repo.getAllBillsDomainOnce()
                            if (isAdmin) {
                                val seen = AppPrefsStore.getAdminSeenBillIds(appCtx)
                                AppPrefsStore.saveAdminSeenBillIds(appCtx, seen + allBills.map { it.id })
                            }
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
                            "Push FCM masuk • data otomatis tersinkron"
                        } else {
                            "Push FCM masuk • sinkron tertunda"
                        }
                    }
                }.getOrElse { "Push FCM masuk • sinkron tertunda" }

                AppPrefsStore.update(appCtx) { current ->
                    current.copy(
                        lastBgSyncAtMillis = System.currentTimeMillis(),
                        lastBgSyncSummary = syncSummary
                    )
                }
            }
        }
    }

    companion object {
        private const val TAG = "KramatFcmService"
    }
}
