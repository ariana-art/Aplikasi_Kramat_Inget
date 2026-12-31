package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.formatDateTime
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.ui.components.BillPurposeTag
import com.example.ui.components.BillSourceTag
import com.example.ui.components.BillStatusBadge
import com.example.ui.components.Card3D
import com.example.ui.components.DateRangeFilterChipRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IconOrb3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.ProneDelayBadge
import com.example.ui.components.TagihKuSearchBar
import com.example.ui.components.dueCountdownLabel
import com.example.ui.components.buildDateGroups
import com.example.ui.components.dateGroupedItems
import com.example.ui.components.matchesBillFilter
import com.example.ui.components.rememberExpandedDays
import com.example.ui.theme.OverdueRed
import com.example.ui.viewmodel.BillFilter
import com.example.ui.viewmodel.DateRangeFilter

@Composable
fun BillsScreen(
    bills: List<Bill>,
    selectedFilter: BillFilter,
    selectedSource: BillSource?,
    searchQuery: String,
    dateRangeFilter: DateRangeFilter = DateRangeFilter(),
    isAdmin: Boolean,
    onFilterChange: (BillFilter) -> Unit,
    onSourceFilterChange: (BillSource?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onDateRangeChange: (DateRangeFilter) -> Unit = {},
    onAddBillClick: () -> Unit,
    onBillClick: (Bill) -> Unit,
    onToggleReminder: (Bill, Boolean) -> Unit,
    isSyncing: Boolean = false,
    onRefreshClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Daftar Pengingat", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    text = if (isAdmin) "Semua pengingat dari semua akun (Real-time)"
                    else "Semua pengingat tim dari database (Real-time)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRefreshClick,
                enabled = !isSyncing,
                modifier = Modifier.testTag("bills_refresh_button")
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
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        TagihKuSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Cari nama, rembug, kode, atau judul tagihan",
            modifier = Modifier.testTag("bills_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BillFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label) },
                    modifier = Modifier.testTag("bill_filter_${filter.name.lowercase()}")
                )
            }
        }

        DateRangeFilterChipRow(
            dateRange = dateRangeFilter,
            onDateRangeChange = onDateRangeChange
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedSource == null,
                onClick = { onSourceFilterChange(null) },
                label = { Text("Semua Sumber") }
            )
            BillSource.entries.forEach { source ->
                FilterChip(
                    selected = selectedSource == source,
                    onClick = { onSourceFilterChange(if (selectedSource == source) null else source) },
                    label = { Text(source.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val filtered = remember(bills, selectedFilter, selectedSource, searchQuery, dateRangeFilter) {
            val now = System.currentTimeMillis()
            val q = searchQuery.trim().lowercase()
            bills.filter { bill ->
                val isPlaceholderWaiting = bill.parsedSource == BillSource.SPREADSHEET &&
                    bill.id.startsWith("gs_") &&
                    bill.createdBy.isBlank() &&
                    bill.amount <= 0L
                if (isPlaceholderWaiting) return@filter false
                val matchStatusAndDate = matchesBillFilter(
                    bill = bill,
                    filter = selectedFilter,
                    dateRange = dateRangeFilter,
                    nowMillis = now
                )
                val matchSource = selectedSource == null || bill.parsedSource == selectedSource
                val matchQuery = q.isEmpty() ||
                    bill.memberName.lowercase().contains(q) ||
                    bill.memberCode.lowercase().contains(q) ||
                    bill.village.lowercase().contains(q) ||
                    bill.title.lowercase().contains(q) ||
                    bill.groupName.lowercase().contains(q) ||
                    bill.createdBy.lowercase().contains(q)
                matchStatusAndDate && matchSource && matchQuery
            }.sortedBy { it.dueDateMillis }
        }

        // Daftar pengingat dikelompokkan per tanggal jatuh tempo lebih dulu,
        // jadi nama anggota tidak langsung terlihat. Saat mencari, hasil
        // pencarian tetap tampil datar supaya langsung ketemu.
        val billGroups = remember(filtered) {
            buildDateGroups(filtered, newestFirst = false) { it.dueDateMillis }
        }
        val expandedDays = rememberExpandedDays()

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(top = 12.dp)) {
                EmptyStateCard(
                    title = if (bills.isEmpty()) stringResource(R.string.empty_bills_title) else "Tidak Ada Hasil",
                    description = if (bills.isEmpty()) stringResource(R.string.empty_bills_desc)
                    else "Coba ubah kata kunci pencarian atau filter status di atas.",
                    actionLabel = if (bills.isEmpty() && isAdmin) "Tambah Tagihan" else null,
                    onAction = if (bills.isEmpty() && isAdmin) onAddBillClick else null,
                    showIllustration = bills.isEmpty()
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)
            ) {
                if (searchQuery.isBlank()) {
                    val grouped = filtered.groupBy { bill ->
                        when {
                            bill.effectiveStatus() == BillStatus.OVERDUE -> "LEWAT TEMPO — DULUAN YA"
                            bill.isDueToday() -> "JATUH TEMPO HARI INI"
                            else -> "BERIKUTNYA"
                        }
                    }
                    grouped.forEach { (groupLabel, groupBills) ->
                        item(key = "jadwal_group_$groupLabel") {
                            Text(
                                text = groupLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                ),
                                color = when {
                                    groupLabel.startsWith("LEWAT") -> Color(0xFFFCA5A5)
                                    groupLabel.startsWith("JATUH") -> Color(0xFFFCD34D)
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        items(groupBills, key = { it.id }) { bill ->
                            BillListItemCard(
                                bill = bill,
                                onClick = { onBillClick(bill) },
                                onToggleReminder = { enabled -> onToggleReminder(bill, enabled) }
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { bill ->
                        BillListItemCard(
                            bill = bill,
                            onClick = { onBillClick(bill) },
                            onToggleReminder = { enabled -> onToggleReminder(bill, enabled) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BillListItemCard(
    bill: Bill,
    onClick: () -> Unit,
    onToggleReminder: (Boolean) -> Unit
) {
    val effective = bill.effectiveStatus()
    val isPaid = effective == BillStatus.PAID

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        borderColor = if (effective == BillStatus.OVERDUE) OverdueRed.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        elevation = 8.dp,
        lipDepth = 3.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialsAvatar(
                name = bill.memberName,
                accentColor = if (isPaid) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (isPaid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = bill.memberName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    BillPurposeTag(purpose = bill.parsedPurpose)
                }
                Text(
                    text = listOfNotNull(
                        bill.village.takeIf { it.isNotBlank() }?.let { "Desa $it" },
                        bill.groupName.takeIf { it.isNotBlank() }
                    ).joinToString(" • ").ifBlank { bill.title },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BillStatusBadge(status = effective, isDueToday = bill.isDueToday())
                    ProneDelayBadge(promiseCount = bill.promiseCount)
                    Text(
                        text = if (isPaid) formatShortDate(bill.dueDateMillis) else formatDateTime(bill.dueDateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (effective == BillStatus.OVERDUE) OverdueRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (bill.createdBy.isNotBlank() || bill.syncPending) {
                    val metaText = listOfNotNull(
                        bill.createdBy.takeIf { it.isNotBlank() }?.let { "Oleh: $it" },
                        if (bill.syncPending) "Belum kirim" else null
                    ).joinToString(" • ")
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bill.syncPending) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (bill.amount > 0L) {
                    Text(
                        text = formatRupiah(bill.amount),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPaid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                    )
                }
                if (!isPaid) {
                    IconButton(onClick = { onToggleReminder(!bill.reminderEnabled) }) {
                        Icon(
                            imageVector = if (bill.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = if (bill.reminderEnabled) "Matikan pengingat" else "Aktifkan pengingat",
                            tint = if (bill.reminderEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
