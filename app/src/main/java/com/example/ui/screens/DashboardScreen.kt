package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.RecurrenceRule
import com.example.data.model.SyncConfig
import com.example.data.model.TeamChatMessage
import com.example.data.model.formatDateTime
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.ui.components.BillPurposeTag
import com.example.ui.components.BillSourceTag
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.Card3D
import com.example.ui.components.ChatUnreadBadge3D
import com.example.ui.components.CollectionProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IconOrb3D
import com.example.ui.components.Pill3D
import com.example.ui.components.SectionHeader
import com.example.ui.components.dueCountdownLabel
import com.example.ui.components.raisedTile3D
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayAmberContainer
import com.example.ui.theme.LocalAppAccents
import com.example.ui.theme.OverdueRed
import com.example.ui.theme.OverdueRedContainer
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.WhatsAppGreen

@Composable
fun AdminDashboardScreen(
    displayName: String,
    bills: List<Bill>,
    memberCount: Int,
    rembugCount: Int,
    syncConfig: SyncConfig,
    isSyncing: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onUpdateDataClick: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onSwitchAccountClick: () -> Unit,
    onAddBillClick: () -> Unit,
    onAddRembugClick: () -> Unit,
    onImportSpreadsheetClick: () -> Unit,
    onViewAllBillsClick: () -> Unit,
    onBillClick: (Bill) -> Unit,
    onMarkPaidClick: (Bill) -> Unit,
    onWhatsAppClick: (Bill) -> Unit,
    latestChatMessage: TeamChatMessage? = null,
    unreadChatCount: Int = 0,
    onOpenChatClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val summary = computeDashboardSummary(bills)
    val pendingSyncCount = bills.count { it.syncPending }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Admin Badge & Switch Account
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Halo, ${displayName.substringBefore(' ').ifBlank { "Admin" }}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Pill3D(
                        backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                        elevation = 4.dp,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Mode Admin",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Mode Admin • Online Google Sheets",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onOpenChatClick,
                        modifier = Modifier.testTag("admin_open_chat_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadChatCount > 0) {
                                    ChatUnreadBadge3D(count = unreadChatCount, compact = true)
                                }
                            }
                        ) {
                            IconOrb3D(
                                baseColor = MaterialTheme.colorScheme.primaryContainer,
                                size = 38.dp,
                                elevation = 5.dp
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Chat Semua Tim",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenThemePicker,
                        modifier = Modifier.testTag("admin_theme_picker_button")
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
                        modifier = Modifier.testTag("switch_account_top_button")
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

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Filled.Add,
                    label = "Buat\nPengingat",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onAddBillClick,
                    modifier = Modifier.weight(1f).testTag("quick_add_bill_button")
                )
                QuickActionTile(
                    icon = Icons.Filled.Groups,
                    label = "Tambah\nRembug",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onAddRembugClick,
                    modifier = Modifier.weight(1f).testTag("quick_add_rembug_button")
                )
                QuickActionTile(
                    icon = Icons.Filled.UploadFile,
                    label = "Impor &\nBackup",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onImportSpreadsheetClick,
                    modifier = Modifier.weight(1f).testTag("quick_import_sheet_button")
                )
            }
        }

        // Status KPI Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniMetricTile("Lewat Tempo", summary.overdueCount, OverdueRed, OverdueRedContainer, Icons.Filled.ErrorOutline, Modifier.weight(1f))
                MiniMetricTile("Hari Ini", summary.todayCount, DueTodayAmber, DueTodayAmberContainer, Icons.Filled.NotificationsActive, Modifier.weight(1f))
                MiniMetricTile("Lunas", summary.paidCount, PaidGreen, Color(0xFFDCFCE7), Icons.Filled.CheckCircle, Modifier.weight(1f))
            }
        }

        // Chat Semua Tim 3D shortcut card with unread bubble count
        item {
            Card3D(
                shape = RoundedCornerShape(22.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                elevation = 10.dp,
                lipDepth = 3.5.dp,
                onClick = onOpenChatClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_chat_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadChatCount > 0) {
                                ChatUnreadBadge3D(count = unreadChatCount)
                            }
                        }
                    ) {
                        IconOrb3D(
                            baseColor = MaterialTheme.colorScheme.primaryContainer,
                            size = 48.dp,
                            elevation = 6.dp
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat Semua Tim",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = latestChatMessage?.let { "${it.senderName}: ${it.message}" }
                                ?: "Buka ruang koordinasi bersama seluruh tim",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (unreadChatCount > 0) {
                        ChatUnreadBadge3D(count = unreadChatCount)
                    }
                    TextButton(onClick = onOpenChatClick) {
                        Text("Buka", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
fun UpdateDataCard(
    syncConfig: SyncConfig,
    isSyncing: Boolean,
    pendingSyncCount: Int = 0,
    onUpdateClick: () -> Unit,
    subtitleOverride: String? = null,
    modifier: Modifier = Modifier
) {
    val hasScript = syncConfig.appsScriptUrl.isNotBlank()
    val sourceHint = subtitleOverride ?: buildString {
        append("Online: DATA REMBUG & DATA JADWAL")
        if (pendingSyncCount > 0) append(" • $pendingSyncCount belum kirim")
        else if (hasScript) append(" • 2 arah")
    }
    Card3D(
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        elevation = 8.dp,
        lipDepth = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Terakhir diperbarui: ${formatDateTime(syncConfig.lastSyncAtMillis)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = sourceHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onUpdateClick,
                enabled = !isSyncing,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("update_data_button")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Update Data", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
fun NotificationPermissionCard(onRequestPermission: () -> Unit) {
    Card3D(
        containerColor = DueTodayAmberContainer,
        shape = RoundedCornerShape(20.dp),
        borderColor = DueTodayAmber.copy(alpha = 0.35f),
        elevation = 8.dp,
        lipDepth = 3.dp,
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
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DueTodayAmber.copy(alpha = 0.16f))
            ) {
                Icon(Icons.Filled.NotificationsOff, contentDescription = "Notifikasi belum diizinkan", tint = DueTodayAmber)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Izin Notifikasi Belum Aktif", style = MaterialTheme.typography.titleSmall, color = Color(0xFF451A03))
                Text("Aktifkan agar alarm tagihan & rembug muncul.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF78350F))
            }
            Button(
                onClick = onRequestPermission,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DueTodayAmber, contentColor = Color.White),
                modifier = Modifier.testTag("grant_notif_button")
            ) {
                Text("Aktifkan", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

data class DashboardSummary(
    val totalOutstandingAmount: Long,
    val totalCount: Int,
    val paidCount: Int,
    val overdueCount: Int,
    val todayCount: Int,
    val urgentBills: List<Bill>
) {
    val completionRatio: Float
        get() = if (totalCount == 0) 0f else paidCount.toFloat() / totalCount.toFloat()
}

fun computeDashboardSummary(bills: List<Bill>): DashboardSummary {
    val now = System.currentTimeMillis()
    var outstanding = 0L
    var paidCount = 0
    var overdueCount = 0
    var todayCount = 0
    val active = mutableListOf<Bill>()
    for (bill in bills) {
        when (bill.effectiveStatus(now)) {
            BillStatus.PAID -> paidCount++
            BillStatus.OVERDUE -> {
                overdueCount++; outstanding += bill.amount; active.add(bill)
            }
            BillStatus.PENDING -> {
                if (bill.isDueToday(now)) todayCount++
                outstanding += bill.amount; active.add(bill)
            }
        }
    }
    return DashboardSummary(outstanding, bills.size, paidCount, overdueCount, todayCount, active.sortedBy { it.dueDateMillis }.take(8))
}

@Composable
fun HeroSummaryCard(
    summary: DashboardSummary,
    memberCount: Int,
    rembugCount: Int
) {
    val gradient = Brush.linearGradient(
        colors = LocalAppAccents.current.heroGradient
    )
    Card3D(
        shape = RoundedCornerShape(26.dp),
        containerColor = LocalAppAccents.current.heroGradient.first(),
        elevation = 14.dp,
        lipDepth = 4.dp,
        borderColor = Color.White.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.background(gradient).padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Belum Lunas",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatRupiah(summary.totalOutstandingAmount),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                            Text("$memberCount anggota", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = Color(0xFF99F6E4), modifier = Modifier.size(14.dp))
                            Text("$rembugCount rembug", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
                        }
                    }
                }
                CollectionProgressRing(progress = summary.completionRatio, size = 76.dp, strokeWidth = 8.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(summary.completionRatio * 100).toInt()}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        Text("Lunas", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .raisedTile3D(
                shape = RoundedCornerShape(20.dp),
                containerColor = containerColor,
                elevation = 8.dp,
                lipDepth = 3.5.dp
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconOrb3D(
                baseColor = Color.White.copy(alpha = 0.42f),
                size = 38.dp,
                shape = RoundedCornerShape(12.dp),
                elevation = 3.dp
            ) {
                Icon(icon, contentDescription = label.replace('\n', ' '), tint = contentColor, modifier = Modifier.size(21.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                minLines = 2,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun MiniMetricTile(
    label: String,
    count: Int,
    accent: Color,
    bg: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        borderColor = accent.copy(alpha = 0.22f),
        elevation = 8.dp,
        lipDepth = 3.dp,
        shadowTint = accent.copy(alpha = 0.26f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IconOrb3D(
                baseColor = bg,
                size = 34.dp,
                shape = RoundedCornerShape(11.dp),
                elevation = 4.dp
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                count.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun UrgentBillCard(
    bill: Bill,
    showMarkPaid: Boolean,
    onClick: () -> Unit,
    onMarkPaid: () -> Unit,
    onWhatsApp: () -> Unit,
    onCallClick: (() -> Unit)? = null,
    onPromiseClick: (() -> Unit)? = null
) {
    val effective = bill.effectiveStatus()
    val isToday = bill.isDueToday()
    val accentColor = when {
        effective == BillStatus.OVERDUE -> OverdueRed
        isToday -> DueTodayAmber
        effective == BillStatus.PAID -> PaidGreen
        else -> MaterialTheme.colorScheme.primary
    }
    val borderAccent = accentColor.copy(alpha = if (effective == BillStatus.OVERDUE || isToday) 0.4f else 0.25f)

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(18.dp),
        borderColor = borderAccent,
        elevation = 6.dp,
        lipDepth = 2.5.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("urgent_bill_card_${bill.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top compact info area with crisp left status accent bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(accentColor)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Row 1: Name + Purpose + Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = bill.memberName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            BillPurposeTag(purpose = bill.parsedPurpose)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        BillStatusBadge(status = effective, isDueToday = isToday)
                    }

                    // Row 2: Compact 2-column info grid (Location & Time | Nominal)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val locParts = listOfNotNull(
                                bill.village.takeIf { it.isNotBlank() },
                                bill.groupName.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (locParts.isNotBlank()) {
                                Text(
                                    text = locParts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = if (effective == BillStatus.OVERDUE) OverdueRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${formatDateTime(bill.dueDateMillis)} • ${dueCountdownLabel(bill)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (effective == BillStatus.OVERDUE) OverdueRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (bill.amount > 0L) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatRupiah(bill.amount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }

                    // Row 3: Tiny meta pills only when needed
                    if (bill.parsedRecurrence != RecurrenceRule.NONE || bill.promiseCount > 0 || bill.createdBy.isNotBlank() || bill.syncPending) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (bill.parsedRecurrence != RecurrenceRule.NONE) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Rutin ${bill.parsedRecurrence.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (bill.promiseCount > 0) {
                                Surface(
                                    color = DueTodayAmberContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Janji #${bill.promiseCount}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF78350F),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (bill.createdBy.isNotBlank() || bill.syncPending) {
                                val meta = listOfNotNull(
                                    bill.createdBy.takeIf { it.isNotBlank() }?.let { "Oleh $it" },
                                    if (bill.syncPending) "Belum kirim" else null
                                ).joinToString(" • ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bill.syncPending) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.7.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            // Precision full-width action strip (every button keeps 48.dp touch height)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactBillActionButton(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    label = "WA",
                    tint = WhatsAppGreen,
                    testTag = "urgent_wa_button_${bill.id}",
                    onClick = onWhatsApp,
                    modifier = Modifier.weight(1f)
                )
                if (onCallClick != null && bill.memberPhone.isNotBlank()) {
                    VerticalDivider(
                        modifier = Modifier.height(22.dp),
                        thickness = 0.7.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    CompactBillActionButton(
                        icon = Icons.Filled.Call,
                        label = "Telp",
                        tint = MaterialTheme.colorScheme.primary,
                        testTag = "urgent_call_button_${bill.id}",
                        onClick = onCallClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showMarkPaid && onPromiseClick != null) {
                    VerticalDivider(
                        modifier = Modifier.height(22.dp),
                        thickness = 0.7.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    CompactBillActionButton(
                        icon = Icons.Filled.EventRepeat,
                        label = "Janji",
                        tint = DueTodayAmber,
                        testTag = "urgent_promise_button_${bill.id}",
                        onClick = onPromiseClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showMarkPaid) {
                    VerticalDivider(
                        modifier = Modifier.height(22.dp),
                        thickness = 0.7.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    CompactBillActionButton(
                        icon = Icons.Filled.CheckCircle,
                        label = "Selesai",
                        tint = PaidGreen,
                        bold = true,
                        testTag = "urgent_done_button_${bill.id}",
                        onClick = onMarkPaid,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactBillActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    bold: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
