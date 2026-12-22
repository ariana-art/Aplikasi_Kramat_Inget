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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.ui.components.Card3D
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IconOrb3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.NotificationTestSettingsCard
import com.example.ui.components.OnlineSyncSettingsCard
import com.example.ui.components.Pill3D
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
    val generalFilters = remember {
        listOf(BillFilter.ALL, BillFilter.OVERDUE, BillFilter.TODAY, BillFilter.UPCOMING)
    }
    var onlyMyRembug by remember { mutableStateOf(false) }
    val filteredBills = remember(bills, selectedFilter, searchQuery, onlyMyRembug, account.rembugFilter) {
        val now = System.currentTimeMillis()
        val q = searchQuery.trim().lowercase()
        val rf = account.rembugFilter.trim()
        bills.filter { bill ->
            val isPlaceholderWaiting = bill.parsedSource == com.example.data.model.BillSource.SPREADSHEET &&
                bill.id.startsWith("gs_") &&
                bill.createdBy.isBlank() &&
                bill.amount <= 0L
            if (isPlaceholderWaiting) return@filter false
            val matchRembugScope = !onlyMyRembug || rf.isBlank() || bill.groupName.equals(rf, ignoreCase = true)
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
                bill.title.lowercase().contains(q) ||
                bill.createdBy.lowercase().contains(q)
            matchRembugScope && matchStatus && matchQuery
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
                    Pill3D(
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        elevation = 4.dp,
                        modifier = Modifier.padding(top = 6.dp)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onUpdateDataClick,
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("general_refresh_bills_button")
                    ) {
                        IconOrb3D(
                            baseColor = MaterialTheme.colorScheme.primaryContainer,
                            size = 38.dp,
                            elevation = 5.dp
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Muat ulang pengingat",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenThemePicker,
                        modifier = Modifier.testTag("general_theme_picker_button")
                    ) {
                        IconOrb3D(
                            baseColor = MaterialTheme.colorScheme.secondaryContainer,
                            size = 38.dp,
                            elevation = 5.dp
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "Pilih Tema Warna",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onSwitchAccountClick,
                        modifier = Modifier.testTag("general_switch_account_button")
                    ) {
                        IconOrb3D(
                            baseColor = MaterialTheme.colorScheme.tertiaryContainer,
                            size = 38.dp,
                            elevation = 5.dp
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = "Ganti Akun",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(19.dp)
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
                        label = { Text("Rembug: ${account.rembugFilter}") }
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
                Text("Atur tema, chat WA, notifikasi, filter rembug, dan perbarui data", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Profile Summary Card
        item {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                elevation = 10.dp,
                lipDepth = 3.5.dp,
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
                    Pill3D(
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        elevation = 3.dp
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

        // Clean Update Data Only (no database settings for non-admin accounts)
        item {
            UpdateDataCard(
                syncConfig = syncConfig,
                isSyncing = isSyncing,
                pendingSyncCount = pendingSyncCount,
                subtitleOverride = "Tarik pembaruan jadwal terbaru",
                onUpdateClick = onUpdateDataClick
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
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                elevation = 9.dp,
                lipDepth = 3.dp,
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
