package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Bill
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.ui.theme.OverdueRed

enum class GlobalSearchScope(val label: String) {
    ALL("Semua"),
    BILLS("Tagihan"),
    REMBUG("Rembug"),
    MEMBERS("Anggota")
}

data class GlobalSearchResult(
    val bills: List<Bill> = emptyList(),
    val rembugs: List<Rembug> = emptyList(),
    val members: List<Member> = emptyList()
) {
    val totalCount: Int
        get() = bills.size + rembugs.size + members.size
}

fun performGlobalSearch(
    rawQuery: String,
    bills: List<Bill>,
    rembugList: List<Rembug>,
    members: List<Member>,
    maxPerCategory: Int = 25
): GlobalSearchResult {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return GlobalSearchResult()

    val matchedBills = bills.asSequence()
        .filter { bill ->
            val isPlaceholderWaiting = bill.parsedSource == BillSource.SPREADSHEET &&
                bill.id.startsWith("gs_") &&
                bill.createdBy.isBlank() &&
                bill.amount <= 0L
            !isPlaceholderWaiting && (
                bill.memberName.lowercase().contains(q) ||
                    bill.memberCode.lowercase().contains(q) ||
                    bill.groupName.lowercase().contains(q) ||
                    bill.village.lowercase().contains(q) ||
                    bill.title.lowercase().contains(q) ||
                    bill.createdBy.lowercase().contains(q)
                )
        }
        .sortedBy { it.dueDateMillis }
        .take(maxPerCategory)
        .toList()

    val matchedRembugs = rembugList.asSequence()
        .filter { r ->
            r.name.lowercase().contains(q) ||
                r.code.lowercase().contains(q) ||
                r.village.lowercase().contains(q) ||
                r.leaderName.lowercase().contains(q) ||
                r.location.lowercase().contains(q) ||
                r.meetingDay.lowercase().contains(q)
        }
        .sortedWith(compareBy({ it.village.lowercase() }, { it.name.lowercase() }))
        .take(maxPerCategory)
        .toList()

    val matchedMembers = members.asSequence()
        .filter { m ->
            m.fullName.lowercase().contains(q) ||
                m.memberCode.lowercase().contains(q) ||
                m.phone.lowercase().contains(q) ||
                m.rembugName.lowercase().contains(q) ||
                m.village.lowercase().contains(q) ||
                m.address.lowercase().contains(q)
        }
        .sortedBy { it.fullName.lowercase() }
        .take(maxPerCategory)
        .toList()

    return GlobalSearchResult(
        bills = matchedBills,
        rembugs = matchedRembugs,
        members = matchedMembers
    )
}

@Composable
fun GlobalSearchFilterChips(
    result: GlobalSearchResult,
    selectedScope: GlobalSearchScope,
    onScopeChange: (GlobalSearchScope) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedScope == GlobalSearchScope.ALL,
            onClick = { onScopeChange(GlobalSearchScope.ALL) },
            label = { Text("Semua (${result.totalCount})") },
            modifier = Modifier.testTag("global_scope_all")
        )
        FilterChip(
            selected = selectedScope == GlobalSearchScope.BILLS,
            onClick = { onScopeChange(GlobalSearchScope.BILLS) },
            label = { Text("Tagihan (${result.bills.size})") },
            modifier = Modifier.testTag("global_scope_bills")
        )
        FilterChip(
            selected = selectedScope == GlobalSearchScope.REMBUG,
            onClick = { onScopeChange(GlobalSearchScope.REMBUG) },
            label = { Text("Rembug (${result.rembugs.size})") },
            modifier = Modifier.testTag("global_scope_rembug")
        )
        FilterChip(
            selected = selectedScope == GlobalSearchScope.MEMBERS,
            onClick = { onScopeChange(GlobalSearchScope.MEMBERS) },
            label = { Text("Anggota (${result.members.size})") },
            modifier = Modifier.testTag("global_scope_members")
        )
    }
}

@Composable
fun GlobalSearchBillRow(
    bill: Bill,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effective = bill.effectiveStatus()
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        borderColor = if (effective == BillStatus.OVERDUE) OverdueRed.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        elevation = 5.dp,
        lipDepth = 2.dp,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconOrb3D(
                baseColor = MaterialTheme.colorScheme.primaryContainer,
                size = 38.dp,
                elevation = 3.dp
            ) {
                Icon(
                    imageVector = Icons.Filled.ReceiptLong,
                    contentDescription = "Tagihan",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = bill.memberName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    ProneDelayBadge(promiseCount = bill.promiseCount)
                }
                Text(
                    text = listOfNotNull(
                        bill.parsedPurpose.label,
                        bill.groupName.takeIf { it.isNotBlank() },
                        formatShortDate(bill.dueDateMillis)
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                BillStatusBadge(status = effective, isDueToday = bill.isDueToday())
                if (bill.amount > 0L) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatRupiah(bill.amount),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun GlobalSearchRembugRow(
    rembug: Rembug,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        elevation = 5.dp,
        lipDepth = 2.dp,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconOrb3D(
                baseColor = MaterialTheme.colorScheme.tertiaryContainer,
                size = 38.dp,
                elevation = 3.dp
            ) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = "Rembug",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rembug.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        rembug.village.takeIf { it.isNotBlank() }?.let { "Desa $it" },
                        "${rembug.meetingDay} ${rembug.meetingTime}".trim().takeIf { it.isNotBlank() },
                        rembug.leaderName.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlobalSearchMemberRow(
    member: Member,
    onClick: () -> Unit,
    onDialClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        elevation = 5.dp,
        lipDepth = 2.dp,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconOrb3D(
                baseColor = MaterialTheme.colorScheme.secondaryContainer,
                size = 38.dp,
                elevation = 3.dp
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "Anggota",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.fullName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        member.memberCode.takeIf { it.isNotBlank() },
                        member.rembugName.takeIf { it.isNotBlank() },
                        member.village.takeIf { it.isNotBlank() }?.let { "Desa $it" }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (member.phone.isNotBlank() && onDialClick != null) {
                IconButton(onClick = onDialClick) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "Telepon anggota",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
