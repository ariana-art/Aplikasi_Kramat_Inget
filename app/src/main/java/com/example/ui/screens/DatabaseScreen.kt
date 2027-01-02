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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.AccountRole
import com.example.data.model.ActivityLog
import com.example.data.model.ImportPreviewState
import com.example.data.model.LocalAccount
import com.example.data.model.SyncConfig
import com.example.data.model.SyncLog
import com.example.data.model.SyncStatus
import com.example.data.model.formatDateTime
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.data.model.formatTimeHM
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.spreadsheet.SpreadsheetParser
import com.example.ui.components.Card3D
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IconOrb3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.NotificationTestSettingsCard
import com.example.ui.components.OnlineSyncSettingsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThemePickerCard
import com.example.ui.components.WhatsAppSettingsCard
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer

@Composable
fun DatabaseScreen(
    activeAccount: LocalAccount,
    accounts: List<LocalAccount>,
    syncConfig: SyncConfig,
    syncLogs: List<SyncLog>,
    pendingSyncCount: Int = 0,
    isSyncing: Boolean,
    isBusy: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onUpdateDataClick: () -> Unit,
    onSaveOnlineSyncConfig: (spreadsheetId: String, appsScriptUrl: String, autoSyncEnabled: Boolean) -> Unit,
    onPushAllSchedules: () -> Unit,
    onSaveSpreadsheetUrl: (String) -> Unit,
    onSyncGoogleSheetsUrl: (String) -> Unit,
    onPickCsvFile: () -> Unit,
    onPasteCsvSubmit: (String) -> Unit,
    onExportCsv: () -> Unit,
    onCopyTemplate: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onSaveNotificationSettings: (hour: Int, minute: Int, daysBefore: Int, enabled: Boolean) -> Unit,
    onReloadBundledData: () -> Unit,
    onTestTagihanNotification: () -> Unit,
    onTestKunjunganNotification: () -> Unit,
    onTestRembugNotification: () -> Unit,
    onDeleteAccount: (LocalAccount) -> Unit,
    onSwitchAccount: () -> Unit,
    onFeedback: (String) -> Unit,
    activityLogs: List<ActivityLog> = emptyList(),
    appLockEnabled: Boolean = false,
    appLockPinHash: String = "",
    appLockPinSalt: String = "",
    onUpdateAppLock: (enabled: Boolean, newPinHash: String?, newPinSalt: String?) -> Unit = { _, _, _ -> },
    onClearActivityLogs: () -> Unit = {},
    onCheckNotificationsNow: () -> Unit = {},
    bgSyncIntervalMinutes: Long = 5L,
    lastBgSyncAtMillis: Long = 0L,
    lastBgSyncSummary: String = "",
    onChangeBgSyncInterval: (Long) -> Unit = {},
    onSendInstantTestNotification: () -> Unit = {},
    fcmStatusText: String = "",
    fcmToken: String = "",
    fcmTopicsText: String = "",
    onRefreshFcm: () -> Unit = {},
    onCopyFcmToken: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var sheetUrl by remember { mutableStateOf(syncConfig.spreadsheetUrl) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var accountPendingDelete by remember { mutableStateOf<LocalAccount?>(null) }
    var dailyEnabled by remember { mutableStateOf(activeAccount.dailySummaryEnabled) }
    var reminderHour by remember { mutableIntStateOf(activeAccount.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(activeAccount.reminderMinute) }
    var remindDaysBefore by remember { mutableIntStateOf(activeAccount.remindDaysBefore) }

    LaunchedEffect(syncConfig.spreadsheetUrl) {
        if (sheetUrl.isBlank() && syncConfig.spreadsheetUrl.isNotBlank()) {
            sheetUrl = syncConfig.spreadsheetUrl
        }
    }

    LaunchedEffect(activeAccount.id, activeAccount.reminderHour, activeAccount.reminderMinute, activeAccount.remindDaysBefore, activeAccount.dailySummaryEnabled) {
        dailyEnabled = activeAccount.dailySummaryEnabled
        reminderHour = activeAccount.reminderHour
        reminderMinute = activeAccount.reminderMinute
        remindDaysBefore = activeAccount.remindDaysBefore
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Data, Sinkron & Backup",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Kelola sinkronisasi manual, ekspor database untuk Akun Umum, dan akun lokal HP",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Prominent Update Data card
        item {
            UpdateDataCard(
                syncConfig = syncConfig,
                isSyncing = isSyncing,
                pendingSyncCount = pendingSyncCount,
                onUpdateClick = onUpdateDataClick
            )
        }

        item {
            Text(
                text = "TAMPILAN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
            )
        }

        // Fresh Color Theme Picker
        item {
            ThemePickerCard()
        }

        // Nama kop hasil cetak rekap
        item {
            com.example.ui.components.PrintHeaderSettingsCard()
        }

        // Gaya widget layar utama
        item {
            com.example.ui.components.WidgetStyleSettingsCard()
        }

        // Admin-only: background kartu sapaan Beranda
        item {
            com.example.ui.components.HomeCardStyleCard()
        }

        item {
            Text(
                text = "FOTO & WATERMARK",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
            )
        }

        // Admin-only: watermark foto Report Anggota
        item {
            com.example.ui.components.WatermarkSettingsCard()
        }

        // Automatic Update Check & In-App Update via GitHub Releases
        item {
            com.example.ui.components.AppUpdateSettingsCard()
        }

        // Admin-only broadcast message to all accounts
        item {
            com.example.ui.components.AdminBroadcastSettingsCard()
        }

        item {
            Text(
                text = "DATA & SINKRONISASI",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
            )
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

        // Instant Push / FCM Status & Guide Card
        item {
            InstantPushGuideCard(
                isSyncing = isSyncing,
                bgSyncIntervalMinutes = bgSyncIntervalMinutes,
                lastBgSyncAtMillis = lastBgSyncAtMillis,
                lastBgSyncSummary = lastBgSyncSummary,
                hasNotificationPermission = hasNotificationPermission,
                onChangeInterval = onChangeBgSyncInterval,
                onRequestPermission = onRequestNotificationPermission,
                onCheckNowClick = onCheckNotificationsNow,
                onSendInstantTestNotification = onSendInstantTestNotification,
                fcmStatusText = fcmStatusText,
                fcmToken = fcmToken,
                fcmTopicsText = fcmTopicsText,
                onRefreshFcm = onRefreshFcm,
                onCopyFcmToken = onCopyFcmToken
            )
        }

        item {
            Text(
                text = "AKUN & KEAMANAN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
            )
        }

        // Activity History & App Lock (Admin)
        item {
            AdminActivityAndSecurityCard(
                activityLogs = activityLogs,
                appLockEnabled = appLockEnabled,
                appLockPinHash = appLockPinHash,
                appLockPinSalt = appLockPinSalt,
                onUpdateAppLock = onUpdateAppLock,
                onClearActivityLogs = onClearActivityLogs,
                onFeedback = onFeedback
            )
        }

        // WhatsApp Chat Template Settings Card
        item {
            WhatsAppSettingsCard(
                activeUserName = activeAccount.displayName,
                onFeedback = onFeedback
            )
        }

        // Bundled Dataset Reload Card (17 Desa, 152 Rembug, 4.110 Anggota)
        item {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f),
                elevation = 9.dp,
                lipDepth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconOrb3D(
                            baseColor = MaterialTheme.colorScheme.tertiaryContainer,
                            size = 42.dp,
                            shape = RoundedCornerShape(13.dp),
                            elevation = 5.dp
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Dataset,
                                contentDescription = "Data Bawaan",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Data Bawaan Desa, Rembug & Anggota",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Muat ulang 17 desa, 152 rembug, dan 4.110 anggota dari file CSV bawaan aplikasi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onReloadBundledData,
                        enabled = !isSyncing && !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("reload_bundled_data_button")
                    ) {
                        Icon(Icons.Filled.Dataset, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isSyncing) "Memuat Data..." else "Muat Ulang Data Bawaan")
                    }
                }
            }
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

        // Admin <-> Akun Umum Offline Backup Package Card (.json)
        item {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                elevation = 9.dp,
                lipDepth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderZip,
                                contentDescription = "Paket Database Admin",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Paket Database Admin (.json)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Kirim file offline berisi semua Anggota, Rembug & Tagihan ke HP Akun Umum",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportJsonBackup,
                            enabled = !isBusy && !isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_backup_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ekspor .json")
                        }
                        OutlinedButton(
                            onClick = onImportJsonBackup,
                            enabled = !isBusy && !isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_json_backup_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impor .json")
                        }
                    }
                }
            }
        }

        // Google Sheets Manual Sync URL Card
        item {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                elevation = 9.dp,
                lipDepth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = "Tautan Google Sheets CSV",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tautan Sinkronisasi CSV / Sheets",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Opsional, hanya ditarik saat klik Update Data",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = sheetUrl,
                        onValueChange = { sheetUrl = it },
                        label = { Text("URL Google Sheets atau CSV") },
                        placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheets_url_input")
                    )

                    Text(
                        text = "Simpan tautan agar tombol \"Update Data\" di tampilan Admin & Akun Umum bisa menarik data terbaru secara manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveSpreadsheetUrl(sheetUrl) },
                            enabled = !isBusy && !isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.45f)
                                .testTag("save_sheets_url_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Simpan URL")
                        }
                        Button(
                            onClick = { onSyncGoogleSheetsUrl(sheetUrl) },
                            enabled = !isSyncing && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.55f)
                                .testTag("sync_sheets_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Menarik...")
                            } else {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tarik & Pratinjau")
                            }
                        }
                    }
                }
            }
        }

        // CSV / TSV Import & Export Card
        item {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                elevation = 9.dp,
                lipDepth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Spreadsheet CSV / TSV",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickCsvFile,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_csv_file_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pilih File")
                        }
                        OutlinedButton(
                            onClick = { showPasteDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("paste_csv_button")
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tempel CSV")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_csv_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ekspor CSV")
                        }
                        OutlinedButton(
                            onClick = onCopyTemplate,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Template")
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Kolom yang Didukung:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = SpreadsheetParser.TEMPLATE_HEADER,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Notification Settings Card
        item {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                elevation = 9.dp,
                lipDepth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text(
                                    text = "Pengingat Harian Admin",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Ringkasan setiap ${formatTimeHM(reminderHour, reminderMinute)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = dailyEnabled,
                            onCheckedChange = { dailyEnabled = it }
                        )
                    }

                    Text(
                        text = "Jam Pengingat Default",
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
                        text = "Jarak Pengingat Sebelum Jatuh Tempo",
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
                            onSaveNotificationSettings(
                                reminderHour, reminderMinute, remindDaysBefore, dailyEnabled
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_notif_settings_button")
                    ) {
                        Text("Simpan Jadwal Pengingat Harian")
                    }
                }
            }
        }

        // Sync History
        item {
            SectionHeader(
                title = "Riwayat Pembaruan Data",
                subtitle = "Log tombol Update Data, impor CSV/JSON, dan ekspor"
            )
        }

        if (syncLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = stringResource(R.string.empty_logs_title),
                    description = stringResource(R.string.empty_logs_desc),
                    showIllustration = false
                )
            }
        } else {
            items(syncLogs.take(15), key = { it.id }) { log ->
                SyncLogCard(log = log)
            }
        }

        // Local Accounts Management Card
        item {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                elevation = 9.dp,
                lipDepth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InitialsAvatar(name = activeAccount.displayName)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeAccount.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${activeAccount.username} • Memori Lokal HP",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Admin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = "Daftar Akun di HP Ini (${accounts.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    accounts.forEach { acc ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.displayName + if (acc.id == activeAccount.id) " (Aktif)" else "",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = acc.role.label +
                                            if (acc.role == AccountRole.UMUM && acc.rembugFilter.isNotBlank())
                                                " • Rembug: ${com.example.data.model.formatRembugFilterLabel(acc.rembugFilter)}"
                                            else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (acc.id != activeAccount.id && acc.id != OfflineTagihKuRepository.DEFAULT_ADMIN_ID) {
                                    IconButton(onClick = { accountPendingDelete = acc }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Hapus akun ${acc.displayName}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onSwitchAccount,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("switch_account_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ganti Akun / Tambah Akun")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showPasteDialog) {
        var pasted by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Tempel Data Spreadsheet (CSV)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Salin baris dari Excel atau Google Sheets lalu tempel di bawah. Format kolom: ${SpreadsheetParser.TEMPLATE_HEADER}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pasted,
                        onValueChange = { pasted = it },
                        placeholder = { Text(SpreadsheetParser.SAMPLE_TEMPLATE_CSV) },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPasteDialog = false
                        onPasteCsvSubmit(pasted)
                    },
                    enabled = pasted.isNotBlank()
                ) { Text("Pratinjau") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Batal") }
            }
        )
    }

    accountPendingDelete?.let { acc ->
        AlertDialog(
            onDismissRequest = { accountPendingDelete = null },
            title = { Text("Hapus Akun Lokal?") },
            text = { Text("Akun \"${acc.displayName}\" (${acc.role.label}) akan dihapus dari memori HP ini. Data anggota & tagihan tetap aman.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(acc)
                        accountPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { accountPendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SyncLogCard(log: SyncLog) {
    val isSuccess = log.status == SyncStatus.SUCCESS
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSuccess) PaidGreenContainer
                        else MaterialTheme.colorScheme.errorContainer
                    )
            ) {
                Icon(
                    imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                    contentDescription = log.status.label,
                    tint = if (isSuccess) PaidGreen else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${log.sourceType.label} • ${log.sourceName}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = log.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatDateTime(log.createdAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ImportPreviewDialog(
    preview: ImportPreviewState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val rows = preview.parseResult.rows
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Pratinjau Impor Spreadsheet") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Sumber: ${preview.sourceName} (${preview.sourceType.label})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Ditemukan ${rows.size} baris valid" +
                        if (preview.parseResult.skippedLines > 0)
                            " (${preview.parseResult.skippedLines} baris dilewati)."
                        else ".",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rows.take(5).forEach { r ->
                            Column {
                                Text(
                                    text = listOf(r.fullName, r.rembugName).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${r.billTitle} • ${formatRupiah(r.amount)} • ${formatShortDate(r.dueDateMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (rows.size > 5) {
                            Text(
                                text = "... dan ${rows.size - 5} baris lainnya.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                modifier = Modifier.testTag("confirm_import_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Simpan ke Database")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}
