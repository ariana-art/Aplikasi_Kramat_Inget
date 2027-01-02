package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AccountRole
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.local.TagihKuDatabase
import com.example.data.model.Bill
import com.example.data.model.BillPurpose
import com.example.data.model.BillStatus
import com.example.data.model.LocalAccount
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.SyncSourceType
import com.example.data.model.formatDateTime
import com.example.data.model.formatRupiah
import com.example.data.prefs.AppPrefsStore
import com.example.data.spreadsheet.SpreadsheetParser
import com.example.notifications.BackgroundSyncReceiver
import com.example.notifications.BackgroundSyncWorker
import com.example.notifications.PendingUploadSync
import com.example.data.local.MemberReportStore
import com.example.notifications.FcmTopicManager
import com.example.notifications.NotificationDisplayStyle
import com.example.notifications.ReminderScheduler
import com.example.ui.components.BillSaveSyncProgressDialog
import com.example.ui.components.QuickThemePickerDialog
import com.example.ui.components.raisedTile3D
import com.example.ui.viewmodel.AdminTab
import com.example.ui.viewmodel.GeneralTab
import com.example.ui.viewmodel.OfflineTagihKuViewModel
import com.example.ui.theme.LocalAppAccents
import com.example.ui.viewmodel.TransferProofViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MainAppScaffold(
    viewModel: OfflineTagihKuViewModel,
    activeAccount: LocalAccount,
    deepLinkBillId: String?,
    onDeepLinkConsumed: () -> Unit,
    deepLinkOpenChat: Boolean = false,
    onOpenChatConsumed: () -> Unit = {},
    deepLinkBillFilter: String? = null,
    onBillFilterDeepLinkConsumed: () -> Unit = {},
    deepLinkOpenRembug: Boolean = false,
    onOpenRembugConsumed: () -> Unit = {},
    deepLinkAddBill: Boolean = false,
    onAddBillConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val isAdmin = activeAccount.role == AccountRole.ADMIN
    val adminTab by viewModel.adminTab.collectAsStateWithLifecycle()
    val generalTab by viewModel.generalTab.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val allRembug by viewModel.rembugList.collectAsStateWithLifecycle()
    val allMembers by viewModel.members.collectAsStateWithLifecycle()
    val allBills by viewModel.bills.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val syncConfig by viewModel.syncConfig.collectAsStateWithLifecycle()
    val billFilter by viewModel.billFilter.collectAsStateWithLifecycle()
    val billSourceFilter by viewModel.billSourceFilter.collectAsStateWithLifecycle()
    val billSearch by viewModel.billSearchQuery.collectAsStateWithLifecycle()
    val billDateRange by viewModel.billDateRange.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val historySearch by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val memberSearch by viewModel.memberSearchQuery.collectAsStateWithLifecycle()
    val rembugSearch by viewModel.rembugSearchQuery.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatSyncing by viewModel.isChatSyncing.collectAsStateWithLifecycle()
    val isSendingChat by viewModel.isSendingChat.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val billSaveSyncState by viewModel.billSaveSyncState.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isJadwalSyncing by viewModel.isJadwalSyncing.collectAsStateWithLifecycle()
    val jadwalSyncSeq by viewModel.jadwalSyncSeq.collectAsStateWithLifecycle()
    val pendingOpenBillId by viewModel.pendingOpenBillId.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val chatReadMap by AppPrefsStore.chatReadTimestamps.collectAsStateWithLifecycle()
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()

    // Apply optional Rembug filter (supports multi-rembug) for Akun Umum
    val rembugFilter = if (!isAdmin) activeAccount.rembugFilter.trim() else ""
    val scopedBills = remember(allBills, rembugFilter) {
        if (rembugFilter.isBlank()) allBills
        else allBills.filter { com.example.data.model.matchesRembugFilter(it.groupName, rembugFilter) }
    }
    val scopedRembug = remember(allRembug, rembugFilter) {
        if (rembugFilter.isBlank()) allRembug
        else allRembug.filter { com.example.data.model.matchesRembugFilter(it.name, rembugFilter) }
    }
    val scopedMembers = remember(allMembers, rembugFilter) {
        if (rembugFilter.isBlank()) allMembers
        else allMembers.filter { com.example.data.model.matchesRembugFilter(it.rembugName, rembugFilter) }
    }
    // Strictly per-account reminders for local notifications & Daily Summary counts
    val myNotificationBills = remember(allBills, activeAccount.displayName) {
        val myName = activeAccount.displayName.trim()
        allBills.filter { it.createdBy.trim().equals(myName, ignoreCase = true) }
    }

    var hasNotificationPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = ReminderScheduler.hasNotificationPermission(context)
                viewModel.refreshJadwalLive(silentIfFail = true)
                viewModel.refreshChat(silentIfFail = true)
                // Cek pembaruan lagi setiap aplikasi kembali aktif (throttle 5 menit)
                com.example.update.AppUpdateController.checkForUpdate(context, isManual = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = ReminderScheduler.hasNotificationPermission(context)
        viewModel.emitMessage(
            when {
                hasNotificationPermission -> "Izin notifikasi aktif! Alarm tagihan, kunjungan & chat siap."
                granted -> "Notifikasi masih diblokir di Pengaturan HP. Ketuk 'Aktifkan' untuk membukanya."
                else -> "Izin notifikasi ditolak. Aktifkan lewat Pengaturan HP."
            }
        )
    }

    // Save active tab names so returning from external pickers after OS recreation restores the exact screen
    var savedAdminTabName by rememberSaveable { mutableStateOf(adminTab.name) }
    var savedGeneralTabName by rememberSaveable { mutableStateOf(generalTab.name) }
    var hasRestoredTabs by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val restoredAdmin = AdminTab.entries.firstOrNull { it.name == savedAdminTabName }
        if (restoredAdmin != null && restoredAdmin != adminTab) {
            viewModel.selectAdminTab(restoredAdmin)
        }
        val restoredGeneral = GeneralTab.entries.firstOrNull { it.name == savedGeneralTabName }
        if (restoredGeneral != null && restoredGeneral != generalTab) {
            viewModel.selectGeneralTab(restoredGeneral)
        }
        hasRestoredTabs = true
    }
    LaunchedEffect(adminTab, hasRestoredTabs) {
        if (hasRestoredTabs) savedAdminTabName = adminTab.name
    }
    LaunchedEffect(generalTab, hasRestoredTabs) {
        if (hasRestoredTabs) savedGeneralTabName = generalTab.name
    }

    // Modal state saved across external Activity round-trips (e.g., Contact Picker)
    var showBillForm by rememberSaveable { mutableStateOf(false) }
    var editingBillId by rememberSaveable { mutableStateOf<String?>(null) }
    var preselectedMemberId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingBillMem by remember { mutableStateOf<Bill?>(null) }
    var preselectedMemberMem by remember { mutableStateOf<Member?>(null) }
    val editingBill = remember(editingBillId, editingBillMem, allBills) {
        editingBillId?.let { id -> allBills.firstOrNull { it.id == id } ?: editingBillMem?.takeIf { it.id == id } }
    }
    val preselectedMember = remember(preselectedMemberId, preselectedMemberMem, allMembers) {
        preselectedMemberId?.let { id -> allMembers.firstOrNull { it.id == id } ?: preselectedMemberMem?.takeIf { it.id == id } }
    }
    fun updateBillFormTarget(bill: Bill?, member: Member?) {
        editingBillMem = bill
        editingBillId = bill?.id
        preselectedMemberMem = member
        preselectedMemberId = member?.id
    }

    var detailBillId by rememberSaveable { mutableStateOf<String?>(null) }
    var showMemberForm by rememberSaveable { mutableStateOf(false) }
    var editingMemberId by rememberSaveable { mutableStateOf<String?>(null) }
    var preselectedMemberRembugId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingMemberMem by remember { mutableStateOf<Member?>(null) }
    var preselectedMemberRembugMem by remember { mutableStateOf<Rembug?>(null) }
    val editingMember = remember(editingMemberId, editingMemberMem, allMembers) {
        editingMemberId?.let { id -> allMembers.firstOrNull { it.id == id } ?: editingMemberMem?.takeIf { it.id == id } }
    }
    val preselectedMemberRembug = remember(preselectedMemberRembugId, preselectedMemberRembugMem, allRembug) {
        preselectedMemberRembugId?.let { id -> allRembug.firstOrNull { it.id == id } ?: preselectedMemberRembugMem?.takeIf { it.id == id } }
    }
    fun updateMemberFormTarget(member: Member?, rembug: Rembug?) {
        editingMemberMem = member
        editingMemberId = member?.id
        preselectedMemberRembugMem = rembug
        preselectedMemberRembugId = rembug?.id
    }

    var showRembugForm by rememberSaveable { mutableStateOf(false) }
    var editingRembugId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingRembugMem by remember { mutableStateOf<Rembug?>(null) }
    val editingRembug = remember(editingRembugId, editingRembugMem, allRembug) {
        editingRembugId?.let { id -> allRembug.firstOrNull { it.id == id } ?: editingRembugMem?.takeIf { it.id == id } }
    }
    fun updateRembugFormTarget(rembug: Rembug?) {
        editingRembugMem = rembug
        editingRembugId = rembug?.id
    }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showAdminChat by rememberSaveable { mutableStateOf(false) }
    var showCalculator by rememberSaveable { mutableStateOf(false) }
    var showMonitoring by rememberSaveable { mutableStateOf(false) }
    var showTransferProof by rememberSaveable { mutableStateOf(false) }
    var showMemberReport by rememberSaveable { mutableStateOf(false) }
    var showSiKramat by rememberSaveable { mutableStateOf(false) }
    val transferProofViewModel: TransferProofViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                TransferProofViewModel(
                    OfflineTagihKuRepository(TagihKuDatabase.getInstance(context).dao())
                )
            }
        }
    )
    var promiseTargetBill by remember { mutableStateOf<Bill?>(null) }
    var whatsAppTargetBill by remember { mutableStateOf<Bill?>(null) }
    // Total antrean semi-online: jadwal, chat, bukti transfer & report anggota
    // yang tersimpan di HP dan menunggu sinyal untuk terkirim otomatis.
    val transferProofs by transferProofViewModel.proofs.collectAsStateWithLifecycle()
    val memberReports by MemberReportStore.items.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { MemberReportStore.ensureLoaded(context) }
    val pendingDeleteCount by viewModel.pendingDeleteCount.collectAsStateWithLifecycle()
    val pendingSyncCount = remember(
        allBills, chatMessages, transferProofs, memberReports,
        allRembug, allMembers, pendingDeleteCount
    ) {
        allBills.count { it.syncPending } +
            chatMessages.count { it.syncPending } +
            transferProofs.count { PendingUploadSync.isPendingProof(it) } +
            memberReports.count { PendingUploadSync.isPendingReport(it) } +
            allRembug.count { it.syncPending } +
            allMembers.count { it.syncPending } +
            pendingDeleteCount
    }
    // Begitu ada data menunggu, antrekan sinkronisasi terkendala jaringan:
    // WorkManager mengirimnya sendiri saat sinyal kembali, walau aplikasi ditutup.
    LaunchedEffect(pendingSyncCount) {
        if (pendingSyncCount > 0) {
            BackgroundSyncWorker.enqueueImmediateSync(context)
            BackgroundSyncWorker.schedulePeriodicSync(context)
        }
    }

    val handleMarkBillPaid: (Bill, Boolean) -> Unit = { bill, closeDetail ->
        viewModel.markBillPaid(bill) { nextRecurring ->
            ReminderScheduler.cancelBillReminder(context, bill.id)
            if (nextRecurring != null && nextRecurring.reminderEnabled &&
                nextRecurring.createdBy.trim().equals(activeAccount.displayName.trim(), ignoreCase = true)
            ) {
                ReminderScheduler.scheduleBillReminder(context, nextRecurring)
            }
            if (closeDetail) detailBillId = null
        }
    }

    val detailBill = remember(allBills, detailBillId) {
        detailBillId?.let { id -> allBills.firstOrNull { it.id == id } }
    }

    // Load persisted last-read chat timestamp for active account and compute unread incoming count
    LaunchedEffect(activeAccount.id) {
        AppPrefsStore.getLastReadChatMillis(context, activeAccount.id)
    }
    val isViewingChat = (isAdmin && showAdminChat) || (!isAdmin && generalTab == GeneralTab.CHAT)
    val lastReadChatMillis = chatReadMap[activeAccount.id] ?: 0L
    val unreadChatCount = remember(chatMessages, lastReadChatMillis, activeAccount.displayName, activeAccount.role, isViewingChat) {
        if (isViewingChat) 0
        else chatMessages.count { msg ->
            val isMine = msg.senderName.equals(activeAccount.displayName, ignoreCase = true) &&
                msg.senderRole == activeAccount.role
            !isMine && msg.createdAtMillis > lastReadChatMillis
        }
    }
    // Clear unread count whenever user opens chat or receives new messages while viewing chat
    LaunchedEffect(isViewingChat, chatMessages, activeAccount.id) {
        if (isViewingChat) {
            val latestTs = chatMessages.maxOfOrNull { it.createdAtMillis } ?: System.currentTimeMillis()
            AppPrefsStore.setLastReadChatMillis(context, activeAccount.id, maxOf(latestTs, System.currentTimeMillis()))
        }
    }

    // SAF file launchers (zero storage permission)
    val openCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (text.isNullOrBlank()) {
                    viewModel.emitMessage("File CSV kosong atau tidak bisa dibaca.")
                } else {
                    val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "data.csv"
                    viewModel.previewCsvContent(text, SyncSourceType.CSV_FILE, fileName)
                }
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (text.isNullOrBlank()) {
                    viewModel.emitMessage("File data kosong atau tidak bisa dibaca.")
                } else {
                    val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "tagihku_database.json"
                    if (text.trimStart().startsWith("{")) {
                        viewModel.importBackupJson(text, fileName)
                    } else {
                        viewModel.previewCsvContent(text, SyncSourceType.CSV_FILE, fileName)
                    }
                }
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val csv = SpreadsheetParser.exportBillsToCsv(allBills, allRembug)
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(csv) }
                        true
                    }.getOrDefault(false)
                }
                if (ok) {
                    viewModel.logExport(
                        SyncSourceType.CSV_EXPORT,
                        uri.lastPathSegment?.substringAfterLast('/') ?: "tagihku_export.csv",
                        "Berhasil mengekspor ${allBills.size} pengingat ke CSV."
                    )
                } else {
                    viewModel.emitMessage("Gagal menulis file CSV.")
                }
            }
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.buildBackupJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                        true
                    }.getOrDefault(false)
                }
                if (ok) {
                    viewModel.logExport(
                        SyncSourceType.JSON_BACKUP,
                        uri.lastPathSegment?.substringAfterLast('/') ?: "tagihku_database.json",
                        "File database diekspor (${allRembug.size} rembug, ${allMembers.size} anggota, ${allBills.size} pengingat)."
                    )
                } else {
                    viewModel.emitMessage("Gagal menyimpan file database .json.")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    // Silent background online sync on launch + register FCM topics + schedule periodic closed-app sync
    LaunchedEffect(activeAccount.id, activeAccount.role, activeAccount.displayName, appPrefs.bgSyncIntervalMinutes) {
        FcmTopicManager.syncForAccount(context, activeAccount)
        ReminderScheduler.scheduleNextBackgroundSync(context, appPrefs.bgSyncIntervalMinutes)
        if (syncConfig.autoSyncEnabled) {
            viewModel.triggerUpdateData(silentIfFail = true)
        }
    }

    // Samakan jadwal pesan Admin dan pesan otomatis tiap aplikasi dibuka
    LaunchedEffect(
        appPrefs.adminBroadcastEnabled,
        appPrefs.adminBroadcastIntervalHours,
        appPrefs.adminBroadcastMessage,
        appPrefs.broadcastHaditsEnabled,
        appPrefs.broadcastAdzanEnabled,
        appPrefs.broadcastSahurEnabled,
        appPrefs.broadcastJatuhTempoEnabled,
        appPrefs.broadcastHaditsTimeMinutes,
        appPrefs.broadcastAdzanTimeMinutes,
        appPrefs.broadcastSahurTimeMinutes,
        appPrefs.broadcastJatuhTempoTimeMinutes
    ) {
        com.example.notifications.AdminBroadcastWorker.scheduleAll(context)
    }

    // Real-time auto-polling of DATA JADWAL every 10s while viewing Home/Pengingat/Histori
    val shouldPollJadwal = if (isAdmin) {
        !showAdminChat && (adminTab == AdminTab.HOME || adminTab == AdminTab.BILLS || adminTab == AdminTab.HISTORY)
    } else {
        generalTab == GeneralTab.HOME || generalTab == GeneralTab.REMINDER || generalTab == GeneralTab.HISTORY
    }
    LaunchedEffect(activeAccount.id, shouldPollJadwal) {
        if (!shouldPollJadwal) return@LaunchedEffect
        viewModel.refreshJadwalLive(silentIfFail = true)
        while (true) {
            delay(10_000L)
            viewModel.refreshJadwalLive(silentIfFail = true)
        }
    }

    // Background polling of DATA CHAT every 15s when NOT inside TeamChatScreen so unread badge & notif update live
    LaunchedEffect(activeAccount.id, isViewingChat) {
        if (isViewingChat) return@LaunchedEffect
        viewModel.refreshChat(silentIfFail = true)
        while (true) {
            delay(15_000L)
            viewModel.refreshChat(silentIfFail = true)
        }
    }

    // Fire Team Chat notification immediately in foreground too when new messages arrive outside Chat screen
    LaunchedEffect(chatMessages, isViewingChat, activeAccount.id, activeAccount.displayName, activeAccount.role) {
        if (isViewingChat || chatMessages.isEmpty()) return@LaunchedEffect
        val latestTs = chatMessages.maxOf { it.createdAtMillis }
        val lastReadTs = AppPrefsStore.getLastReadChatMillis(context, activeAccount.id)
        val lastNotifiedTs = AppPrefsStore.getLastNotifiedChatMillis(context, activeAccount.id)
        if (lastReadTs == 0L && lastNotifiedTs == 0L) {
            AppPrefsStore.setLastNotifiedChatMillis(context, activeAccount.id, latestTs)
            return@LaunchedEffect
        }
        val baselineTs = maxOf(lastReadTs, lastNotifiedTs)
        val unread = chatMessages.filter { msg ->
            val isMine = msg.senderName.trim().equals(activeAccount.displayName.trim(), ignoreCase = true) &&
                msg.senderRole == activeAccount.role
            !isMine && msg.createdAtMillis > baselineTs
        }
        if (unread.isNotEmpty()) {
            ReminderScheduler.showTeamChatNotification(context, unread)
            AppPrefsStore.setLastNotifiedChatMillis(
                context,
                activeAccount.id,
                unread.maxOf { it.createdAtMillis }
            )
        }
    }

    // Admin-only notification when new Tagihan / Kunjungan arrives from remote sync
    LaunchedEffect(jadwalSyncSeq, allBills, isAdmin, activeAccount.displayName) {
        if (!isAdmin || jadwalSyncSeq <= 0 || allBills.isEmpty()) return@LaunchedEffect
        val initialized = AppPrefsStore.isAdminSeenBillsInitialized(context)
        val currentIds = allBills.map { it.id }.toSet()
        if (!initialized) {
            AppPrefsStore.saveAdminSeenBillIds(context, currentIds)
            return@LaunchedEffect
        }
        val seenIds = AppPrefsStore.getAdminSeenBillIds(context)
        val myName = activeAccount.displayName.trim()
        val newlyArrived = allBills.filter { bill ->
            bill.id !in seenIds &&
                !bill.syncPending &&
                bill.parsedStatus != BillStatus.PAID &&
                !bill.createdBy.trim().equals(myName, ignoreCase = true)
        }
        if (newlyArrived.isNotEmpty()) {
            ReminderScheduler.showAdminIncomingDataNotification(context, newlyArrived)
        }
        if (!currentIds.all { it in seenIds }) {
            AppPrefsStore.saveAdminSeenBillIds(context, seenIds + currentIds)
        }
    }

    LaunchedEffect(deepLinkBillId) {
        if (!deepLinkBillId.isNullOrBlank()) {
            viewModel.requestOpenBill(deepLinkBillId)
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(deepLinkOpenChat, isAdmin) {
        if (deepLinkOpenChat) {
            if (isAdmin) {
                showAdminChat = true
            } else {
                viewModel.selectGeneralTab(GeneralTab.CHAT)
            }
            onOpenChatConsumed()
        }
    }

    LaunchedEffect(deepLinkBillFilter, isAdmin) {
        val rawFilter = deepLinkBillFilter ?: return@LaunchedEffect
        val parsed = runCatching {
            com.example.ui.viewmodel.BillFilter.valueOf(rawFilter)
        }.getOrNull()
        if (parsed != null) {
            viewModel.setBillFilter(parsed)
            if (isAdmin) {
                showAdminChat = false
                viewModel.selectAdminTab(AdminTab.BILLS)
            } else {
                viewModel.selectGeneralTab(GeneralTab.REMINDER)
            }
        }
        onBillFilterDeepLinkConsumed()
    }

    LaunchedEffect(deepLinkOpenRembug, isAdmin) {
        if (deepLinkOpenRembug) {
            if (isAdmin) {
                showAdminChat = false
                viewModel.selectAdminTab(AdminTab.REMBUG)
            } else {
                viewModel.selectGeneralTab(GeneralTab.REMBUG)
            }
            onOpenRembugConsumed()
        }
    }

    LaunchedEffect(deepLinkAddBill, isAdmin) {
        if (deepLinkAddBill) {
            if (isAdmin) showAdminChat = false
            updateBillFormTarget(null, null)
            showBillForm = true
            onAddBillConsumed()
        }
    }

    LaunchedEffect(pendingOpenBillId, allBills) {
        val targetId = pendingOpenBillId
        if (!targetId.isNullOrBlank() && allBills.any { it.id == targetId }) {
            detailBillId = targetId
            viewModel.consumeOpenBill()
        }
    }

    // Keep local alarms strictly per account (plus Admin-only 30-min advance alarms across all team items)
    LaunchedEffect(allBills, myNotificationBills, scopedRembug, activeAccount) {
        ReminderScheduler.syncUpcomingBillAlarms(context, myNotificationBills)
        ReminderScheduler.syncAdminAdvanceBillAlarms(context, allBills, isAdmin)
        if (!AppPrefsStore.isRembugReminderOptInMigrated(context)) {
            viewModel.resetAllRembugRemindersOnce(context)
        } else {
            ReminderScheduler.syncRembugAlarms(context, scopedRembug)
        }
        val pendingCount = myNotificationBills.count { it.effectiveStatus() != BillStatus.PAID }
        val overdueCount = myNotificationBills.count { it.effectiveStatus() == BillStatus.OVERDUE }
        ReminderScheduler.scheduleDailySummary(
            context = context,
            enabled = activeAccount.dailySummaryEnabled,
            hour = activeAccount.reminderHour,
            minute = activeAccount.reminderMinute,
            pendingCount = pendingCount,
            overdueCount = overdueCount
        )
        com.example.widget.KramatWidgetUpdater.requestUpdate(context)
    }

    // Back handler returns to Home hub first
    if (showCalculator) {
        BackHandler { showCalculator = false }
    } else if (showTransferProof) {
        BackHandler { showTransferProof = false }
    } else if (showMemberReport) {
        BackHandler { showMemberReport = false }
    } else if (isAdmin && showAdminChat) {
        BackHandler { showAdminChat = false }
    } else if (isAdmin && adminTab != AdminTab.HOME) {
        BackHandler { viewModel.selectAdminTab(AdminTab.HOME) }
    } else if (!isAdmin && generalTab != GeneralTab.HOME) {
        BackHandler { viewModel.selectGeneralTab(GeneralTab.HOME) }
    }

    val requestNotifPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasRuntimeNotificationPermission(context)
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!ReminderScheduler.hasNotificationPermission(context)) {
            ReminderScheduler.openAppNotificationSettings(context)
        } else {
            hasNotificationPermission = true
            viewModel.emitMessage("Izin notifikasi sudah aktif.")
        }
    }

    val sendTestTagihan: () -> Unit = {
        val pendingCount = scopedBills.count { it.effectiveStatus() != BillStatus.PAID }
        val ok = ReminderScheduler.showTestNotification(context, pendingCount, scopedRembug.size)
        viewModel.emitMessage(
            if (ok) "Notifikasi uji coba Tagihan dikirim!"
            else "Izinkan notifikasi terlebih dahulu."
        )
    }

    val sendTestKunjungan: () -> Unit = {
        val ok = ReminderScheduler.showTestKunjunganNotification(context)
        viewModel.emitMessage(
            if (ok) "Notifikasi uji coba Kunjungan dikirim!"
            else "Izinkan notifikasi terlebih dahulu."
        )
    }

    val sendTestRembug: () -> Unit = {
        val sampleName = scopedRembug.firstOrNull()?.name ?: "032.A/STRAWBERRY"
        val ok = ReminderScheduler.showTestRembugNotification(context, sampleName)
        viewModel.emitMessage(
            if (ok) "Notifikasi uji coba Jadwal Rembug dikirim!"
            else "Izinkan notifikasi terlebih dahulu."
        )
    }

    val pendingProofCount = remember(transferProofs) {
        transferProofs.count { PendingUploadSync.isPendingProof(it) }
    }
    val pendingReportCount = remember(memberReports) {
        memberReports.count { PendingUploadSync.isPendingReport(it) }
    }
    val activeBillCount = remember(allBills) { allBills.count { it.effectiveStatus() != BillStatus.PAID } }
    // Data hidup untuk kartu menu beranda.
    val overdueBillCount = remember(allBills) { allBills.count { it.effectiveStatus() == BillStatus.OVERDUE } }
    val todayStartMillis = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val proofTodayAmount = remember(transferProofs, todayStartMillis) {
        transferProofs.filter { it.transferDateMillis >= todayStartMillis }.sumOf { it.amount }
    }
    val reportTodayCount = remember(memberReports, todayStartMillis) {
        memberReports.count { it.capturedAtMillis >= todayStartMillis }
    }
    fun compactRupiah(value: Long): String = when {
        value >= 1_000_000 -> "Rp" + String.format(java.util.Locale("id","ID"), "%.1f jt", value / 1_000_000.0).replace('.', ',')
        value >= 1_000 -> "Rp" + (value / 1_000) + " rb"
        else -> "Rp$value"
    }
    val paidBillCount = remember(allBills) { allBills.count { it.effectiveStatus() == BillStatus.PAID } }
    // Sumber koin Si Kramat: kerja nyata akun aktif saja, hanya dibaca.
    val paidBillCountByMe = remember(allBills, activeAccount.displayName) {
        allBills.count {
            it.effectiveStatus() == BillStatus.PAID &&
                it.createdBy.trim().equals(activeAccount.displayName.trim(), ignoreCase = true)
        }
    }
    val sentReportCountByMe = remember(memberReports, activeAccount.displayName) {
        memberReports.count {
            it.uploadedAtMillis > 0L &&
                it.createdBy.trim().equals(activeAccount.displayName.trim(), ignoreCase = true)
        }
    }
    val paidTodayCountByMe = remember(allBills, activeAccount.displayName, todayStartMillis) {
        allBills.count {
            it.effectiveStatus() == BillStatus.PAID &&
                (it.paidAtMillis ?: 0L) >= todayStartMillis &&
                it.createdBy.trim().equals(activeAccount.displayName.trim(), ignoreCase = true)
        }
    }
    val sentReportTodayCountByMe = remember(memberReports, activeAccount.displayName, todayStartMillis) {
        memberReports.count {
            it.uploadedAtMillis >= todayStartMillis &&
                it.createdBy.trim().equals(activeAccount.displayName.trim(), ignoreCase = true)
        }
    }
    val homeMenuItems = remember(
        isAdmin,
        activeBillCount,
        paidBillCount,
        allRembug.size,
        scopedRembug.size,
        allMembers.size,
        unreadChatCount,
        pendingSyncCount,
        pendingProofCount,
        pendingReportCount,
        overdueBillCount,
        proofTodayAmount,
        reportTodayCount
    ) {
        if (isAdmin) {
            listOf(
                HomeMenuIcon(
                    id = "admin_bills",
                    label = "Jadwal",
                    subtitle = if (overdueBillCount > 0) "$overdueBillCount lewat tempo • $activeBillCount aktif" else "$activeBillCount aktif",
                    icon = Icons.Filled.NotificationsActive,
                    accentColor = Color(0xFF14532D),
                    badgeCount = activeBillCount,
                    testTag = "nav_bills",
                    onClick = { viewModel.selectAdminTab(AdminTab.BILLS) }
                ),
                HomeMenuIcon(
                    id = "admin_history",
                    label = "Histori",
                    subtitle = "$paidBillCount selesai",
                    icon = Icons.Filled.History,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_history",
                    onClick = { viewModel.selectAdminTab(AdminTab.HISTORY) }
                ),
                HomeMenuIcon(
                    id = "admin_rembug",
                    label = "Rembug",
                    subtitle = "${allRembug.size} grup",
                    icon = Icons.Filled.Groups,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_rembug",
                    onClick = { viewModel.selectAdminTab(AdminTab.REMBUG) }
                ),
                HomeMenuIcon(
                    id = "admin_members",
                    label = "Anggota",
                    subtitle = "${allMembers.size} data",
                    icon = Icons.Filled.PersonAdd,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_members",
                    onClick = { viewModel.selectAdminTab(AdminTab.MEMBERS) }
                ),
                HomeMenuIcon(
                    id = "admin_chat",
                    label = "Chat Tim",
                    subtitle = if (unreadChatCount > 0) "$unreadChatCount baru" else "Koordinasi",
                    icon = Icons.AutoMirrored.Filled.Chat,
                    accentColor = Color(0xFF14532D),
                    badgeCount = unreadChatCount,
                    useRedBubble = true,
                    testTag = "admin_open_chat_button",
                    onClick = { showAdminChat = true }
                ),
                HomeMenuIcon(
                    id = "admin_data",
                    label = "Data",
                    subtitle = if (pendingSyncCount > 0) "$pendingSyncCount tertunda" else "Sync & Backup",
                    icon = Icons.Filled.CloudSync,
                    accentColor = Color(0xFF14532D),
                    badgeCount = pendingSyncCount,
                    testTag = "nav_database",
                    onClick = { viewModel.selectAdminTab(AdminTab.DATABASE) }
                ),
                HomeMenuIcon(
                    id = "admin_calculator",
                    label = "Kalkulator",
                    subtitle = "Angsuran pinjaman",
                    icon = Icons.Filled.Calculate,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_calculator",
                    onClick = { showAdminChat = false; showCalculator = true }
                ),
                HomeMenuIcon(
                    id = "admin_monitoring",
                    label = "Monitoring Pembiayaan",
                    subtitle = "Form monitoring + PDF",
                    icon = Icons.Filled.FactCheck,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_monitoring",
                    onClick = { showAdminChat = false; showMonitoring = true }
                ),
                HomeMenuIcon(
                    id = "admin_transfer_proof",
                    label = "Bukti Transfer",
                    subtitle = when {
                        pendingProofCount > 0 -> "$pendingProofCount antre kirim"
                        proofTodayAmount > 0 -> "${compactRupiah(proofTodayAmount)} masuk hari ini"
                        else -> "Rekap transfer anggota"
                    },
                    icon = Icons.Filled.AccountBalanceWallet,
                    accentColor = Color(0xFF14532D),
                    badgeCount = pendingProofCount,
                    testTag = "nav_transfer_proof",
                    onClick = { showAdminChat = false; showTransferProof = true }
                ),
                HomeMenuIcon(
                    id = "admin_member_report",
                    label = "Report Anggota",
                    subtitle = when {
                        pendingReportCount > 0 -> "$pendingReportCount antre kirim"
                        reportTodayCount > 0 -> "$reportTodayCount report hari ini"
                        else -> "Foto + watermark"
                    },
                    icon = Icons.Filled.PhotoCamera,
                    accentColor = Color(0xFF14532D),
                    badgeCount = pendingReportCount,
                    testTag = "nav_member_report",
                    onClick = {
                        showAdminChat = false
                        showMemberReport = true
                    }
                ),
                HomeMenuIcon(
                    id = "admin_si_kramat",
                    label = "Si Kramat",
                    subtitle = "Rawat maskot, koin dari kerja",
                    icon = Icons.Filled.Pets,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_si_kramat",
                    onClick = { showAdminChat = false; showSiKramat = true }
                )
            )
        } else {
            listOf(
                HomeMenuIcon(
                    id = "gen_reminder",
                    label = "Jadwal",
                    subtitle = if (overdueBillCount > 0) "$overdueBillCount lewat tempo • $activeBillCount aktif" else "$activeBillCount aktif",
                    icon = Icons.Filled.NotificationsActive,
                    accentColor = Color(0xFF14532D),
                    badgeCount = activeBillCount,
                    testTag = "nav_reminder",
                    onClick = { viewModel.selectGeneralTab(GeneralTab.REMINDER) }
                ),
                HomeMenuIcon(
                    id = "gen_add",
                    label = "Tambah Pengingat",
                    subtitle = "Buat jadwal tagih baru",
                    icon = Icons.Filled.Add,
                    accentColor = Color(0xFF14532D),
                    testTag = "home_quick_add_reminder",
                    onClick = { updateBillFormTarget(null, null); showBillForm = true }
                ),
                HomeMenuIcon(
                    id = "gen_history",
                    label = "Histori",
                    subtitle = "$paidBillCount selesai",
                    icon = Icons.Filled.History,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_history",
                    onClick = { viewModel.selectGeneralTab(GeneralTab.HISTORY) }
                ),
                HomeMenuIcon(
                    id = "gen_rembug",
                    label = "Rembug",
                    subtitle = "${scopedRembug.size} grup",
                    icon = Icons.Filled.Groups,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_rembug",
                    onClick = { viewModel.selectGeneralTab(GeneralTab.REMBUG) }
                ),
                HomeMenuIcon(
                    id = "gen_chat",
                    label = "Chat Tim",
                    subtitle = if (unreadChatCount > 0) "$unreadChatCount baru" else "Diskusi",
                    icon = Icons.AutoMirrored.Filled.Chat,
                    accentColor = Color(0xFF14532D),
                    badgeCount = unreadChatCount,
                    useRedBubble = true,
                    testTag = "nav_chat",
                    onClick = { viewModel.selectGeneralTab(GeneralTab.CHAT) }
                ),
                HomeMenuIcon(
                    id = "gen_account",
                    label = "Akun",
                    subtitle = "Pengaturan",
                    icon = Icons.Filled.Person,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_account",
                    onClick = { viewModel.selectGeneralTab(GeneralTab.ACCOUNT) }
                ),
                HomeMenuIcon(
                    id = "gen_members",
                    label = "Anggota",
                    subtitle = "${scopedMembers.size} anggota • histori",
                    icon = Icons.Filled.Groups,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_members",
                    onClick = { viewModel.selectGeneralTab(GeneralTab.MEMBERS) }
                ),
                HomeMenuIcon(
                    id = "gen_calculator",
                    label = "Kalkulator",
                    subtitle = "Angsuran pinjaman",
                    icon = Icons.Filled.Calculate,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_calculator",
                    onClick = { showCalculator = true }
                ),
                HomeMenuIcon(
                    id = "gen_monitoring",
                    label = "Monitoring Pembiayaan",
                    subtitle = "Form monitoring + PDF",
                    icon = Icons.Filled.FactCheck,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_monitoring",
                    onClick = { showMonitoring = true }
                ),
                HomeMenuIcon(
                    id = "gen_transfer_proof",
                    label = "Bukti Transfer",
                    subtitle = when {
                        pendingProofCount > 0 -> "$pendingProofCount antre kirim"
                        proofTodayAmount > 0 -> "${compactRupiah(proofTodayAmount)} masuk hari ini"
                        else -> "Rekap transfer anggota"
                    },
                    icon = Icons.Filled.AccountBalanceWallet,
                    accentColor = Color(0xFF14532D),
                    badgeCount = pendingProofCount,
                    testTag = "nav_transfer_proof",
                    onClick = { showTransferProof = true }
                ),
                HomeMenuIcon(
                    id = "gen_member_report",
                    label = "Report Anggota",
                    subtitle = when {
                        pendingReportCount > 0 -> "$pendingReportCount antre kirim"
                        reportTodayCount > 0 -> "$reportTodayCount report hari ini"
                        else -> "Foto + watermark"
                    },
                    icon = Icons.Filled.PhotoCamera,
                    accentColor = Color(0xFF14532D),
                    badgeCount = pendingReportCount,
                    testTag = "nav_member_report",
                    onClick = { showMemberReport = true }
                ),
                HomeMenuIcon(
                    id = "gen_si_kramat",
                    label = "Si Kramat",
                    subtitle = "Rawat maskot, koin dari kerja",
                    icon = Icons.Filled.Pets,
                    accentColor = Color(0xFF14532D),
                    testTag = "nav_si_kramat",
                    onClick = { showSiKramat = true }
                )
            )
        }
    }

    val isOnHome = !showCalculator && !showTransferProof && !showMemberReport && !showSiKramat && if (isAdmin) (!showAdminChat && adminTab == AdminTab.HOME) else (generalTab == GeneralTab.HOME)
    val subScreenHeader = when {
        showMonitoring -> "Monitoring Pembiayaan" to "Form kunjungan & arsip monitoring"
        showCalculator -> "Kalkulator Angsuran" to "Simulasi angsuran pinjaman"
        showTransferProof -> "Rekap Bukti Transfer" to "Bukti transfer anggota & rekap per tanggal"
        showMemberReport -> "Report Anggota" to "Foto anggota + watermark lokasi & waktu"
        isAdmin && !showAdminChat && adminTab == AdminTab.BILLS -> "Pengingat" to "Daftar tagihan & kunjungan"
        isAdmin && !showAdminChat && adminTab == AdminTab.HISTORY -> "Jadwal" to "Riwayat selesai & lunas"
        isAdmin && !showAdminChat && adminTab == AdminTab.REMBUG -> "Data Rembug" to "${allRembug.size} kelompok rembug"
        isAdmin && !showAdminChat && adminTab == AdminTab.MEMBERS -> "Data Anggota" to "${allMembers.size} anggota terdaftar"
        isAdmin && !showAdminChat && adminTab == AdminTab.DATABASE -> "Data & Sinkron" to "Kelola database & backup"
        !isAdmin && generalTab == GeneralTab.REMINDER -> "Jadwal" to "Tagihan & kunjungan tim"
        !isAdmin && generalTab == GeneralTab.HISTORY -> "Jadwal" to "Riwayat selesai & lunas"
        !isAdmin && generalTab == GeneralTab.REMBUG -> "Data Rembug" to "${scopedRembug.size} kelompok rembug"
        !isAdmin && generalTab == GeneralTab.ACCOUNT -> "Akun & Pengaturan" to activeAccount.displayName
        !isAdmin && generalTab == GeneralTab.MEMBERS -> "Anggota" to "${scopedMembers.size} anggota • ketuk untuk histori"
        else -> null
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!showMonitoring && !showCalculator && !showAdminChat && !showTransferProof && !showMemberReport && !showSiKramat) {
                FloatingGlassNavBar(modifier = Modifier.testTag("main_bottom_nav")) {
                    if (isAdmin) {
                        BottomNavItem("Beranda", Icons.Filled.Home, adminTab == AdminTab.HOME) {
                            showMonitoring = false; showCalculator = false; showTransferProof = false; showMemberReport = false; showAdminChat = false; viewModel.selectAdminTab(AdminTab.HOME)
                        }
                        BottomNavItem("Jadwal", Icons.Filled.NotificationsActive, adminTab == AdminTab.BILLS) {
                            showMonitoring = false; showCalculator = false; showTransferProof = false; showMemberReport = false; showAdminChat = false; viewModel.selectAdminTab(AdminTab.BILLS)
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = Color(0xFFFACC15),
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable { updateBillFormTarget(null, null); showBillForm = true }
                                    .testTag("nav_center_add")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = "Tambah pengingat",
                                        tint = Color(0xFF422006),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                        BottomNavItem("Anggota", Icons.Filled.Groups, adminTab == AdminTab.MEMBERS) {
                            showMonitoring = false; showCalculator = false; showTransferProof = false; showMemberReport = false; showAdminChat = false; viewModel.selectAdminTab(AdminTab.MEMBERS)
                        }
                        BottomNavItem("Data", Icons.Filled.Settings, adminTab == AdminTab.DATABASE) {
                            showMonitoring = false; showCalculator = false; showTransferProof = false; showMemberReport = false; showAdminChat = false; viewModel.selectAdminTab(AdminTab.DATABASE)
                        }
                    } else {
                        BottomNavItem("Beranda", Icons.Filled.Home, generalTab == GeneralTab.HOME) {
                            showMonitoring = false; showCalculator = false; showTransferProof = false; showMemberReport = false; viewModel.selectGeneralTab(GeneralTab.HOME)
                        }
                        BottomNavItem("Jadwal", Icons.Filled.NotificationsActive, generalTab == GeneralTab.REMINDER) {
                            showMonitoring = false; showCalculator = false; showTransferProof = false; showMemberReport = false; viewModel.selectGeneralTab(GeneralTab.REMINDER)
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = Color(0xFFFACC15),
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable { updateBillFormTarget(null, null); showBillForm = true }
                                    .testTag("nav_center_add")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = "Tambah pengingat",
                                        tint = Color(0xFF422006),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                        BottomNavItem("Chat", Icons.AutoMirrored.Filled.Chat, generalTab == GeneralTab.CHAT) {
                            showMonitoring = false; showCalculator = false; showTransferProof = false; showMemberReport = false; viewModel.selectGeneralTab(GeneralTab.CHAT)
                        }
                        BottomNavItem("Akun", Icons.Filled.Person, generalTab == GeneralTab.ACCOUNT) {
                            showMonitoring = false; showCalculator = false; showTransferProof = false; showMemberReport = false; viewModel.selectGeneralTab(GeneralTab.ACCOUNT)
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            val fabElevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 10.dp,
                pressedElevation = 4.dp,
                hoveredElevation = 12.dp
            )
            if (isAdmin && !showAdminChat && !showCalculator && !showTransferProof && !showMemberReport) {
                when (adminTab) {
                    AdminTab.HOME -> Unit // FAB kini di tengah navbar
                    AdminTab.BILLS -> ExtendedFloatingActionButton(
                        onClick = { updateBillFormTarget(null, null); showBillForm = true },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("Pengingat") },
                        shape = RoundedCornerShape(18.dp),
                        elevation = fabElevation,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .raisedTile3D(
                                shape = RoundedCornerShape(18.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                elevation = 10.dp,
                                lipDepth = 3.5.dp
                            )
                            .testTag("fab_add_bill")
                    )
                    AdminTab.REMBUG -> ExtendedFloatingActionButton(
                        onClick = { updateRembugFormTarget(null); showRembugForm = true },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("Rembug") },
                        shape = RoundedCornerShape(18.dp),
                        elevation = fabElevation,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .raisedTile3D(
                                shape = RoundedCornerShape(18.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                elevation = 10.dp,
                                lipDepth = 3.5.dp
                            )
                            .testTag("fab_add_rembug")
                    )
                    else -> Unit
                }
            } else if (!isAdmin && !showCalculator && !showTransferProof && !showMemberReport && generalTab == GeneralTab.HOME && false) {
                FloatingActionButton(
                    onClick = { updateBillFormTarget(null, null); showBillForm = true },
                    shape = RoundedCornerShape(
                        topStart = 20.dp, topEnd = 20.dp,
                        bottomEnd = 20.dp, bottomStart = 7.dp
                    ),
                    elevation = fabElevation,
                    containerColor = Color(0xFFFACC15),
                    contentColor = Color(0xFF422006),
                    modifier = Modifier.testTag("fab_add_reminder_general")
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Tambah pengingat",
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else if (!isAdmin && !showCalculator && !showTransferProof && !showMemberReport && generalTab == GeneralTab.REMINDER) {
                ExtendedFloatingActionButton(
                    onClick = { updateBillFormTarget(null, null); showBillForm = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Pengingat") },
                    shape = RoundedCornerShape(18.dp),
                    elevation = fabElevation,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .raisedTile3D(
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            elevation = 10.dp,
                            lipDepth = 3.5.dp
                        )
                        .testTag("fab_add_reminder_general")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isOnHome && subScreenHeader != null) {
                SubScreenTopBar3D(
                    title = subScreenHeader.first,
                    subtitle = subScreenHeader.second,
                    onBackClick = {
                        // Tutup layar modal (kalkulator / bukti transfer / report) lebih dulu
                        showCalculator = false
                        showMonitoring = false
                        showTransferProof = false
                        showMemberReport = false
                        showSiKramat = false
                        if (isAdmin) {
                            showAdminChat = false
                            viewModel.selectAdminTab(AdminTab.HOME)
                        } else {
                            viewModel.selectGeneralTab(GeneralTab.HOME)
                        }
                    }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                if (showSiKramat) {
                    SiKramatScreen(
                        accountId = activeAccount.id,
                        accountName = activeAccount.displayName,
                        paidBillCount = paidBillCountByMe,
                        sentReportCount = sentReportCountByMe,
                        paidTodayCount = paidTodayCountByMe,
                        sentReportTodayCount = sentReportTodayCountByMe,
                        onClose = { showSiKramat = false }
                    )
                } else if (showMonitoring) {
                    MonitoringScreen(onClose = { showMonitoring = false })
                } else if (showCalculator) {
                    InstallmentCalculatorScreen()
                } else if (showTransferProof) {
                    TransferProofScreen(
                        rembugList = allRembug,
                        members = allMembers,
                        activeAccount = activeAccount,
                        appsScriptUrl = syncConfig.appsScriptUrl,
                        viewModel = transferProofViewModel
                    )
                } else if (showMemberReport) {
                    MemberReportScreen(
                        rembugList = allRembug,
                        members = allMembers,
                        activeAccount = activeAccount,
                        appsScriptUrl = syncConfig.appsScriptUrl,
                        onSaveBill = { memberId, memberCode, memberName, memberPhone,
                                       village, rembugName, dueDateMillis, notes, purpose ->
                            viewModel.saveBill(
                                memberId = memberId,
                                memberCode = memberCode,
                                memberName = memberName,
                                memberPhone = memberPhone,
                                village = village,
                                rembugName = rembugName,
                                purpose = purpose,
                                title = if (purpose == BillPurpose.KUNJUNGAN) {
                                    "Kunjungan • $memberName"
                                } else {
                                    "Tagihan • $memberName"
                                },
                                amount = 0L,
                                dueDateMillis = dueDateMillis,
                                reminderTimeMillis = dueDateMillis,
                                reminderEnabled = true,
                                notes = notes.ifBlank { "Janji dari report anggota" },
                                onSaved = { bill ->
                                    if (bill.reminderEnabled) {
                                        ReminderScheduler.scheduleBillReminder(context, bill)
                                    }
                                    viewModel.emitMessage(
                                        "Janji ${bill.memberName} menjadi jadwal " +
                                            bill.purpose.lowercase() + "."
                                    )
                                }
                            )
                        },
                        onMessage = { message -> viewModel.emitMessage(message) }
                    )
                } else if (isAdmin && showAdminChat) {
                    TeamChatScreen(
                        account = activeAccount,
                        messages = chatMessages,
                        isSyncing = isChatSyncing,
                        isSending = isSendingChat,
                        errorMessage = chatError,
                        showBackButton = true,
                        onBackClick = { showAdminChat = false },
                        onRefreshClick = { viewModel.refreshChat(silentIfFail = false) },
                        onSilentPoll = { viewModel.refreshChat(silentIfFail = true) },
                        onSendMessage = { text, onSent -> viewModel.sendChatMessage(text, onSent) },
                        onDeleteMessage = { msg -> viewModel.deleteChatMessage(msg) }
                    )
                } else if (isAdmin) {
                    when (adminTab) {
                        AdminTab.HOME -> HomeHubScreen(
                            displayName = activeAccount.displayName,
                            isAdmin = true,
                            roleSubtitle = "Admin • Kramat Inget",
                            bills = allBills,
                            rembugList = allRembug,
                            members = allMembers,
                            menuItems = homeMenuItems,
                            hasNotificationPermission = hasNotificationPermission,
                            isSyncing = isSyncing,
                            showQuickSyncAction = true,
                            onQuickSyncClick = { viewModel.triggerUpdateData() },
                            onRequestNotificationPermission = requestNotifPermission,
                            onOpenThemePicker = { showThemeDialog = true },
                            onSwitchAccountClick = { viewModel.switchAccount() },
                            onViewAllBillsClick = { viewModel.selectAdminTab(AdminTab.BILLS) },
                            onBillClick = { detailBillId = it.id },
                            onMarkPaidClick = { bill -> handleMarkBillPaid(bill, false) },
                            onWhatsAppClick = { bill -> whatsAppTargetBill = bill },
                            onCallClick = { bill -> ReminderScheduler.dialMember(context, bill.memberPhone) },
                            onPromiseClick = { bill -> promiseTargetBill = bill },
                            onRembugClick = { r ->
                                viewModel.setRembugSearchQuery(r.name)
                                viewModel.selectAdminTab(AdminTab.REMBUG)
                            },
                            onMemberClick = { mbr ->
                                viewModel.setMemberSearchQuery(mbr.fullName)
                                viewModel.selectAdminTab(AdminTab.MEMBERS)
                            },
                            onDialMember = { phone -> ReminderScheduler.dialMember(context, phone) },
                            homeCardStyle = appPrefs.homeCardStyle,
                            pendingSyncCount = pendingSyncCount
                        )
                        AdminTab.BILLS -> Column(Modifier.fillMaxSize()) {
                            JadwalSegmented(selesai = false) { viewModel.selectAdminTab(AdminTab.HISTORY) }
                            Box(Modifier.weight(1f)) {
                            BillsScreen(
                            bills = allBills,
                            selectedFilter = billFilter,
                            selectedSource = billSourceFilter,
                            searchQuery = billSearch,
                            dateRangeFilter = billDateRange,
                            isAdmin = true,
                            onFilterChange = viewModel::setBillFilter,
                            onSourceFilterChange = viewModel::setBillSourceFilter,
                            onSearchQueryChange = viewModel::setBillSearchQuery,
                            onDateRangeChange = viewModel::setBillDateRange,
                            onAddBillClick = { updateBillFormTarget(null, null); showBillForm = true },
                            onBillClick = { detailBillId = it.id },
                            onToggleReminder = { bill, enabled ->
                                viewModel.toggleBillReminder(bill, enabled)
                                val ownedByMe = bill.createdBy.trim().equals(activeAccount.displayName.trim(), ignoreCase = true)
                                if (ownedByMe) {
                                    if (enabled) ReminderScheduler.scheduleBillReminder(context, bill.copy(reminderEnabled = true))
                                    else ReminderScheduler.cancelBillReminder(context, bill.id)
                                }
                            },
                            isSyncing = isJadwalSyncing || isSyncing,
                            onRefreshClick = { viewModel.refreshJadwalLive(silentIfFail = false) }
                            )
                            }
                        }
                        AdminTab.HISTORY -> Column(Modifier.fillMaxSize()) {
                            JadwalSegmented(selesai = true) { viewModel.selectAdminTab(AdminTab.BILLS) }
                            Box(Modifier.weight(1f)) {
                            HistoriTagihScreen(
                            bills = allBills,
                            selectedFilter = historyFilter,
                            searchQuery = historySearch,
                            onFilterChange = viewModel::setHistoryFilter,
                            onSearchQueryChange = viewModel::setHistorySearchQuery,
                            onBillClick = { detailBillId = it.id },
                            onReopenClick = { bill ->
                                viewModel.reopenBill(bill) {}
                            }
                            )
                            }
                        }
                        AdminTab.REMBUG -> RembugScreen(
                            rembugList = allRembug,
                            members = allMembers,
                            bills = allBills,
                            isAdmin = true,
                            onAddRembug = { updateRembugFormTarget(null); showRembugForm = true },
                            onEditRembug = { updateRembugFormTarget(it); showRembugForm = true },
                            onDeleteRembug = { r ->
                                viewModel.deleteRembug(r) {
                                    ReminderScheduler.cancelRembugReminder(context, r.id)
                                }
                            },
                            onToggleReminder = { r, enabled ->
                                viewModel.toggleRembugReminder(r, enabled) {
                                    if (enabled) ReminderScheduler.scheduleRembugReminder(context, r.copy(reminderEnabled = true))
                                    else ReminderScheduler.cancelRembugReminder(context, r.id)
                                }
                            },
                            onDialMember = { phone -> ReminderScheduler.dialMember(context, phone) },
                            onAddMemberToRembug = { r ->
                                updateMemberFormTarget(null, r)
                                showMemberForm = true
                            },
                            onEditMember = { mbr ->
                                updateMemberFormTarget(mbr, null)
                                showMemberForm = true
                            },
                            onDeleteMember = { mbr ->
                                viewModel.deleteMember(mbr)
                            },
                            onCreateReminderForMember = { mbr ->
                                updateBillFormTarget(null, mbr)
                                showBillForm = true
                            },
                            externalSearchQuery = rembugSearch,
                            onExternalSearchQueryChange = viewModel::setRembugSearchQuery
                        )
                        AdminTab.MEMBERS -> MembersScreen(
                            rembugList = allRembug,
                            members = allMembers,
                            bills = allBills,
                            reports = memberReports,
                            proofs = transferProofs,
                            searchQuery = memberSearch,
                            isBusy = isBusy,
                            onSearchQueryChange = viewModel::setMemberSearchQuery,
                            onQuickAddMember = { fullName, village, rembug, onSaved ->
                                viewModel.saveMember(
                                    memberCode = "",
                                    fullName = fullName,
                                    phone = "",
                                    village = village,
                                    rembugId = rembug.id,
                                    rembugName = rembug.name,
                                    address = "",
                                    notes = "",
                                    onSaved = onSaved
                                )
                            },
                            onAddMemberClick = {
                                updateMemberFormTarget(null, null)
                                showMemberForm = true
                            },
                            onEditMemberClick = { mbr ->
                                updateMemberFormTarget(mbr, null)
                                showMemberForm = true
                            },
                            onDeleteMember = { mbr ->
                                viewModel.deleteMember(mbr)
                            },
                            onCreateBillForMember = { mbr ->
                                updateBillFormTarget(null, mbr)
                                showBillForm = true
                            }
                        )
                        AdminTab.DATABASE -> DatabaseScreen(
                            activeAccount = activeAccount,
                            accounts = accounts,
                            syncConfig = syncConfig,
                            syncLogs = syncLogs,
                            pendingSyncCount = pendingSyncCount,
                            isSyncing = isSyncing,
                            isBusy = isBusy,
                            hasNotificationPermission = hasNotificationPermission,
                            onRequestNotificationPermission = requestNotifPermission,
                            onUpdateDataClick = { viewModel.triggerUpdateData() },
                            onSaveOnlineSyncConfig = viewModel::saveOnlineSyncConfig,
                            onPushAllSchedules = { viewModel.pushAllSchedulesOnline() },
                            onSaveSpreadsheetUrl = viewModel::saveSpreadsheetUrl,
                            onSyncGoogleSheetsUrl = viewModel::fetchAndPreviewSheetsUrl,
                            onPickCsvFile = {
                                openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                            },
                            onPasteCsvSubmit = { raw ->
                                viewModel.previewCsvContent(raw, SyncSourceType.CSV_PASTE, "Tempel Manual")
                            },
                            onExportCsv = {
                                createCsvLauncher.launch("tagihku_export_${System.currentTimeMillis() / 1000}.csv")
                            },
                            onCopyTemplate = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Kramat Inget CSV Template", SpreadsheetParser.SAMPLE_TEMPLATE_CSV))
                                viewModel.emitMessage("Template CSV berhasil disalin.")
                            },
                            onExportJsonBackup = {
                                createJsonLauncher.launch("tagihku_database_admin.json")
                            },
                            onImportJsonBackup = {
                                openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onSaveNotificationSettings = { hour, minute, daysBefore, enabled ->
                                viewModel.updateAccountPreferences(
                                    accountId = activeAccount.id,
                                    reminderHour = hour,
                                    reminderMinute = minute,
                                    remindDaysBefore = daysBefore,
                                    dailySummaryEnabled = enabled
                                )
                            },
                            onReloadBundledData = { viewModel.reloadBundledDataset(context) },
                            onTestTagihanNotification = sendTestTagihan,
                            onTestKunjunganNotification = sendTestKunjungan,
                            onTestRembugNotification = sendTestRembug,
                            onDeleteAccount = viewModel::deleteAccount,
                            onSwitchAccount = { viewModel.switchAccount() },
                            onFeedback = viewModel::emitMessage,
                            activityLogs = activityLogs,
                            appLockEnabled = appPrefs.appLockEnabled,
                            appLockPinHash = appPrefs.appLockPinHash,
                            appLockPinSalt = appPrefs.appLockPinSalt,
                            onUpdateAppLock = { enabled, newHash, newSalt ->
                                AppPrefsStore.update(context) { current ->
                                    current.copy(
                                        appLockEnabled = enabled,
                                        appLockPinHash = newHash ?: if (enabled) current.appLockPinHash else "",
                                        appLockPinSalt = newSalt ?: if (enabled) current.appLockPinSalt else ""
                                    )
                                }
                                viewModel.logAppLockChange(enabled)
                            },
                            onClearActivityLogs = { viewModel.clearActivityLogs() },
                            onCheckNotificationsNow = {
                                if (!ReminderScheduler.hasNotificationPermission(context)) {
                                    requestNotifPermission()
                                    viewModel.emitMessage("Aktifkan izin notifikasi terlebih dahulu agar pesan muncul.")
                                } else {
                                    BackgroundSyncReceiver.triggerImmediateCheck(context)
                                    viewModel.refreshJadwalLive(silentIfFail = false)
                                    viewModel.refreshChat(silentIfFail = true)
                                    ReminderScheduler.scheduleNextBackgroundSync(context, appPrefs.bgSyncIntervalMinutes)
                                    viewModel.emitMessage("Pengecekan notifikasi langsung sedang berjalan...")
                                }
                            },
                            bgSyncIntervalMinutes = appPrefs.bgSyncIntervalMinutes,
                            lastBgSyncAtMillis = appPrefs.lastBgSyncAtMillis,
                            lastBgSyncSummary = appPrefs.lastBgSyncSummary,
                            onChangeBgSyncInterval = { mins ->
                                AppPrefsStore.update(context) { it.copy(bgSyncIntervalMinutes = mins) }
                                ReminderScheduler.scheduleNextBackgroundSync(context, mins)
                                viewModel.emitMessage("Cek notifikasi otomatis diatur tiap $mins menit.")
                            },
                            onSendInstantTestNotification = {
                                if (!ReminderScheduler.hasNotificationPermission(context)) {
                                    requestNotifPermission()
                                    viewModel.emitMessage("Notifikasi diblokir! Izinkan notifikasi di Pengaturan HP.")
                                } else {
                                    val ok = ReminderScheduler.showNotification(
                                        context = context,
                                        notificationId = 801_999,
                                        channelId = ReminderScheduler.CHANNEL_ADMIN_INCOMING_ID,
                                        title = "Tes Notifikasi Instan Berhasil",
                                        message = "Notifikasi Aplikasi Kramat Inget aktif dan siap menampilkan tagihan, kunjungan, dan chat baru.",
                                        type = ReminderScheduler.TYPE_ADMIN_INCOMING,
                                        forceStyle = NotificationDisplayStyle.DETAILED
                                    )
                                    viewModel.emitMessage(
                                        if (ok) "Tes notifikasi instan dikirim! Periksa bilah atas HP Anda."
                                        else "Gagal menampilkan notifikasi. Cek izin di Pengaturan HP."
                                    )
                                }
                            },
                            fcmStatusText = appPrefs.fcmStatusText,
                            fcmToken = appPrefs.fcmToken,
                            fcmTopicsText = appPrefs.fcmTopicsText,
                            onRefreshFcm = {
                                FcmTopicManager.syncForAccount(context, activeAccount)
                                viewModel.emitMessage("Mendaftarkan ulang perangkat ke FCM...")
                            },
                            onCopyFcmToken = {
                                if (appPrefs.fcmToken.isNotBlank()) {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("FCM Token", appPrefs.fcmToken))
                                    viewModel.emitMessage("Token FCM disalin!")
                                } else {
                                    viewModel.emitMessage("Token FCM belum tersedia.")
                                }
                            }
                        )
                    }
                } else {
                    when (generalTab) {
                        GeneralTab.HOME -> HomeHubScreen(
                            displayName = activeAccount.displayName,
                            isAdmin = false,
                            roleSubtitle = "Petugas • Kramat Inget",
                            bills = allBills,
                            rembugList = scopedRembug,
                            members = scopedMembers,
                            menuItems = homeMenuItems,
                            hasNotificationPermission = hasNotificationPermission,
                            isSyncing = isJadwalSyncing || isSyncing,
                            showQuickSyncAction = true,
                            onQuickSyncClick = { viewModel.refreshJadwalLive(silentIfFail = false) },
                            onRequestNotificationPermission = requestNotifPermission,
                            onOpenThemePicker = { showThemeDialog = true },
                            onSwitchAccountClick = { viewModel.switchAccount() },
                            onViewAllBillsClick = { viewModel.selectGeneralTab(GeneralTab.REMINDER) },
                            onBillClick = { detailBillId = it.id },
                            onMarkPaidClick = { bill -> handleMarkBillPaid(bill, false) },
                            onWhatsAppClick = { bill -> whatsAppTargetBill = bill },
                            onCallClick = { bill -> ReminderScheduler.dialMember(context, bill.memberPhone) },
                            onPromiseClick = { bill -> promiseTargetBill = bill },
                            onRembugClick = { r ->
                                viewModel.setRembugSearchQuery(r.name)
                                viewModel.selectGeneralTab(GeneralTab.REMBUG)
                            },
                            onMemberClick = { mbr ->
                                updateBillFormTarget(null, mbr)
                                showBillForm = true
                            },
                            onDialMember = { phone -> ReminderScheduler.dialMember(context, phone) },
                            pendingSyncCount = pendingSyncCount
                        )
                        GeneralTab.REMINDER -> Column(Modifier.fillMaxSize()) {
                            JadwalSegmented(selesai = false) { viewModel.selectGeneralTab(GeneralTab.HISTORY) }
                            Box(Modifier.weight(1f)) {
                            GeneralReminderHomeScreen(
                            account = activeAccount,
                            bills = allBills,
                            rembugList = scopedRembug,
                            syncConfig = syncConfig,
                            isSyncing = isJadwalSyncing || isSyncing,
                            hasNotificationPermission = hasNotificationPermission,
                            selectedFilter = billFilter,
                            searchQuery = billSearch,
                            dateRangeFilter = billDateRange,
                            onFilterChange = viewModel::setBillFilter,
                            onSearchQueryChange = viewModel::setBillSearchQuery,
                            onDateRangeChange = viewModel::setBillDateRange,
                            onRequestNotificationPermission = requestNotifPermission,
                            onUpdateDataClick = { viewModel.refreshJadwalLive(silentIfFail = false) },
                            onImportAdminFileClick = {
                                openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onToggleRembugReminder = { _, _ -> },
                            onBillClick = { detailBillId = it.id },
                            onMarkDoneClick = { bill -> handleMarkBillPaid(bill, false) },
                            onWhatsAppClick = { bill -> whatsAppTargetBill = bill },
                            onCallClick = { bill -> ReminderScheduler.dialMember(context, bill.memberPhone) },
                            onPromiseClick = { bill -> promiseTargetBill = bill },
                            onOpenThemePicker = { showThemeDialog = true },
                            onSwitchAccountClick = { viewModel.switchAccount() }
                            )
                            }
                        }
                        GeneralTab.HISTORY -> Column(Modifier.fillMaxSize()) {
                            JadwalSegmented(selesai = true) { viewModel.selectGeneralTab(GeneralTab.REMINDER) }
                            Box(Modifier.weight(1f)) {
                            HistoriTagihScreen(
                            bills = allBills,
                            selectedFilter = historyFilter,
                            searchQuery = historySearch,
                            onFilterChange = viewModel::setHistoryFilter,
                            onSearchQueryChange = viewModel::setHistorySearchQuery,
                            onBillClick = { detailBillId = it.id },
                            onReopenClick = { bill -> viewModel.reopenBill(bill) {} }
                            )
                            }
                        }
                        GeneralTab.REMBUG -> RembugScreen(
                            rembugList = scopedRembug,
                            members = scopedMembers,
                            bills = scopedBills,
                            isAdmin = false,
                            onAddRembug = {},
                            onEditRembug = { updateRembugFormTarget(it); showRembugForm = true },
                            onDeleteRembug = {},
                            onToggleReminder = { r, enabled ->
                                viewModel.toggleRembugReminder(r, enabled) {
                                    if (enabled) ReminderScheduler.scheduleRembugReminder(context, r.copy(reminderEnabled = true))
                                    else ReminderScheduler.cancelRembugReminder(context, r.id)
                                }
                            },
                            onDialMember = { phone -> ReminderScheduler.dialMember(context, phone) },
                            onCreateReminderForMember = { mbr ->
                                updateBillFormTarget(null, mbr)
                                showBillForm = true
                            },
                            externalSearchQuery = rembugSearch,
                            onExternalSearchQueryChange = viewModel::setRembugSearchQuery
                        )
                        GeneralTab.MEMBERS -> MembersScreen(
                            rembugList = scopedRembug,
                            members = scopedMembers,
                            bills = scopedBills,
                            reports = memberReports,
                            proofs = transferProofs,
                            searchQuery = memberSearch,
                            isBusy = isBusy,
                            onSearchQueryChange = viewModel::setMemberSearchQuery,
                            onQuickAddMember = { fullName, village, rembug, onSaved ->
                                viewModel.saveMember(
                                    memberCode = "",
                                    fullName = fullName,
                                    phone = "",
                                    village = village,
                                    rembugId = rembug.id,
                                    rembugName = rembug.name,
                                    address = "",
                                    notes = "",
                                    onSaved = onSaved
                                )
                            },
                            onAddMemberClick = {
                                updateMemberFormTarget(null, null)
                                showMemberForm = true
                            },
                            onEditMemberClick = { mbr ->
                                updateMemberFormTarget(mbr, null)
                                showMemberForm = true
                            },
                            onDeleteMember = { mbr ->
                                viewModel.deleteMember(mbr)
                            },
                            onCreateBillForMember = { mbr ->
                                updateBillFormTarget(null, mbr)
                                showBillForm = true
                            }
                        )
                        GeneralTab.CHAT -> TeamChatScreen(
                            account = activeAccount,
                            messages = chatMessages,
                            isSyncing = isChatSyncing,
                            isSending = isSendingChat,
                            errorMessage = chatError,
                            showBackButton = true,
                            onBackClick = { viewModel.selectGeneralTab(GeneralTab.HOME) },
                            onRefreshClick = { viewModel.refreshChat(silentIfFail = false) },
                            onSilentPoll = { viewModel.refreshChat(silentIfFail = true) },
                            onSendMessage = { text, onSent -> viewModel.sendChatMessage(text, onSent) },
                            onDeleteMessage = { msg -> viewModel.deleteChatMessage(msg) }
                        )
                        GeneralTab.ACCOUNT -> GeneralAccountScreen(
                            account = activeAccount,
                            rembugList = allRembug,
                            syncConfig = syncConfig,
                            pendingSyncCount = pendingSyncCount,
                            isSyncing = isSyncing,
                            isBusy = isBusy,
                            hasNotificationPermission = hasNotificationPermission,
                            onRequestNotificationPermission = requestNotifPermission,
                            onSavePreferences = { rf, hour, minute, daysBefore, enabled ->
                                viewModel.updateAccountPreferences(
                                    accountId = activeAccount.id,
                                    rembugFilter = rf,
                                    reminderHour = hour,
                                    reminderMinute = minute,
                                    remindDaysBefore = daysBefore,
                                    dailySummaryEnabled = enabled
                                )
                            },
                            onSaveOnlineSyncConfig = viewModel::saveOnlineSyncConfig,
                            onPushAllSchedules = { viewModel.pushAllSchedulesOnline() },
                            onTestTagihanNotification = sendTestTagihan,
                            onTestKunjunganNotification = sendTestKunjungan,
                            onTestRembugNotification = sendTestRembug,
                            onSaveSpreadsheetUrl = viewModel::saveSpreadsheetUrl,
                            onUpdateDataClick = { viewModel.triggerUpdateData() },
                            onImportJsonClick = {
                                openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onImportCsvClick = {
                                openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                            },
                            onSwitchAccountClick = { viewModel.switchAccount() },
                            onFeedback = viewModel::emitMessage
                        )
                    }
                }
            }
        }
    }

    // --- Modals ---
    if (showBillForm) {
        BillFormBottomSheet(
            editingBill = editingBill,
            preselectedMember = preselectedMember,
            members = scopedMembers.ifEmpty { allMembers },
            rembugList = scopedRembug.ifEmpty { allRembug },
            defaultReminderHour = activeAccount.reminderHour,
            defaultReminderMinute = activeAccount.reminderMinute,
            isBusy = isBusy,
            onDismiss = { showBillForm = false; updateBillFormTarget(null, null) },
            onSave = { existingId, existingStatus, memberId, memberCode, memberName, memberPhone, village, rembugName, purpose, title, amount, dueDateMillis, reminderTimeMillis, reminderEnabled, notes, source, recurrence ->
                viewModel.saveBill(
                    existingId = existingId,
                    existingStatus = existingStatus,
                    memberId = memberId,
                    memberCode = memberCode,
                    memberName = memberName,
                    memberPhone = memberPhone,
                    village = village,
                    rembugName = rembugName,
                    purpose = purpose,
                    title = title,
                    amount = amount,
                    dueDateMillis = dueDateMillis,
                    reminderTimeMillis = reminderTimeMillis,
                    reminderEnabled = reminderEnabled,
                    notes = notes,
                    source = source,
                    recurrence = recurrence
                ) { savedBill ->
                    val isOwnedByMe = savedBill.createdBy.trim().equals(activeAccount.displayName.trim(), ignoreCase = true)
                    if (isOwnedByMe) {
                        if (savedBill.reminderEnabled) ReminderScheduler.scheduleBillReminder(context, savedBill)
                        else ReminderScheduler.cancelBillReminder(context, savedBill.id)
                    }
                    showBillForm = false
                    updateBillFormTarget(null, null)
                }
            }
        )
    }

    detailBill?.let { bill ->
        val isBillOwnedByMe = bill.createdBy.trim().equals(activeAccount.displayName.trim(), ignoreCase = true)
        val canEditBill = isAdmin || isBillOwnedByMe
        BillDetailBottomSheet(
            bill = bill,
            canManage = canEditBill,
            canDelete = isAdmin,
            onDismiss = { detailBillId = null },
            onMarkPaid = { handleMarkBillPaid(bill, true) },
            onReopen = {
                viewModel.reopenBill(bill) { detailBillId = null }
            },
            onToggleReminder = { enabled ->
                viewModel.toggleBillReminder(bill, enabled)
                if (isBillOwnedByMe) {
                    if (enabled) ReminderScheduler.scheduleBillReminder(context, bill.copy(reminderEnabled = true))
                    else ReminderScheduler.cancelBillReminder(context, bill.id)
                }
            },
            onEdit = {
                if (canEditBill) {
                    detailBillId = null
                    updateBillFormTarget(bill, null)
                    showBillForm = true
                }
            },
            onDelete = {
                if (isAdmin) {
                    viewModel.deleteBill(bill) {
                        ReminderScheduler.cancelBillReminder(context, bill.id)
                        detailBillId = null
                    }
                }
            },
            onWhatsApp = {
                detailBillId = null
                whatsAppTargetBill = bill
            },
            onPromiseToPay = {
                detailBillId = null
                promiseTargetBill = bill
            },
            onDial = { ReminderScheduler.dialMember(context, bill.memberPhone) },
            onSendTestReminder = {
                val amountText = if (bill.amount > 0L) " • ${formatRupiah(bill.amount)}" else ""
                val ok = ReminderScheduler.showNotification(
                    context = context,
                    notificationId = bill.id.hashCode() and 0x7FFFFFFF,
                    channelId = ReminderScheduler.CHANNEL_BILLS_ID,
                    title = "Pengingat ${bill.parsedPurpose.label}: ${bill.memberName}",
                    message = "${bill.groupName}$amountText • Jadwal ${formatDateTime(bill.dueDateMillis)}",
                    openBillId = bill.id,
                    phone = bill.memberPhone
                )
                viewModel.emitMessage(
                    if (ok) "Notifikasi pengingat dikirim."
                    else "Aktifkan izin notifikasi terlebih dahulu."
                )
            }
        )
    }

    if (showMemberForm && isAdmin) {
        MemberFormBottomSheet(
            editingMember = editingMember,
            preselectedRembug = preselectedMemberRembug,
            rembugList = allRembug,
            isBusy = isBusy,
            onDismiss = { showMemberForm = false; updateMemberFormTarget(null, null) },
            onSave = { existingId, memberCode, fullName, phone, village, rembugId, rembugName, address, notes ->
                viewModel.saveMember(
                    existingId = existingId,
                    memberCode = memberCode,
                    fullName = fullName,
                    phone = phone,
                    village = village,
                    rembugId = rembugId,
                    rembugName = rembugName,
                    address = address,
                    notes = notes
                ) {
                    showMemberForm = false
                    updateMemberFormTarget(null, null)
                }
            }
        )
    }

    if (showRembugForm && (isAdmin || editingRembug != null)) {
        RembugFormBottomSheet(
            editingRembug = editingRembug,
            isBusy = isBusy,
            isScheduleOnly = !isAdmin,
            onDismiss = { showRembugForm = false; updateRembugFormTarget(null) },
            onSave = { existingId, code, name, village, meetingDay, meetingTime, location, leaderName, notes, reminderEnabled ->
                viewModel.saveRembug(
                    existingId = existingId,
                    code = code,
                    name = name,
                    village = village,
                    meetingDay = meetingDay,
                    meetingTime = meetingTime,
                    location = location,
                    leaderName = leaderName,
                    notes = notes,
                    reminderEnabled = reminderEnabled
                ) { saved ->
                    if (saved.reminderEnabled) ReminderScheduler.scheduleRembugReminder(context, saved)
                    else ReminderScheduler.cancelRembugReminder(context, saved.id)
                    showRembugForm = false
                    updateRembugFormTarget(null)
                }
            }
        )
    }

    importPreview?.let { preview ->
        ImportPreviewDialog(
            preview = preview,
            isBusy = isBusy,
            onDismiss = { viewModel.clearImportPreview() },
            onConfirm = {
                viewModel.commitPendingImport {
                    if (isAdmin) viewModel.selectAdminTab(AdminTab.BILLS)
                    else viewModel.selectGeneralTab(GeneralTab.REMINDER)
                }
            }
        )
    }

    if (showThemeDialog) {
        QuickThemePickerDialog(onDismiss = { showThemeDialog = false })
    }

    promiseTargetBill?.let { target ->
        PromiseToPayDialog(
            bill = target,
            onDismiss = { promiseTargetBill = null },
            onConfirm = { newDateMillis, note ->
                viewModel.reschedulePromiseToPay(
                    bill = target,
                    newDateMillis = newDateMillis,
                    promiseNote = note
                ) { updatedBill ->
                    val ownedByMe = updatedBill.createdBy.trim()
                        .equals(activeAccount.displayName.trim(), ignoreCase = true)
                    if (ownedByMe && updatedBill.reminderEnabled) {
                        ReminderScheduler.scheduleBillReminder(context, updatedBill)
                    }
                    promiseTargetBill = null
                }
            }
        )
    }

    whatsAppTargetBill?.let { target ->
        WhatsAppTemplateSheet(
            bill = target,
            activeUserName = activeAccount.displayName,
            onDismiss = { whatsAppTargetBill = null },
            onSend = { situation ->
                val ok = ReminderScheduler.openWhatsAppForSituation(
                    context = context,
                    bill = target,
                    situation = situation,
                    petugasName = activeAccount.displayName
                )
                whatsAppTargetBill = null
                if (!ok) viewModel.emitMessage("Pastikan WhatsApp terpasang atau atur nomor HP anggota.")
            }
        )
    }

    BillSaveSyncProgressDialog(
        state = billSaveSyncState,
        onDismiss = { viewModel.clearBillSaveSyncState() }
    )
}

/**
 * Bar navigasi bawah: solid, garis tepi tipis, bayangan kecil.
 * Isi di bawahnya tidak tembus terlihat agar label tetap terbaca.
 */
@Composable
private fun FloatingGlassNavBar(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val navSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val navBorderColor = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 2.dp,
                    shape = shape
                )
                .clip(shape)
                .background(navSurfaceColor)
                .border(
                    width = 1.dp,
                    color = navBorderColor,
                    shape = shape
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }
}

/** Item bottom navigation bergaya referensi: ikon + label ringkas. */
@Composable
private fun RowScope.BottomNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val itemShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(itemShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold
                else androidx.compose.ui.text.font.FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}
/** Tab Aktif/Selesai di layar Jadwal (menggabungkan Pengingat + Histori). */
@Composable
private fun JadwalSegmented(selesai: Boolean, onSwitch: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(false to "Aktif", true to "Selesai").forEach { (isSelesai, label) ->
            val selected = selesai == isSelesai
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) Color(0xFFFACC15) else Color.Transparent)
                    .clickable(enabled = !selected) { onSwitch() }
                    .padding(vertical = 9.dp)
                    .testTag(if (isSelesai) "jadwal_tab_selesai" else "jadwal_tab_aktif"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    ),
                    color = if (selected) Color(0xFF422006) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
