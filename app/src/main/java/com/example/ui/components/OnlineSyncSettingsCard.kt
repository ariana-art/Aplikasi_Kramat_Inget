package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SyncConfig
import com.example.data.spreadsheet.GoogleSheetsOnlineSync

@Composable
fun OnlineSyncSettingsCard(
    syncConfig: SyncConfig,
    isSyncing: Boolean,
    pendingSyncCount: Int = 0,
    onSaveOnlineSyncConfig: (spreadsheetId: String, appsScriptUrl: String, autoSyncEnabled: Boolean) -> Unit,
    onPullOnlineNow: () -> Unit,
    onPushAllSchedules: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var spreadsheetId by remember {
        mutableStateOf(syncConfig.spreadsheetId.ifBlank { GoogleSheetsOnlineSync.DEFAULT_SPREADSHEET_ID })
    }
    var appsScriptUrl by remember {
        mutableStateOf(syncConfig.appsScriptUrl.ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL })
    }
    var autoSyncEnabled by remember { mutableStateOf(syncConfig.autoSyncEnabled) }
    var showGuide by remember { mutableStateOf(false) }

    LaunchedEffect(syncConfig.spreadsheetId, syncConfig.appsScriptUrl, syncConfig.autoSyncEnabled) {
        if (spreadsheetId.isBlank()) {
            spreadsheetId = syncConfig.spreadsheetId.ifBlank { GoogleSheetsOnlineSync.DEFAULT_SPREADSHEET_ID }
        }
        if (appsScriptUrl.isBlank()) {
            appsScriptUrl = syncConfig.appsScriptUrl.ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        }
        autoSyncEnabled = syncConfig.autoSyncEnabled
    }

    val cleanId = remember(spreadsheetId) { GoogleSheetsOnlineSync.extractSpreadsheetId(spreadsheetId) }
    val shortId = remember(cleanId) {
        if (cleanId.length > 14) "${cleanId.take(6)}...${cleanId.takeLast(4)}" else cleanId
    }
    val hasWriteUrl = appsScriptUrl.trim().isNotBlank()

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        elevation = 10.dp,
        lipDepth = 3.5.dp,
        modifier = modifier.fillMaxWidth()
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
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = "Sinkronisasi Online Google Sheets",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Database Online Google Sheets Tim",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Sheet: ${GoogleSheetsOnlineSync.SHEET_DATA_REMBUG} & ${GoogleSheetsOnlineSync.SHEET_DATA_JADWAL}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Status summary pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasWriteUrl) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondary
                                )
                        )
                        Text(
                            text = "ID: $shortId • " + if (hasWriteUrl) "Tulis & Baca 2 Arah Aktif" else "Mode Baca (Isi Apps Script untuk Kirim)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (pendingSyncCount > 0) {
                        Text(
                            text = "$pendingSyncCount data menunggu sinyal — akan terkirim otomatis saat jaringan tersedia.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (syncConfig.lastSyncSummary.isNotBlank()) {
                        Text(
                            text = syncConfig.lastSyncSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            OutlinedTextField(
                value = spreadsheetId,
                onValueChange = { spreadsheetId = it },
                label = { Text("ID atau URL Google Spreadsheet") },
                placeholder = { Text(GoogleSheetsOnlineSync.DEFAULT_SPREADSHEET_ID) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("online_spreadsheet_id_input")
            )

            OutlinedTextField(
                value = appsScriptUrl,
                onValueChange = { appsScriptUrl = it },
                label = { Text("URL Web App Apps Script (Untuk Tulis Otomatis)") },
                placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("online_apps_script_url_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sinkron Otomatis (Semi-Online)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Data tersimpan dulu di HP, terkirim sendiri saat sinyal membaik",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoSyncEnabled,
                    onCheckedChange = { autoSyncEnabled = it },
                    modifier = Modifier.testTag("auto_sync_online_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveOnlineSyncConfig(
                            GoogleSheetsOnlineSync.extractSpreadsheetId(spreadsheetId),
                            appsScriptUrl.trim(),
                            autoSyncEnabled
                        )
                    },
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_online_sync_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Pengaturan")
                }
                OutlinedButton(
                    onClick = {
                        val url = GoogleSheetsOnlineSync.spreadsheetViewUrl(cleanId)
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        if (!runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
                            onFeedback("Tidak dapat membuka browser untuk Spreadsheet.")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("open_spreadsheet_button")
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = "Buka Spreadsheet", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buka")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPullOnlineNow,
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pull_online_now_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tarik Data Tim", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onPushAllSchedules,
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("push_all_jadwal_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim Semua", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Expandable Apps Script setup guide & copy button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showGuide = !showGuide },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Panduan & Salin Kode Apps Script",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (showGuide) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Tampilkan panduan Apps Script",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    AnimatedVisibility(visible = showGuide) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "1. Di Google Sheets, atur Share → Siapa saja yang memiliki link (Pelihat) agar tim bisa membaca DATA REMBUG & DATA JADWAL.\n" +
                                    "2. Buka menu Ekstensi → Apps Script, hapus kode lama lalu tempel kode yang disalin di bawah.\n" +
                                    "3. Klik Deploy → New Deployment → pilih Web App → Execute as: Me → Who has access: Anyone.\n" +
                                    "4. Salin URL Web App (.../exec) lalu tempel di kolom atas agar setiap input jadwal otomatis terekap ke DATA JADWAL.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "Kramat Inget Apps Script",
                                            GoogleSheetsOnlineSync.GOOGLE_APPS_SCRIPT_CODE
                                        )
                                    )
                                    onFeedback("Kode Apps Script berhasil disalin! Tempel di Ekstensi → Apps Script.")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("copy_apps_script_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Salin Kode Apps Script")
                            }
                        }
                    }
                }
            }
        }
    }
}
