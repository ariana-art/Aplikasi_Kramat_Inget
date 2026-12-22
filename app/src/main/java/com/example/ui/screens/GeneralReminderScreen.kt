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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.LocalAccount
import com.example.data.model.Rembug
import com.example.data.model.SyncConfig
import com.example.data.model.computeNextRembugMeetingMillis
import com.example.data.model.formatShortDate
import com.example.data.model.formatTimeHM
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.NotificationTestSettingsCard
import com.example.ui.components.OnlineSyncSettingsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagihKuSearchBar
import com.example.ui.components.ThemePickerCard
import com.example.ui.components.WhatsAppSettingsCard
import com.example.ui.viewmodel.BillFilter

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
    onFilterChange: (BillFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onUpdateDataClick: () -> Unit,
    onImportAdminFileClick: () -> Unit,
    onToggleRembugReminder: (Rembug, Boolean) -> Unit,
    onBillClick: (Bill) -> Unit,
    onMarkDoneClick: (Bill) -> Unit,
    onWhatsAppClick: (Bill) -> Unit,
    onOpenThemePicker: () -> Unit,
    onSwitchAccountClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingSyncCount = bills.count { it.syncPending }
    val upcomingRembug = remember(rembugList) {
        rembugList.minByOrNull { computeNextRembugMeetingMillis(it.meetingDay, it.meetingTime) }
    }
    val generalFilters = remember {
        listOf(BillFilter.ALL, BillFilter.OVERDUE, BillFilter.TODAY, BillFilter.UPCOMING)
    }
    val filteredBills = remember(bills, selectedFilter, searchQuery) {
        val now = System.currentTimeMillis()
        val q = searchQuery.trim().lowercase()
        bills.filter { bill ->
            val effective = bill.effectiveStatus(now)
            val matchStatus = when (selectedFilter) {
                BillFilter.ALL -> effective != BillStatus.PAID
                BillFilter.OVERDUE -> effective == BillStatus.OVERDUE
                BillFilter.TODAY -> bill.isDueToday(now)
                BillFilter.UPCOMING -> effective == BillStatus.PENDING && !bill.isDueToday(now)
                BillFilter.PAID -> effective == BillStatus.PAID
            }
            val matchQuery = q.isEmpty() ||
                bill.memberName.lowercase().contains(q) ||
                bill.groupName.lowercase().contains(q) ||
                bill.title.lowercase().contains(q)
            matchStatus && matchQuery
        }.sortedBy { it.dueDateMillis }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Mode Pengingat badge & Switch Account
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Halo, ${account.displayName.substringBefore(' ').ifBlank { "Petugas" }}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Mode Pengingat",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Mode Pengingat • Online Tim",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenThemePicker,
                        modifier = Modifier.testTag("general_theme_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Pilih Tema Warna",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onSwitchAccountClick,
                        modifier = Modifier.testTag("general_switch_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "Ganti Akun",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Manual Update Data Card
        item {
            UpdateDataCard(
                syncConfig = syncConfig,
                isSyncing = isSyncing,
                pendingSyncCount = pendingSyncCount,
                onUpdateClick = onUpdateDataClick
            )
        }

        // Import File from Admin quick button
        item {
            OutlinedButton(
                onClick = onImportAdminFileClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("general_import_admin_file_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Muat File Data dari Admin (.json / .csv)")
            }
        }

        if (!hasNotificationPermission) {
            item {
                NotificationPermissionCard(onRequestPermission = onRequestNotificationPermission)
            }
        }

        if (account.rembugFilter.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.FilterAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Menampilkan khusus Rembug: ${account.rembugFilter}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // Upcoming Rembug Reminder Card
        upcomingRembug?.let { rembug ->
            item {
                val nextMeetingMillis = computeNextRembugMeetingMillis(rembug.meetingDay, rembug.meetingTime)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            Icon(
                                Icons.Filled.Groups,
                                contentDescription = rembug.name,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Jadwal Rembug Terdekat",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = rembug.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${rembug.meetingDay}, ${rembug.meetingTime} (${formatShortDate(nextMeetingMillis)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (rembug.location.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = rembug.location,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Switch(
                            checked = rembug.reminderEnabled,
                            onCheckedChange = { enabled -> onToggleRembugReminder(rembug, enabled) }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Daftar Pengingat Aktif",
                subtitle = "${filteredBills.size} pengingat Tagihan & Kunjungan aktif"
            )
        }

        item {
            TagihKuSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Cari nama anggota, rembug, atau tagihan",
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

        if (filteredBills.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (bills.isEmpty()) stringResource(R.string.empty_bills_title)
                    else "Tidak Ada Pengingat",
                    description = if (bills.isEmpty())
                        "Belum ada data dari Admin. Klik \"Update Data\" atau muat file backup .json dari Admin."
                    else "Semua tagihan pada filter ini sudah aman.",
                    actionLabel = if (bills.isEmpty()) "Update Data" else null,
                    onAction = if (bills.isEmpty()) onUpdateDataClick else null
                )
            }
        } else {
            items(filteredBills, key = { it.id }) { bill ->
                UrgentBillCard(
                    bill = bill,
                    showMarkPaid = true,
                    onClick = { onBillClick(bill) },
                    onMarkPaid = { onMarkDoneClick(bill) },
                    onWhatsApp = { onWhatsAppClick(bill) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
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
    var rembugFilter by remember { mutableStateOf(account.rembugFilter) }
    var showRembugPicker by remember { mutableStateOf(false) }
    var dailyEnabled by remember { mutableStateOf(account.dailySummaryEnabled) }
    var reminderHour by remember { mutableIntStateOf(account.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(account.reminderMinute) }
    var remindDaysBefore by remember { mutableIntStateOf(account.remindDaysBefore) }
    var sheetUrl by remember { mutableStateOf(syncConfig.spreadsheetUrl) }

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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Akun & Pengingat", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Atur filter rembug, jadwal notifikasi, dan sumber data dari Admin", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Profile Summary Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InitialsAvatar(name = account.displayName)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(account.displayName, style = MaterialTheme.typography.titleMedium)
                        Text("@${account.username} • Akun Umum (Lokal HP)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Pengingat",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Fresh Color Theme Picker
        item {
            ThemePickerCard()
        }

        // Online Google Sheets Team Sync Card
        item {
            OnlineSyncSettingsCard(
                syncConfig = syncConfig,
                isSyncing = isSyncing,
                pendingSyncCount = pendingSyncCount,
                onSaveOnlineSyncConfig = onSaveOnlineSyncConfig,
                onPullOnlineNow = onUpdateDataClick,
                onPushAllSchedules = onPushAllSchedules,
                onFeedback = onFeedback
            )
        }

        // WhatsApp Chat Template Settings Card
        item {
            WhatsAppSettingsCard(
                activeUserName = account.displayName,
                onFeedback = onFeedback
            )
        }

        // Setelan Tes Notifikasi Card
        item {
            NotificationTestSettingsCard(
                hasNotificationPermission = hasNotificationPermission,
                onRequestPermission = onRequestNotificationPermission,
                onTestTagihan = onTestTagihanNotification,
                onTestKunjungan = onTestKunjunganNotification,
                onTestRembug = onTestRembugNotification
            )
        }

        // Notification & Rembug Filter Settings
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Pengingat Harian", style = MaterialTheme.typography.titleMedium)
                                Text("Ringkasan setiap ${formatTimeHM(reminderHour, reminderMinute)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                text = if (rembugFilter.isBlank()) "Filter Rembug Default: Semua Rembug"
                                else "Filter Rembug Default: $rembugFilter",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text("Jam Notifikasi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 8, 9, 13, 16, 19).forEach { h ->
                            FilterChip(
                                selected = reminderHour == h,
                                onClick = { reminderHour = h; reminderMinute = 0 },
                                label = { Text(formatTimeHM(h, 0)) }
                            )
                        }
                    }

                    Text("Pengingat Sebelum Jatuh Tempo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Hari H", 1 to "H-1", 3 to "H-3", 7 to "H-7").forEach { (d, lbl) ->
                            FilterChip(
                                selected = remindDaysBefore == d,
                                onClick = { remindDaysBefore = d },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    Button(
                        onClick = { onSavePreferences(rembugFilter, reminderHour, reminderMinute, remindDaysBefore, dailyEnabled) },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("general_save_prefs_button")
                    ) { Text("Simpan Pengaturan") }
                }
            }
        }

        // Manual Sync Source Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Sinkronisasi Manual dari Admin", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = sheetUrl,
                        onValueChange = { sheetUrl = it },
                        label = { Text("URL Google Sheets CSV dari Admin (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onSaveSpreadsheetUrl(sheetUrl) },
                            enabled = !isSyncing && !isBusy,
                            modifier = Modifier.weight(0.42f)
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Simpan")
                        }
                        Button(
                            onClick = onUpdateDataClick,
                            enabled = !isSyncing && !isBusy,
                            modifier = Modifier.weight(0.58f)
                        ) {
                            Text(if (isSyncing) "Memperbarui..." else "Update Data")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onImportJsonClick, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impor .json")
                        }
                        OutlinedButton(onClick = onImportCsvClick, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impor .csv")
                        }
                    }
                }
            }
        }

        // Switch Account Button
        item {
            OutlinedButton(
                onClick = onSwitchAccountClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("general_switch_account_screen_button")
            ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ganti Akun / Kembali ke Layar Akun")
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showRembugPicker) {
        RembugPickerDialog(
            rembugList = rembugList,
            members = emptyList(),
            selectedRembug = rembugList.firstOrNull { it.name.equals(rembugFilter, ignoreCase = true) },
            allowClearAll = true,
            onDismiss = { showRembugPicker = false },
            onSelect = { picked ->
                rembugFilter = picked?.name.orEmpty()
                showRembugPicker = false
            }
        )
    }
}
