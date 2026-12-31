package com.example.notifications

import android.content.Context
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.local.TagihKuDatabase
import com.example.data.model.AccountRole
import com.example.data.model.BillStatus
import com.example.data.prefs.AppPrefsStore
import com.example.widget.KramatWidgetUpdater

/**
 * Shared execution logic for background sync (DATA JADWAL & DATA CHAT),
 * antrean unggahan semi-online (bukti transfer & report anggota),
 * per-account notifications, alarm rescheduling, and home-screen widget refresh.
 * Invoked by [BackgroundSyncWorker] (WorkManager).
 */
object BackgroundSyncRunner {

    data class SyncOutcome(
        val summary: String,
        val hasActiveAccount: Boolean,
        val shouldRetry: Boolean
    )

    suspend fun runSync(context: Context): SyncOutcome {
        val appCtx = context.applicationContext
        return try {
            ReminderScheduler.ensureNotificationChannels(appCtx)
            AppPrefsStore.ensureLoaded(appCtx)
            NotificationPrefsStore.ensureLoaded(appCtx)

            val dao = TagihKuDatabase.getInstance(appCtx).dao()
            val repo = OfflineTagihKuRepository(dao)
            val activeAccount = repo.getActiveAccountDomainOnce()
            if (activeAccount == null) {
                // Antrean unggahan tetap dikirim walau tidak ada akun aktif
                // (mis. petugas baru saja keluar akun), agar data yang sudah
                // diinput tidak tertahan di HP.
                val deleteOutcome = repo.pushPendingDeletes()
                val rembugMemberOutcome = repo.pushPendingRembugMembers()
                val uploadOutcome = PendingUploadSync.uploadPending(appCtx, repo)
                val queueShouldRetry = deleteOutcome.shouldRetry ||
                    rembugMemberOutcome.shouldRetry || uploadOutcome.shouldRetry
                if (!queueShouldRetry) {
                    ReminderScheduler.cancelBackgroundSync(appCtx)
                }
                KramatWidgetUpdater.requestUpdate(appCtx)
                return SyncOutcome(
                    summary = if (uploadOutcome.uploadedTotal + deleteOutcome.pushed +
                        rembugMemberOutcome.pushed > 0
                    ) {
                        "${uploadOutcome.uploadedTotal + deleteOutcome.pushed + rembugMemberOutcome.pushed} data antrean terkirim otomatis"
                    } else {
                        "Tidak ada akun aktif"
                    },
                    hasActiveAccount = false,
                    shouldRetry = queueShouldRetry
                )
            }

            val isAdmin = activeAccount.role == AccountRole.ADMIN
            val accountName = activeAccount.displayName.trim()
            var notifSentCount = 0

            // 1. Antrean semi-online dulu: penghapusan + perubahan rembug/anggota
            //    yang diinput saat sinyal sulit, sebelum menarik data online.
            val deleteOutcome = repo.pushPendingDeletes()
            val rembugMemberOutcome = repo.pushPendingRembugMembers()

            // 2. Sync DATA JADWAL (best-effort online pull)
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
                        if (ReminderScheduler.showAdminIncomingDataNotification(appCtx, newlyArrived)) {
                            notifSentCount += newlyArrived.size
                        }
                    }
                    AppPrefsStore.saveAdminSeenBillIds(appCtx, seenIds + currentIds)
                }
            }

            // 3. Keep scheduled alarms strictly per account (Admin additionally gets 30-min advance alarms)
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

            // 4. Sync DATA CHAT & notify only unread messages for this active account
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
                            if (ReminderScheduler.showTeamChatNotification(appCtx, unread)) {
                                notifSentCount += unread.size
                            }
                            AppPrefsStore.setLastNotifiedChatMillis(
                                appCtx,
                                activeAccount.id,
                                unread.maxOf { it.createdAtMillis }
                            )
                        }
                    }
                }
            }

            // 5. Antrean unggahan semi-online: bukti transfer & report anggota
            //    yang diinput saat sinyal sulit terkirim sendiri di sini.
            val uploadOutcome = PendingUploadSync.uploadPending(appCtx, repo)

            // 6. Refresh Home Screen App Widget with latest counts & nearest rembug
            KramatWidgetUpdater.requestUpdate(appCtx)

            val bothFailed = jadwalResult.isFailure && chatResult.isFailure
            val queuePushed = uploadOutcome.uploadedTotal +
                deleteOutcome.pushed + rembugMemberOutcome.pushed
            val queueRemaining = uploadOutcome.remainingPending +
                deleteOutcome.remaining + rembugMemberOutcome.remaining
            val summary = when {
                queuePushed > 0 ->
                    "$queuePushed data antrean terkirim otomatis" +
                        if (queueRemaining > 0) {
                            " • $queueRemaining masih menunggu sinyal"
                        } else {
                            ""
                        }
                queueRemaining > 0 ->
                    "$queueRemaining data menunggu sinyal, akan terkirim otomatis"
                !ReminderScheduler.hasNotificationPermission(appCtx) -> "Izin notifikasi belum aktif"
                bothFailed -> "Gagal terhubung ke server"
                notifSentCount > 0 -> "$notifSentCount notifikasi dikirim"
                else -> "Aktif (WorkManager) • tidak ada data baru"
            }

            AppPrefsStore.update(appCtx) { current ->
                current.copy(
                    lastBgSyncAtMillis = System.currentTimeMillis(),
                    lastBgSyncSummary = summary
                )
            }

            SyncOutcome(
                summary = summary,
                hasActiveAccount = true,
                shouldRetry = bothFailed || uploadOutcome.shouldRetry ||
                    deleteOutcome.shouldRetry || rembugMemberOutcome.shouldRetry
            )
        } catch (_: Exception) {
            AppPrefsStore.update(appCtx) { current ->
                current.copy(
                    lastBgSyncAtMillis = System.currentTimeMillis(),
                    lastBgSyncSummary = "Gangguan sementara, akan dicoba ulang"
                )
            }
            SyncOutcome(
                summary = "Gangguan sementara, akan dicoba ulang",
                hasActiveAccount = true,
                shouldRetry = true
            )
        }
    }
}
