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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AccountRole
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.LocalAccount
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.SyncSourceType
import com.example.data.model.formatDateTime
import com.example.data.model.formatRupiah
import com.example.data.prefs.AppPrefsStore
import com.example.data.spreadsheet.SpreadsheetParser
import com.example.notifications.ReminderScheduler
import com.example.ui.components.BottomBar3DContainer
import com.example.ui.components.ChatUnreadBadge3D
import com.example.ui.components.QuickThemePickerDialog
import com.example.ui.components.raisedTile3D
import com.example.ui.viewmodel.AdminTab
import com.example.ui.viewmodel.GeneralTab
import com.example.ui.viewmodel.OfflineTagihKuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class NavItem(
    val key: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun MainAppScaffold(
    viewModel: OfflineTagihKuViewModel,
    activeAccount: LocalAccount,
    deepLinkBillId: String?,
    onDeepLinkConsumed: () -> Unit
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
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val historySearch by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val memberSearch by viewModel.memberSearchQuery.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatSyncing by viewModel.isChatSyncing.collectAsStateWithLifecycle()
    val isSendingChat by viewModel.isSendingChat.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isJadwalSyncing by viewModel.isJadwalSyncing.collectAsStateWithLifecycle()
    val jadwalSyncSeq by viewModel.jadwalSyncSeq.collectAsStateWithLifecycle()
    val pendingOpenBillId by viewModel.pendingOpenBillId.collectAsStateWithLifecycle()
    val chatReadMap by AppPrefsStore.chatReadTimestamps.collectAsStateWithLifecycle()

    // Apply optional Rembug filter for Akun Umum
    val rembugFilter = if (!isAdmin) activeAccount.rembugFilter.trim() else ""
    val scopedBills = remember(allBills, rembugFilter) {
        if (rembugFilter.isBlank()) allBills
        else allBills.filter { it.groupName.equals(rembugFilter, ignoreCase = true) }
    }
    val scopedRembug = remember(allRembug, rembugFilter) {
        if (rembugFilter.isBlank()) allRembug
        else allRembug.filter { it.name.equals(rembugFilter, ignoreCase = true) }
    }
    val scopedMembers = remember(allMembers, rembugFilter) {
        if (rembugFilter.isBlank()) allMembers
        else allMembers.filter { it.rembugName.equals(rembugFilter, ignoreCase = true) }
    }

    var hasNotificationPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        viewModel.emitMessage(
            if (granted) "Izin notifikasi aktif! Alarm tagihan, kunjungan & rembug siap."
            else "Izin notifikasi ditolak. Aktifkan lewat Pengaturan HP."
        )
    }

    // Modal state
    var showBillForm by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<Bill?>(null) }
    var preselectedMember by remember { mutableStateOf<Member?>(null) }
    var detailBillId by remember { mutableStateOf<String?>(null) }
    var showMemberForm by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<Member?>(null) }
    var preselectedMemberRembug by remember { mutableStateOf<Rembug?>(null) }
    var showRembugForm by remember { mutableStateOf(false) }
    var editingRembug by remember { mutableStateOf<Rembug?>(null) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAdminChat by remember { mutableStateOf(false) }
    val pendingSyncCount = remember(allBills) { allBills.count { it.syncPending } }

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

    // Silent background online sync on launch so team updates appear automatically
    LaunchedEffect(activeAccount.id) {
        if (syncConfig.autoSyncEnabled) {
            viewModel.triggerUpdateData(silentIfFail = true)
        }
    }

    // Real-time auto-polling of DATA JADWAL every 10s while viewing Pengingat/Beranda/Histori
    val shouldPollJadwal = if (isAdmin) {
        !showAdminChat && (adminTab == AdminTab.HOME || adminTab == AdminTab.BILLS || adminTab == AdminTab.HISTORY)
    } else {
        generalTab == GeneralTab.REMINDER || generalTab == GeneralTab.HISTORY
    }
    LaunchedEffect(activeAccount.id, shouldPollJadwal) {
        if (!shouldPollJadwal) return@LaunchedEffect
        viewModel.refreshJadwalLive(silentIfFail = true)
        while (true) {
            delay(10_000L)
            viewModel.refreshJadwalLive(silentIfFail = true)
        }
    }

    // Background polling of DATA CHAT every 15s when NOT inside TeamChatScreen so unread badge updates live
    LaunchedEffect(activeAccount.id, isViewingChat) {
        if (isViewingChat) return@LaunchedEffect
        viewModel.refreshChat(silentIfFail = true)
        while (true) {
            delay(15_000L)
            viewModel.refreshChat(silentIfFail = true)
        }
    }

    // Admin-only notification when new Tagihan / Kunjungan arrives from remote sync
    LaunchedEffect(jadwalSyncSeq, isAdmin, activeAccount.displayName) {
        if (!isAdmin || jadwalSyncSeq <= 0) return@LaunchedEffect
        val initialized = AppPrefsStore.isAdminSeenBillsInitialized(context)
        val currentIds = allBills.map { it.id }.toSet()
        if (!initialized) {
            AppPrefsStore.saveAdminSeenBillIds(context, currentIds)
            return@LaunchedEffect
        }
        val seenIds = AppPrefsStore.getAdminSeenBillIds(context)
        val newlyArrived = allBills.filter { bill ->
            bill.id !in seenIds &&
                !bill.syncPending &&
                bill.parsedStatus != BillStatus.PAID &&
                !bill.createdBy.equals(activeAccount.displayName, ignoreCase = true)
        }
        if (newlyArrived.isNotEmpty()) {
            ReminderScheduler.showAdminIncomingDataNotification(context, newlyArrived)
        }
        AppPrefsStore.saveAdminSeenBillIds(context, seenIds + currentIds)
    }

    LaunchedEffect(deepLinkBillId) {
        if (!deepLinkBillId.isNullOrBlank()) {
            viewModel.requestOpenBill(deepLinkBillId)
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(pendingOpenBillId, allBills) {
        val targetId = pendingOpenBillId
        if (!targetId.isNullOrBlank() && allBills.any { it.id == targetId }) {
            detailBillId = targetId
            viewModel.consumeOpenBill()
        }
    }

    // Keep local alarms (plus Admin 30-min advance alarms) in sync with Room data & active account preferences
    LaunchedEffect(allBills, scopedBills, scopedRembug, activeAccount) {
        ReminderScheduler.syncUpcomingBillAlarms(context, scopedBills)
        ReminderScheduler.syncAdminAdvanceBillAlarms(context, allBills, isAdmin)
        ReminderScheduler.clearAllRembugAlarms(context, scopedRembug)
        val pendingCount = scopedBills.count { it.effectiveStatus() != BillStatus.PAID }
        val overdueCount = scopedBills.count { it.effectiveStatus() == BillStatus.OVERDUE }
        ReminderScheduler.scheduleDailySummary(
            context = context,
            enabled = activeAccount.dailySummaryEnabled,
            hour = activeAccount.reminderHour,
            minute = activeAccount.reminderMinute,
            pendingCount = pendingCount,
            overdueCount = overdueCount
        )
    }

    // Back handler returns to root tab first
    if (isAdmin && showAdminChat) {
        BackHandler { showAdminChat = false }
    } else if (isAdmin && adminTab != AdminTab.HOME) {
        BackHandler { viewModel.selectAdminTab(AdminTab.HOME) }
    } else if (!isAdmin && generalTab != GeneralTab.REMINDER) {
        BackHandler { viewModel.selectGeneralTab(GeneralTab.REMINDER) }
    }

    val requestNotifPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = true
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

    val navItems = remember(isAdmin) {
        if (isAdmin) {
            listOf(
                NavItem(AdminTab.HOME.name, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
                NavItem(AdminTab.BILLS.name, R.string.nav_bills, Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive, "nav_bills"),
                NavItem(AdminTab.MEMBERS.name, R.string.nav_members, Icons.Filled.PersonAdd, Icons.Outlined.PersonAdd, "nav_members"),
                NavItem(AdminTab.REMBUG.name, R.string.nav_rembug, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_rembug"),
                NavItem(AdminTab.HISTORY.name, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History, "nav_history"),
                NavItem(AdminTab.DATABASE.name, R.string.nav_database, Icons.Filled.CloudSync, Icons.Outlined.CloudSync, "nav_database")
            )
        } else {
            listOf(
                NavItem(GeneralTab.REMINDER.name, R.string.nav_reminder, Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive, "nav_reminder"),
                NavItem(GeneralTab.HISTORY.name, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History, "nav_history"),
                NavItem(GeneralTab.REMBUG.name, R.string.nav_rembug, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_rembug"),
                NavItem(GeneralTab.CHAT.name, R.string.nav_chat, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chat"),
                NavItem(GeneralTab.ACCOUNT.name, R.string.nav_account, Icons.Filled.Person, Icons.Outlined.Person, "nav_account")
            )
        }
    }

    val currentNavKey = if (isAdmin) adminTab.name else generalTab.name
    val onSelectNav: (String) -> Unit = { key ->
        if (isAdmin) viewModel.selectAdminTab(AdminTab.valueOf(key))
        else viewModel.selectGeneralTab(GeneralTab.valueOf(key))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !(isAdmin && showAdminChat)) {
                    BottomBar3DContainer {
                        NavigationBar(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentNavKey == item.key
                                val showChatBadge = item.key == GeneralTab.CHAT.name && unreadChatCount > 0
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectNav(item.key) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (showChatBadge) {
                                                    ChatUnreadBadge3D(
                                                        count = unreadChatCount,
                                                        compact = true
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            style = if (navItems.size >= 6) {
                                                MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                            } else {
                                                MaterialTheme.typography.labelMedium
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag(item.testTag)
                                )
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
                if (isAdmin && !showAdminChat) {
                    when (adminTab) {
                        AdminTab.HOME, AdminTab.BILLS -> ExtendedFloatingActionButton(
                            onClick = { editingBill = null; preselectedMember = null; showBillForm = true },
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
                            onClick = { editingRembug = null; showRembugForm = true },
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
                } else if (!isAdmin && generalTab == GeneralTab.REMINDER) {
                    ExtendedFloatingActionButton(
                        onClick = { editingBill = null; preselectedMember = null; showBillForm = true },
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
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentNavKey == item.key
                            val showChatBadge = item.key == GeneralTab.CHAT.name && unreadChatCount > 0
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectNav(item.key) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (showChatBadge) {
                                                ChatUnreadBadge3D(
                                                    count = unreadChatCount,
                                                    compact = true
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isAdmin && showAdminChat) {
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
                            AdminTab.HOME -> AdminDashboardScreen(
                                displayName = activeAccount.displayName,
                                bills = allBills,
                                memberCount = allMembers.size,
                                rembugCount = allRembug.size,
                                syncConfig = syncConfig,
                                isSyncing = isSyncing,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = requestNotifPermission,
                                onUpdateDataClick = { viewModel.triggerUpdateData() },
                                onOpenThemePicker = { showThemeDialog = true },
                                onSwitchAccountClick = { viewModel.switchAccount() },
                                onAddBillClick = { editingBill = null; preselectedMember = null; showBillForm = true },
                                onAddRembugClick = { editingRembug = null; showRembugForm = true },
                                onImportSpreadsheetClick = { viewModel.selectAdminTab(AdminTab.DATABASE) },
                                onViewAllBillsClick = { viewModel.selectAdminTab(AdminTab.BILLS) },
                                onBillClick = { detailBillId = it.id },
                                onMarkPaidClick = { bill ->
                                    viewModel.markBillPaid(bill) {
                                        ReminderScheduler.cancelBillReminder(context, bill.id)
                                    }
                                },
                                onWhatsAppClick = { bill ->
                                    val ok = ReminderScheduler.openWhatsAppReminder(context, bill, activeAccount.displayName)
                                    if (!ok) viewModel.emitMessage("Pastikan WhatsApp terpasang atau atur nomor HP anggota.")
                                },
                                latestChatMessage = chatMessages.lastOrNull(),
                                unreadChatCount = unreadChatCount,
                                onOpenChatClick = { showAdminChat = true }
                            )
                            AdminTab.BILLS -> BillsScreen(
                                bills = allBills,
                                selectedFilter = billFilter,
                                selectedSource = billSourceFilter,
                                searchQuery = billSearch,
                                isAdmin = true,
                                onFilterChange = viewModel::setBillFilter,
                                onSourceFilterChange = viewModel::setBillSourceFilter,
                                onSearchQueryChange = viewModel::setBillSearchQuery,
                                onAddBillClick = { editingBill = null; preselectedMember = null; showBillForm = true },
                                onBillClick = { detailBillId = it.id },
                                onToggleReminder = { bill, enabled ->
                                    viewModel.toggleBillReminder(bill, enabled)
                                    if (enabled) ReminderScheduler.scheduleBillReminder(context, bill.copy(reminderEnabled = true))
                                    else ReminderScheduler.cancelBillReminder(context, bill.id)
                                },
                                isSyncing = isJadwalSyncing || isSyncing,
                                onRefreshClick = { viewModel.refreshJadwalLive(silentIfFail = false) }
                            )
                            AdminTab.HISTORY -> HistoriTagihScreen(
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
                            AdminTab.REMBUG -> RembugScreen(
                                rembugList = allRembug,
                                members = allMembers,
                                bills = allBills,
                                isAdmin = true,
                                onAddRembug = { editingRembug = null; showRembugForm = true },
                                onEditRembug = { editingRembug = it; showRembugForm = true },
                                onDeleteRembug = { r ->
                                    viewModel.deleteRembug(r) {
                                        ReminderScheduler.cancelRembugReminder(context, r.id)
                                    }
                                },
                                onToggleReminder = { _, _ -> },
                                onDialMember = { phone -> ReminderScheduler.dialMember(context, phone) },
                                onAddMemberToRembug = { r ->
                                    editingMember = null
                                    preselectedMemberRembug = r
                                    showMemberForm = true
                                },
                                onEditMember = { mbr ->
                                    editingMember = mbr
                                    preselectedMemberRembug = null
                                    showMemberForm = true
                                },
                                onDeleteMember = { mbr ->
                                    viewModel.deleteMember(mbr)
                                },
                                onCreateReminderForMember = { mbr ->
                                    editingBill = null
                                    preselectedMember = mbr
                                    showBillForm = true
                                }
                            )
                            AdminTab.MEMBERS -> MembersScreen(
                                rembugList = allRembug,
                                members = allMembers,
                                bills = allBills,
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
                                    editingMember = null
                                    preselectedMemberRembug = null
                                    showMemberForm = true
                                },
                                onEditMemberClick = { mbr ->
                                    editingMember = mbr
                                    preselectedMemberRembug = null
                                    showMemberForm = true
                                },
                                onDeleteMember = { mbr ->
                                    viewModel.deleteMember(mbr)
                                },
                                onCreateBillForMember = { mbr ->
                                    editingBill = null
                                    preselectedMember = mbr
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
                                onFeedback = viewModel::emitMessage
                            )
                        }
                    } else {
                        when (generalTab) {
                            GeneralTab.REMINDER -> GeneralReminderHomeScreen(
                                account = activeAccount,
                                bills = allBills,
                                rembugList = scopedRembug,
                                syncConfig = syncConfig,
                                isSyncing = isJadwalSyncing || isSyncing,
                                hasNotificationPermission = hasNotificationPermission,
                                selectedFilter = billFilter,
                                searchQuery = billSearch,
                                onFilterChange = viewModel::setBillFilter,
                                onSearchQueryChange = viewModel::setBillSearchQuery,
                                onRequestNotificationPermission = requestNotifPermission,
                                onUpdateDataClick = { viewModel.refreshJadwalLive(silentIfFail = false) },
                                onImportAdminFileClick = {
                                    openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onToggleRembugReminder = { _, _ -> },
                                onBillClick = { detailBillId = it.id },
                                onMarkDoneClick = { bill ->
                                    viewModel.markBillPaid(bill) {
                                        ReminderScheduler.cancelBillReminder(context, bill.id)
                                    }
                                },
                                onWhatsAppClick = { bill ->
                                    val ok = ReminderScheduler.openWhatsAppReminder(context, bill, activeAccount.displayName)
                                    if (!ok) viewModel.emitMessage("Pastikan WhatsApp terpasang atau atur nomor HP anggota.")
                                },
                                onOpenThemePicker = { showThemeDialog = true },
                                onSwitchAccountClick = { viewModel.switchAccount() }
                            )
                            GeneralTab.HISTORY -> HistoriTagihScreen(
                                bills = allBills,
                                selectedFilter = historyFilter,
                                searchQuery = historySearch,
                                onFilterChange = viewModel::setHistoryFilter,
                                onSearchQueryChange = viewModel::setHistorySearchQuery,
                                onBillClick = { detailBillId = it.id },
                                onReopenClick = { bill -> viewModel.reopenBill(bill) {} }
                            )
                            GeneralTab.REMBUG -> RembugScreen(
                                rembugList = scopedRembug,
                                members = scopedMembers,
                                bills = scopedBills,
                                isAdmin = false,
                                onAddRembug = {},
                                onEditRembug = {},
                                onDeleteRembug = {},
                                onToggleReminder = { _, _ -> },
                                onDialMember = { phone -> ReminderScheduler.dialMember(context, phone) },
                                onCreateReminderForMember = { mbr ->
                                    editingBill = null
                                    preselectedMember = mbr
                                    showBillForm = true
                                }
                            )
                            GeneralTab.CHAT -> TeamChatScreen(
                                account = activeAccount,
                                messages = chatMessages,
                                isSyncing = isChatSyncing,
                                isSending = isSendingChat,
                                errorMessage = chatError,
                                showBackButton = false,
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
            onDismiss = { showBillForm = false; editingBill = null; preselectedMember = null },
            onSave = { existingId, existingStatus, memberId, memberCode, memberName, memberPhone, village, rembugName, purpose, title, amount, dueDateMillis, reminderTimeMillis, reminderEnabled, notes, source ->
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
                    source = source
                ) { savedBill ->
                    if (savedBill.reminderEnabled) ReminderScheduler.scheduleBillReminder(context, savedBill)
                    else ReminderScheduler.cancelBillReminder(context, savedBill.id)
                    showBillForm = false
                    editingBill = null
                    preselectedMember = null
                }
            }
        )
    }

    detailBill?.let { bill ->
        BillDetailBottomSheet(
            bill = bill,
            canManage = true,
            onDismiss = { detailBillId = null },
            onMarkPaid = {
                viewModel.markBillPaid(bill) {
                    ReminderScheduler.cancelBillReminder(context, bill.id)
                    detailBillId = null
                }
            },
            onReopen = {
                viewModel.reopenBill(bill) { detailBillId = null }
            },
            onToggleReminder = { enabled ->
                viewModel.toggleBillReminder(bill, enabled)
                if (enabled) ReminderScheduler.scheduleBillReminder(context, bill.copy(reminderEnabled = true))
                else ReminderScheduler.cancelBillReminder(context, bill.id)
            },
            onEdit = {
                detailBillId = null
                editingBill = bill
                preselectedMember = null
                showBillForm = true
            },
            onDelete = {
                viewModel.deleteBill(bill) {
                    ReminderScheduler.cancelBillReminder(context, bill.id)
                    detailBillId = null
                }
            },
            onWhatsApp = {
                val ok = ReminderScheduler.openWhatsAppReminder(context, bill, activeAccount.displayName)
                if (!ok) viewModel.emitMessage("Pastikan WhatsApp terpasang atau atur nomor HP anggota.")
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
            onDismiss = { showMemberForm = false; editingMember = null; preselectedMemberRembug = null },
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
                    editingMember = null
                    preselectedMemberRembug = null
                }
            }
        )
    }

    if (showRembugForm && isAdmin) {
        RembugFormBottomSheet(
            editingRembug = editingRembug,
            isBusy = isBusy,
            onDismiss = { showRembugForm = false; editingRembug = null },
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
                    reminderEnabled = false
                ) { saved ->
                    ReminderScheduler.cancelRembugReminder(context, saved.id)
                    showRembugForm = false
                    editingRembug = null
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
}
