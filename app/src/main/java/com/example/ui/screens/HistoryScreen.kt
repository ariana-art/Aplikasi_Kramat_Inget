package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restore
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Bill
import com.example.data.model.BillPurpose
import com.example.data.model.BillStatus
import com.example.data.model.formatDateTime
import com.example.data.model.formatRupiah
import com.example.ui.components.BillPurposeTag
import com.example.ui.components.Card3D
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.TagihKuSearchBar
import com.example.ui.components.buildDateGroups
import com.example.ui.components.dateGroupedItems
import com.example.ui.components.rememberExpandedDays
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.ui.viewmodel.HistoryFilter

@Composable
fun HistoriTagihScreen(
    bills: List<Bill>,
    selectedFilter: HistoryFilter,
    searchQuery: String,
    onFilterChange: (HistoryFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onBillClick: (Bill) -> Unit,
    onReopenClick: (Bill) -> Unit,
    modifier: Modifier = Modifier
) {
    val completedBills = remember(bills) {
        bills.filter { it.effectiveStatus() == BillStatus.PAID }
            .sortedByDescending { it.paidAtMillis ?: it.updatedAtMillis }
    }
    val tagihanCount = remember(completedBills) {
        completedBills.count { it.parsedPurpose == BillPurpose.TAGIHAN }
    }
    val kunjunganCount = remember(completedBills) {
        completedBills.count { it.parsedPurpose == BillPurpose.KUNJUNGAN }
    }

    val filtered = remember(completedBills, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        completedBills.filter { bill ->
            val matchType = when (selectedFilter) {
                HistoryFilter.ALL -> true
                HistoryFilter.TAGIHAN -> bill.parsedPurpose == BillPurpose.TAGIHAN
                HistoryFilter.KUNJUNGAN -> bill.parsedPurpose == BillPurpose.KUNJUNGAN
            }
            val matchQuery = q.isEmpty() ||
                bill.memberName.lowercase().contains(q) ||
                bill.groupName.lowercase().contains(q) ||
                bill.village.lowercase().contains(q)
            matchType && matchQuery
        }
    }

    // Histori dikelompokkan per tanggal selesai lebih dulu, jadi nama anggota
    // tidak langsung terlihat. Saat mencari, hasil tampil datar.
    val historyGroups = remember(filtered) {
        buildDateGroups(filtered) { it.paidAtMillis ?: it.updatedAtMillis }
    }
    val expandedDays = rememberExpandedDays()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Histori Tagih",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Riwayat tagihan & kunjungan anggota yang sudah selesai",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniMetricTile(
                label = "Total Selesai",
                count = completedBills.size,
                accent = PaidGreen,
                bg = PaidGreenContainer,
                icon = Icons.Filled.CheckCircle,
                modifier = Modifier.weight(1f)
            )
            MiniMetricTile(
                label = "Tagihan",
                count = tagihanCount,
                accent = MaterialTheme.colorScheme.secondary,
                bg = MaterialTheme.colorScheme.secondaryContainer,
                icon = Icons.Filled.ReceiptLong,
                modifier = Modifier.weight(1f)
            )
            MiniMetricTile(
                label = "Kunjungan",
                count = kunjunganCount,
                accent = MaterialTheme.colorScheme.tertiary,
                bg = MaterialTheme.colorScheme.tertiaryContainer,
                icon = Icons.Filled.DirectionsWalk,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        TagihKuSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Cari nama anggota, desa, atau rembug...",
            modifier = Modifier.testTag("history_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label) },
                    modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            EmptyStateCard(
                title = if (completedBills.isEmpty()) "Belum Ada Histori Tagih" else "Tidak Ada Hasil",
                description = if (completedBills.isEmpty())
                    "Tandai pengingat Tagihan atau Kunjungan sebagai selesai agar tercatat otomatis di sini."
                else "Coba ubah filter atau kata kunci pencarian.",
                showIllustration = completedBills.isEmpty()
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)
            ) {
                if (searchQuery.isBlank()) {
                    dateGroupedItems(
                        groups = historyGroups,
                        expandedDays = expandedDays,
                        onToggle = { day -> expandedDays[day] = expandedDays[day] != true },
                        itemKey = { it.id }
                    ) { bill ->
                        HistoryItemCard(
                            bill = bill,
                            onClick = { onBillClick(bill) },
                            onReopen = { onReopenClick(bill) }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { bill ->
                        HistoryItemCard(
                            bill = bill,
                            onClick = { onBillClick(bill) },
                            onReopen = { onReopenClick(bill) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    bill: Bill,
    onClick: () -> Unit,
    onReopen: () -> Unit
) {
    val completedTime = bill.paidAtMillis ?: bill.updatedAtMillis
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        borderColor = PaidGreen.copy(alpha = 0.28f),
        elevation = 8.dp,
        lipDepth = 3.dp,
        shadowTint = PaidGreen.copy(alpha = 0.22f),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialsAvatar(
                name = bill.memberName,
                accentColor = PaidGreenContainer,
                contentColor = PaidGreen
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = bill.memberName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    BillPurposeTag(purpose = bill.parsedPurpose)
                }
                val location = listOf(
                    bill.village.takeIf { it.isNotBlank() }?.let { "Desa $it" },
                    bill.groupName
                ).filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")
                if (location.isNotBlank()) {
                    Text(
                        text = location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(PaidGreenContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selesai",
                            tint = PaidGreen,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = "Selesai: ${formatDateTime(completedTime)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PaidGreen,
                        maxLines = 1
                    )
                }
                if (bill.createdBy.isNotBlank()) {
                    Text(
                        text = "Oleh: ${bill.createdBy}" + if (bill.syncPending) " • Belum kirim" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bill.syncPending) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (bill.amount > 0L) {
                    Text(
                        text = formatRupiah(bill.amount),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onReopen) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = "Buka kembali pengingat ${bill.memberName}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
