package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import com.example.ui.theme.glassSheetContainerColor
import com.example.ui.theme.glassSheetScrimColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.LocalAccount
import com.example.data.model.Rembug
import com.example.data.model.SyncConfig
import com.example.data.model.computeNextRembugMeetingMillis
import com.example.data.model.formatShortDate
import com.example.data.model.formatTimeHM
import com.example.ui.components.Card3D
import com.example.ui.components.DateRangeFilterChipRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IconOrb3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.NotificationTestSettingsCard
import com.example.ui.components.OnlineSyncSettingsCard
import com.example.ui.components.Pill3D
import com.example.ui.components.PrintHeaderSettingsCard
import com.example.ui.components.WidgetStyleSettingsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagihKuSearchBar
import com.example.ui.components.ThemePickerCard
import com.example.ui.components.WhatsAppSettingsCard
import com.example.ui.components.buildDateGroups
import com.example.ui.components.dateGroupedItems
import com.example.ui.components.rememberExpandedDays
import com.example.ui.components.matchesBillFilter
import com.example.ui.viewmodel.BillFilter
import com.example.ui.viewmodel.DateRangeFilter

@Composable
fun GeneralReminderHomeScreen(
    account: LocalAccount,
    bills: List<Bill>,
    rembugList: List<Rembug>,
    syncConfig: SyncConfig,
    isSyncing: Boolean,
    hasNotificationPermission: Boolean,
    selectedFilter: BillFilter,
    searchQuery: String,
    dateRangeFilter: DateRangeFilter = DateRangeFilter(),
    onFilterChange: (BillFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onDateRangeChange: (DateRangeFilter) -> Unit = {},
    onRequestNotificationPermission: () -> Unit,
    onUpdateDataClick: () -> Unit,
    onImportAdminFileClick: () -> Unit,
    onToggleRembugReminder: (Rembug, Boolean) -> Unit,
    onBillClick: (Bill) -> Unit,
    onMarkDoneClick: (Bill) -> Unit,
    onWhatsAppClick: (Bill) -> Unit,
    onCallClick: ((Bill) -> Unit)? = null,
    onPromiseClick: ((Bill) -> Unit)? = null,
    onOpenThemePicker: () -> Unit,
    onSwitchAccountClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val generalFilters = remember {
        listOf(
            BillFilter.ALL,
            BillFilter.OVERDUE,
            BillFilter.TODAY,
            BillFilter.UPCOMING,
            BillFilter.PRONE_DELAY
        )
    }
    var onlyMyRembug by remember { mutableStateOf(false) }
    val filteredBills = remember(bills, selectedFilter, searchQuery, onlyMyRembug, account.rembugFilter, dateRangeFilter) {
        val now = System.currentTimeMillis()
        val q = searchQuery.trim().lowercase()
        val rf = account.rembugFilter.trim()
        bills.filter { bill ->
            val isPlaceholderWaiting = bill.parsedSource == com.example.data.model.BillSource.SPREADSHEET &&
                bill.id.startsWith("gs_") &&
                bill.createdBy.isBlank() &&
                bill.amount <= 0L
            if (isPlaceholderWaiting) return@filter false
            val matchRembugScope = !onlyMyRembug || com.example.data.model.matchesRembugFilter(bill.groupName, rf)
            val matchStatusAndDate = matchesBillFilter(
                bill = bill,
                filter = selectedFilter,
                dateRange = dateRangeFilter,
                nowMillis = now
            )
            val matchQuery = q.isEmpty() ||
                bill.memberName.lowercase().contains(q) ||
                bill.groupName.lowercase().contains(q) ||
                bill.title.lowercase().contains(q) ||
                bill.createdBy.lowercase().contains(q)
            matchRembugScope && matchStatusAndDate && matchQuery
        }.sortedBy { it.dueDateMillis }
    }

    // Daftar pengingat dikelompokkan per tanggal jatuh tempo lebih dulu, jadi
    // nama anggota tidak langsung terlihat. Urutan tetap dari yang paling dekat.
    val billGroups = remember(filteredBills) {
        buildDateGroups(filteredBills, newestFirst = false) { it.dueDateMillis }
    }
    val expandedDays = rememberExpandedDays()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact live-sync header bar (greeting & account switcher live on HomeHubScreen)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Pill3D(
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    elevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Mode Pengingat",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Pengingat Tim • Live",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                IconButton(
                    onClick = onUpdateDataClick,
                    enabled = !isSyncing,
                    modifier = Modifier.testTag("general_refresh_bills_button")
                ) {
                    IconOrb3D(
                        baseColor = MaterialTheme.colorScheme.primaryContainer,
                        size = 40.dp,
                        elevation = 5.dp
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Muat ulang pengingat",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!hasNotificationPermission) {
            item {
                NotificationPermissionCard(onRequestPermission = onRequestNotificationPermission)
            }
        }

        if (account.rembugFilter.isNotBlank()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !onlyMyRembug,
                        onClick = { onlyMyRembug = false },
                        label = { Text("Semua Akun") }
                    )
                    FilterChip(
                        selected = onlyMyRembug,
                        onClick = { onlyMyRembug = true },
                        label = { Text("Rembug: ${com.example.data.model.formatRembugFilterShortLabel(account.rembugFilter)}") }
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Daftar Pengingat Aktif",
                subtitle = "${filteredBills.size} pengingat dari semua akun (Real-time)"
            )
        }

        item {
            TagihKuSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Cari anggota, rembug, atau petugas",
                modifier = Modifier.testTag("general_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                generalFilters.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("general_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        item {
            DateRangeFilterChipRow(
                dateRange = dateRangeFilter,
                onDateRangeChange = onDateRangeChange
            )
        }

        if (filteredBills.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (bills.isEmpty()) stringResource(R.string.empty_bills_title)
                    else "Tidak Ada Pengingat",
                    description = if (bills.isEmpty())
                        "Belum ada pengingat yang diinput. Tekan tombol + untuk menambah atau tekan Update Data di tab Akun."
                    else "Semua pengingat pada filter ini sudah selesai.",
                    actionLabel = null,
                    onAction = null
                )
            }
        } else {
            dateGroupedItems(
                highlightPast = true,
                groups = billGroups,
                expandedDays = expandedDays,
                onToggle = { day -> expandedDays[day] = expandedDays[day] != true },
                itemKey = { it.id }
            ) { bill ->
                UrgentBillCard(
                    bill = bill,
                    showMarkPaid = true,
                    onClick = { onBillClick(bill) },
                    onMarkPaid = { onMarkDoneClick(bill) },
                    onWhatsApp = { onWhatsAppClick(bill) },
                    onCallClick = onCallClick?.let { cb -> { cb(bill) } },
                    onPromiseClick = onPromiseClick?.let { cb -> { cb(bill) } }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

private enum class AccountSettingSheet {
    THEME,
    PRINT_HEADER,
    WIDGET_STYLE,
    SYNC,
    REMINDER,
    WHATSAPP,
    NOTIFICATION_TEST,
    UPDATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralAccountScreen(
    account: LocalAccount,
    rembugList: List<Rembug>,
    syncConfig: SyncConfig,
    pendingSyncCount: Int = 0,
    isSyncing: Boolean,
    isBusy: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSavePreferences: (rembugFilter: String, hour: Int, minute: Int, daysBefore: Int, enabled: Boolean) -> Unit,
    onSaveOnlineSyncConfig: (spreadsheetId: String, appsScriptUrl: String, autoSyncEnabled: Boolean) -> Unit,
    onPushAllSchedules: () -> Unit,
    onTestTagihanNotification: () -> Unit,
    onTestKunjunganNotification: () -> Unit,
    onTestRembugNotification: () -> Unit,
    onSaveSpreadsheetUrl: (String) -> Unit,
    onUpdateDataClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onImportCsvClick: () -> Unit,
    onSwitchAccountClick: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val updateState by com.example.update.AppUpdateController.state.collectAsStateWithLifecycle()
    val installedVersion = remember { com.example.update.AppUpdateManager.getInstalledVersionName(context) }
    val isCheckingUpdate = updateState is com.example.update.AppUpdateState.Checking
    val updateSubtitle = remember(updateState, installedVersion) {
        when (val st = updateState) {
            is com.example.update.AppUpdateState.Checking -> "Memeriksa pembaruan di GitHub..."
            is com.example.update.AppUpdateState.UpdateAvailable -> "Versi baru v${st.release.versionName} tersedia!"
            is com.example.update.AppUpdateState.Downloading -> {
                val pct = st.progress?.let { "${(it * 100f).toInt()}%" } ?: "..."
                "Mengunduh v${st.release.versionName} ($pct)"
            }
            is com.example.update.AppUpdateState.ReadyToInstall -> "v${st.release.versionName} siap dipasang"
            is com.example.update.AppUpdateState.UpToDate -> "v$installedVersion • Sudah terbaru"
            is com.example.update.AppUpdateState.Error -> "v$installedVersion • Ketuk untuk coba lagi"
            else -> "v$installedVersion • Cek update GitHub"
        }
    }

    var rembugFilter by remember { mutableStateOf(account.rembugFilter) }
    var showRembugPicker by remember { mutableStateOf(false) }
    var dailyEnabled by remember { mutableStateOf(account.dailySummaryEnabled) }
    var reminderHour by remember { mutableIntStateOf(account.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(account.reminderMinute) }
    var remindDaysBefore by remember { mutableIntStateOf(account.remindDaysBefore) }
    var sheetUrl by remember { mutableStateOf(syncConfig.spreadsheetUrl) }
    var activeSheet by remember { mutableStateOf<AccountSettingSheet?>(null) }

    LaunchedEffect(account.id, account.rembugFilter, account.reminderHour, account.reminderMinute, account.remindDaysBefore, account.dailySummaryEnabled) {
        rembugFilter = account.rembugFilter
        dailyEnabled = account.dailySummaryEnabled
        reminderHour = account.reminderHour
        reminderMinute = account.reminderMinute
        remindDaysBefore = account.remindDaysBefore
    }

    LaunchedEffect(syncConfig.spreadsheetUrl) {
        if (sheetUrl.isBlank() && syncConfig.spreadsheetUrl.isNotBlank()) {
            sheetUrl = syncConfig.spreadsheetUrl
        }
    }

    val reminderSubtitle = remember(dailyEnabled, reminderHour, reminderMinute, remindDaysBefore, rembugFilter) {
        val status = if (dailyEnabled) "Aktif ${formatTimeHM(reminderHour, reminderMinute)}" else "Nonaktif"
        val daysText = if (remindDaysBefore == 0) "Hari H" else "H-$remindDaysBefore"
        val scope = com.example.data.model.formatRembugFilterShortLabel(rembugFilter)
        "$status • $daysText • $scope"
    }
    val syncSubtitle = remember(isSyncing, pendingSyncCount) {
        when {
            isSyncing -> "Sedang menyinkronkan data..."
            pendingSyncCount > 0 -> "$pendingSyncCount data menunggu kirim online"
            else -> "Tarik pembaruan jadwal terbaru"
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Pilih menu setelan di bawah untuk mengatur aplikasi dengan rapi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Profile Summary Card
        item {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                elevation = 9.dp,
                lipDepth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InitialsAvatar(name = account.displayName)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(account.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "@${account.username} • Akun Umum (Lokal HP)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Pill3D(
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        elevation = 3.dp
                    ) {
                        Text(
                            text = "Aktif",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Group 1: Tampilan & Data
        item {
            SettingsGroupSectionTitle("Tampilan & Data")
            Spacer(modifier = Modifier.height(6.dp))
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                elevation = 7.dp,
                lipDepth = 2.5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsListRow(
                        icon = Icons.Filled.Palette,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                        title = "Tema Warna Aplikasi",
                        subtitle = "Pilih tampilan warna favorit aplikasi",
                        onClick = { activeSheet = AccountSettingSheet.THEME },
                        modifier = Modifier.testTag("settings_row_theme")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    run {
                        val lapanganContext = androidx.compose.ui.platform.LocalContext.current
                        val lapanganPrefs by com.example.data.prefs.AppPrefsStore.state
                            .collectAsStateWithLifecycle()
                        SettingsListRow(
                            icon = Icons.Filled.Palette,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainer = MaterialTheme.colorScheme.primaryContainer,
                            title = "Mode Lapangan (Teks Besar)",
                            subtitle = if (lapanganPrefs.lapanganMode) "Aktif • teks 18% lebih besar" else "Nonaktif • ketuk untuk mengaktifkan",
                            onClick = {
                                com.example.data.prefs.AppPrefsStore.update(lapanganContext) {
                                    it.copy(lapanganMode = !it.lapanganMode)
                                }
                            },
                            modifier = Modifier.testTag("settings_row_lapangan")
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    run {
                        val kopPrefs by com.example.data.prefs.AppPrefsStore.state
                            .collectAsStateWithLifecycle()
                        SettingsListRow(
                            icon = Icons.Filled.Print,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainer = MaterialTheme.colorScheme.primaryContainer,
                            title = "Nama Kop Cetak",
                            subtitle = kopPrefs.printHeaderName,
                            onClick = { activeSheet = AccountSettingSheet.PRINT_HEADER },
                            modifier = Modifier.testTag("settings_row_print_header")
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    run {
                        val widgetPrefs by com.example.data.prefs.AppPrefsStore.state
                            .collectAsStateWithLifecycle()
                        SettingsListRow(
                            icon = Icons.Filled.Palette,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainer = MaterialTheme.colorScheme.primaryContainer,
                            title = "Gaya Widget",
                            subtitle = widgetPrefs.widgetStyle.label,
                            onClick = { activeSheet = AccountSettingSheet.WIDGET_STYLE },
                            modifier = Modifier.testTag("settings_row_widget_style")
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    SettingsListRow(
                        icon = Icons.Filled.CloudSync,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconContainer = MaterialTheme.colorScheme.primaryContainer,
                        title = "Sinkronisasi & Update Data",
                        subtitle = syncSubtitle,
                        showLoading = isSyncing,
                        onClick = { activeSheet = AccountSettingSheet.SYNC },
                        modifier = Modifier.testTag("settings_row_sync")
                    )
                }
            }
        }

        // Group 2: Pengingat & Notifikasi
        item {
            SettingsGroupSectionTitle("Pengingat & Notifikasi")
            Spacer(modifier = Modifier.height(6.dp))
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                elevation = 7.dp,
                lipDepth = 2.5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsListRow(
                        icon = Icons.Filled.Schedule,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconContainer = MaterialTheme.colorScheme.primaryContainer,
                        title = "Pengingat Harian & Filter Rembug",
                        subtitle = reminderSubtitle,
                        onClick = { activeSheet = AccountSettingSheet.REMINDER },
                        modifier = Modifier.testTag("settings_row_reminder")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    SettingsListRow(
                        icon = Icons.Filled.Chat,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        title = "Template Chat WhatsApp",
                        subtitle = "Atur format pesan pengingat untuk anggota",
                        onClick = { activeSheet = AccountSettingSheet.WHATSAPP },
                        modifier = Modifier.testTag("settings_row_whatsapp")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    SettingsListRow(
                        icon = Icons.Filled.NotificationsActive,
                        iconTint = if (hasNotificationPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        iconContainer = if (hasNotificationPermission) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                        title = "Suara, Gaya & Tes Notifikasi",
                        subtitle = if (hasNotificationPermission) "Izin aktif • Ketuk untuk uji notifikasi"
                        else "Izin belum aktif • Ketuk untuk mengaktifkan",
                        onClick = { activeSheet = AccountSettingSheet.NOTIFICATION_TEST },
                        modifier = Modifier.testTag("settings_row_notification_test")
                    )
                }
            }
        }

        // Group 3: Aplikasi & Akun
        item {
            SettingsGroupSectionTitle("Aplikasi & Akun")
            Spacer(modifier = Modifier.height(6.dp))
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                elevation = 7.dp,
                lipDepth = 2.5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsListRow(
                        icon = Icons.Filled.SystemUpdate,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconContainer = MaterialTheme.colorScheme.primaryContainer,
                        title = "Pembaruan Aplikasi",
                        subtitle = updateSubtitle,
                        showLoading = isCheckingUpdate,
                        onClick = { activeSheet = AccountSettingSheet.UPDATE },
                        modifier = Modifier.testTag("settings_row_update")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    SettingsListRow(
                        icon = Icons.Filled.SwapHoriz,
                        iconTint = MaterialTheme.colorScheme.error,
                        iconContainer = MaterialTheme.colorScheme.errorContainer,
                        title = "Ganti Akun / Kembali ke Layar Akun",
                        subtitle = "Beralih ke akun petugas lain di perangkat ini",
                        onClick = onSwitchAccountClick,
                        modifier = Modifier.testTag("general_switch_account_screen_button")
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    // Bottom sheets for each setting row
    activeSheet?.let { sheet ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState,
            containerColor = glassSheetContainerColor(),
            scrimColor = glassSheetScrimColor()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (sheet) {
                    AccountSettingSheet.THEME -> {
                        ThemePickerCard()
                    }
                    AccountSettingSheet.PRINT_HEADER -> {
                        PrintHeaderSettingsCard()
                    }
                    AccountSettingSheet.WIDGET_STYLE -> {
                        WidgetStyleSettingsCard()
                    }
                    AccountSettingSheet.SYNC -> {
                        UpdateDataCard(
                            syncConfig = syncConfig,
                            isSyncing = isSyncing,
                            pendingSyncCount = pendingSyncCount,
                            subtitleOverride = "Tarik pembaruan jadwal terbaru",
                            onUpdateClick = onUpdateDataClick
                        )
                    }
                    AccountSettingSheet.WHATSAPP -> {
                        WhatsAppSettingsCard(
                            activeUserName = account.displayName,
                            onFeedback = onFeedback
                        )
                    }
                    AccountSettingSheet.NOTIFICATION_TEST -> {
                        NotificationTestSettingsCard(
                            hasNotificationPermission = hasNotificationPermission,
                            onRequestPermission = onRequestNotificationPermission,
                            onTestTagihan = onTestTagihanNotification,
                            onTestKunjungan = onTestKunjunganNotification,
                            onTestRembug = onTestRembugNotification
                        )
                    }
                    AccountSettingSheet.UPDATE -> {
                        com.example.ui.components.AppUpdateSettingsCard()
                    }
                    AccountSettingSheet.REMINDER -> {
                        Text(
                            text = "Pengingat Harian & Filter Rembug",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text("Pengingat Harian", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Ringkasan setiap ${formatTimeHM(reminderHour, reminderMinute)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(checked = dailyEnabled, onCheckedChange = { dailyEnabled = it })
                        }

                        if (rembugList.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showRembugPicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Filter Rembug Default: ${com.example.data.model.formatRembugFilterLabel(rembugFilter)}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = "Jam Notifikasi",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(7, 8, 9, 13, 16, 19).forEach { h ->
                                FilterChip(
                                    selected = reminderHour == h,
                                    onClick = { reminderHour = h; reminderMinute = 0 },
                                    label = { Text(formatTimeHM(h, 0)) }
                                )
                            }
                        }

                        Text(
                            text = "Pengingat Sebelum Jatuh Tempo",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0 to "Hari H", 1 to "H-1", 3 to "H-3", 7 to "H-7").forEach { (d, lbl) ->
                                FilterChip(
                                    selected = remindDaysBefore == d,
                                    onClick = { remindDaysBefore = d },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSavePreferences(rembugFilter, reminderHour, reminderMinute, remindDaysBefore, dailyEnabled)
                                activeSheet = null
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("general_save_prefs_button")
                        ) {
                            Text("Simpan Pengaturan")
                        }
                    }
                }
            }
        }
    }

    if (showRembugPicker) {
        MultiRembugPickerDialog(
            rembugList = rembugList,
            members = emptyList(),
            selectedRembugNames = com.example.data.model.parseRembugFilter(rembugFilter),
            onDismiss = { showRembugPicker = false },
            onConfirm = { pickedNames ->
                rembugFilter = com.example.data.model.encodeRembugFilter(pickedNames)
                showRembugPicker = false
            }
        )
    }
}

@Composable
private fun SettingsGroupSectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsListRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    iconContainer: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    showLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconContainer)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showLoading) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
