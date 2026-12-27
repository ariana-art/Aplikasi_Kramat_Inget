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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.example.ui.theme.glassSheetContainerColor
import com.example.ui.theme.glassSheetScrimColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.INDONESIAN_DAYS
import com.example.data.model.Member
import com.example.data.model.REMBUG_DAILY_LABEL
import com.example.data.model.Rembug
import com.example.data.model.formatRupiah
import com.example.data.model.formatTimeHM
import com.example.data.model.isDailyRembug
import com.example.data.model.parseMeetingTimeHM
import com.example.ui.components.Card3D
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IconOrb3D
import com.example.ui.components.Pill3D
import com.example.ui.components.TagihKuSearchBar
import com.example.ui.components.buildDateGroups
import com.example.ui.components.dateGroupedItems
import com.example.ui.components.rememberExpandedDays

@Composable
fun RembugScreen(
    rembugList: List<Rembug>,
    members: List<Member>,
    bills: List<Bill>,
    isAdmin: Boolean,
    onAddRembug: () -> Unit,
    onEditRembug: (Rembug) -> Unit,
    onDeleteRembug: (Rembug) -> Unit,
    onToggleReminder: (Rembug, Boolean) -> Unit,
    onDialMember: (String) -> Unit,
    onAddMemberToRembug: (Rembug) -> Unit = {},
    onEditMember: (Member) -> Unit = {},
    onDeleteMember: (Member) -> Unit = {},
    onCreateReminderForMember: (Member) -> Unit = {},
    externalSearchQuery: String? = null,
    onExternalSearchQueryChange: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var detailRembug by remember { mutableStateOf<Rembug?>(null) }
    var deleteTarget by remember { mutableStateOf<Rembug?>(null) }
    var deleteMemberTarget by remember { mutableStateOf<Member?>(null) }
    var localSearchQuery by remember { mutableStateOf("") }
    val searchQuery = externalSearchQuery ?: localSearchQuery
    val updateSearchQuery: (String) -> Unit = { next ->
        if (onExternalSearchQueryChange != null) onExternalSearchQueryChange(next)
        else localSearchQuery = next
    }
    var selectedVillage by remember { mutableStateOf<String?>(null) }

    val villages = remember(rembugList) {
        rembugList.mapNotNull { it.village.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
    }

    val memberCountByRembugKey = remember(members) {
        members.groupingBy { "${it.village.trim().lowercase()}|${it.rembugName.trim().lowercase()}" }
            .eachCount()
    }

    val filteredRembug = remember(rembugList, searchQuery, selectedVillage) {
        val q = searchQuery.trim().lowercase()
        rembugList.filter { r ->
            val matchVillage = selectedVillage == null || r.village.equals(selectedVillage, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                r.name.lowercase().contains(q) ||
                r.village.lowercase().contains(q) ||
                r.code.lowercase().contains(q)
            matchVillage && matchQuery
        }.sortedWith(compareBy({ it.village.lowercase() }, { it.name.lowercase() }))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Desa, Rembug & Anggota",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "${villages.size} desa • ${rembugList.size} rembug • ${members.size} anggota",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        TagihKuSearchBar(
            query = searchQuery,
            onQueryChange = updateSearchQuery,
            placeholder = "Cari desa atau nama rembug...",
            modifier = Modifier.testTag("rembug_search_input")
        )

        if (villages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedVillage == null,
                    onClick = { selectedVillage = null },
                    label = { Text("Semua (${rembugList.size})") }
                )
                villages.forEach { desa ->
                    FilterChip(
                        selected = selectedVillage == desa,
                        onClick = { selectedVillage = if (selectedVillage == desa) null else desa },
                        label = { Text(desa) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredRembug.isEmpty()) {
            EmptyStateCard(
                title = if (rembugList.isEmpty()) stringResource(R.string.empty_rembug_title) else "Tidak Ada Hasil",
                description = if (rembugList.isEmpty()) stringResource(R.string.empty_rembug_desc)
                else "Coba ubah filter desa atau kata kunci pencarian.",
                actionLabel = if (isAdmin && rembugList.isEmpty()) "Tambah Rembug Pertama" else null,
                onAction = if (isAdmin && rembugList.isEmpty()) onAddRembug else null,
                showIllustration = rembugList.isEmpty()
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)
            ) {
                items(filteredRembug, key = { it.id }) { r ->
                    val memberCount = memberCountByRembugKey["${r.village.trim().lowercase()}|${r.name.trim().lowercase()}"] ?: 0
                    val activeBills = bills.filter {
                        it.groupName.equals(r.name, ignoreCase = true) &&
                            (r.village.isBlank() || it.village.isBlank() || it.village.equals(r.village, ignoreCase = true)) &&
                            it.effectiveStatus() != BillStatus.PAID
                    }
                    RembugCard(
                        rembug = r,
                        memberCount = memberCount,
                        activeBillCount = activeBills.size,
                        activeTotalAmount = activeBills.sumOf { it.amount },
                        isAdmin = isAdmin,
                        onClick = { detailRembug = r },
                        onEdit = { onEditRembug(r) },
                        onDelete = { deleteTarget = r },
                        onToggleReminder = { enabled -> onToggleReminder(r, enabled) }
                    )
                }
            }
        }
    }

    detailRembug?.let { r ->
        val rembugMembers = remember(r, members) {
            members.filter { m ->
                m.rembugId == r.id || (
                    m.rembugName.equals(r.name, ignoreCase = true) &&
                        (r.village.isBlank() || m.village.isBlank() || m.village.equals(r.village, ignoreCase = true))
                    )
            }.sortedBy { it.fullName.lowercase() }
        }
        RembugDetailSheet(
            rembug = r,
            members = rembugMembers,
            isAdmin = isAdmin,
            onDismiss = { detailRembug = null },
            onDialMember = onDialMember,
            onAddMember = {
                detailRembug = null
                onAddMemberToRembug(r)
            },
            onEditMember = { mbr ->
                detailRembug = null
                onEditMember(mbr)
            },
            onDeleteMember = { mbr ->
                deleteMemberTarget = mbr
            },
            onCreateReminder = { mbr ->
                detailRembug = null
                onCreateReminderForMember(mbr)
            }
        )
    }

    deleteTarget?.let { r ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus Rembug?") },
            text = { Text("Data rembug \"${r.name}\" akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRembug(r)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }

    deleteMemberTarget?.let { mbr ->
        AlertDialog(
            onDismissRequest = { deleteMemberTarget = null },
            title = { Text("Hapus Anggota?") },
            text = { Text("Anggota \"${mbr.fullName}\" akan dihapus dari rembug \"${mbr.rembugName}\".") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMember(mbr)
                        deleteMemberTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteMemberTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun RembugCard(
    rembug: Rembug,
    memberCount: Int,
    activeBillCount: Int,
    activeTotalAmount: Long,
    isAdmin: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleReminder: (Boolean) -> Unit
) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f),
        elevation = 8.dp,
        lipDepth = 3.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconOrb3D(
                    baseColor = MaterialTheme.colorScheme.tertiaryContainer,
                    size = 44.dp,
                    elevation = 5.dp
                ) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = rembug.name,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rembug.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (rembug.village.isNotBlank()) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Desa ${rembug.village}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { onToggleReminder(!rembug.reminderEnabled) },
                    modifier = Modifier.testTag("toggle_rembug_reminder_${rembug.id}")
                ) {
                    Icon(
                        imageVector = if (rembug.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = if (rembug.reminderEnabled) "Matikan pengingat rembug" else "Aktifkan pengingat rembug",
                        tint = if (rembug.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (rembug.leaderName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("PJ: ${rembug.leaderName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(13.dp))
                            Text("$memberCount anggota", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                    Surface(
                        color = if (rembug.reminderEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (rembug.reminderEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${rembug.meetingDay} • ${rembug.meetingTime}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (rembug.reminderEnabled) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (rembug.reminderEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_rembug_${rembug.id}")
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = if (isAdmin) "Edit rembug" else "Atur jam & pengingat rembug",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isAdmin) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus rembug", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RembugDetailSheet(
    rembug: Rembug,
    members: List<Member>,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onDialMember: (String) -> Unit,
    onAddMember: () -> Unit,
    onEditMember: (Member) -> Unit,
    onDeleteMember: (Member) -> Unit,
    onCreateReminder: (Member) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var memberSearch by remember { mutableStateOf("") }
    val filteredMembers = remember(members, memberSearch) {
        val q = memberSearch.trim().lowercase()
        if (q.isEmpty()) members
        else members.filter { it.fullName.lowercase().contains(q) || it.phone.contains(q) }
    }
    // Anggota dikelompokkan per tanggal lebih dulu, jadi daftar nama tidak
    // langsung terlihat. Ketuk tanggal untuk membukanya.
    val memberGroups = remember(filteredMembers) {
        buildDateGroups(filteredMembers) { it.updatedAtMillis }
    }
    val expandedDays = rememberExpandedDays()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glassSheetContainerColor(),
        scrimColor = glassSheetScrimColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(rembug.name, style = MaterialTheme.typography.headlineSmall)
                    if (rembug.village.isNotBlank()) {
                        Text("Desa ${rembug.village}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (isAdmin) {
                    TextButton(onClick = onAddMember) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Anggota")
                    }
                }
            }

            TagihKuSearchBar(
                query = memberSearch,
                onQueryChange = { memberSearch = it },
                placeholder = "Cari anggota di rembug ini (${members.size})..."
            )

            if (filteredMembers.isEmpty()) {
                Text(
                    "Belum ada anggota yang cocok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    // Tiap tanggal tampil sebagai kartu; nama anggota dibuka dengan ketukan.
                    dateGroupedItems(
                        groups = memberGroups,
                        expandedDays = expandedDays,
                        onToggle = { day -> expandedDays[day] = expandedDays[day] != true },
                        itemKey = { it.id }
                    ) { m ->
                        Card3D(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            elevation = 4.dp,
                            lipDepth = 2.dp,
                            onClick = { onCreateReminder(m) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            m.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            listOf(m.village, m.phone).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Ketuk untuk buat pengingat" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onCreateReminder(m) }) {
                                        Icon(Icons.Filled.Add, contentDescription = "Buat pengingat untuk ${m.fullName}", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                                if (m.phone.isNotBlank() || isAdmin) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (m.phone.isNotBlank()) {
                                            IconButton(onClick = { onDialMember(m.phone) }) {
                                                Icon(Icons.Filled.Call, contentDescription = "Telepon ${m.fullName}", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        if (isAdmin) {
                                            IconButton(onClick = { onEditMember(m) }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit anggota ${m.fullName}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeleteMember(m) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Hapus anggota ${m.fullName}", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RembugFormBottomSheet(
    editingRembug: Rembug?,
    isBusy: Boolean,
    isScheduleOnly: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        code: String,
        name: String,
        village: String,
        meetingDay: String,
        meetingTime: String,
        location: String,
        leaderName: String,
        notes: String,
        reminderEnabled: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var code by remember(editingRembug?.id) { mutableStateOf(editingRembug?.code.orEmpty()) }
    var name by remember(editingRembug?.id) { mutableStateOf(editingRembug?.name.orEmpty()) }
    var village by remember(editingRembug?.id) { mutableStateOf(editingRembug?.village.orEmpty()) }
    var meetingDay by remember(editingRembug?.id) { mutableStateOf(editingRembug?.meetingDay ?: "Senin") }
    var meetingTime by remember(editingRembug?.id) { mutableStateOf(editingRembug?.meetingTime?.ifBlank { "09:00" } ?: "09:00") }
    var location by remember(editingRembug?.id) { mutableStateOf(editingRembug?.location.orEmpty()) }
    var leaderName by remember(editingRembug?.id) { mutableStateOf(editingRembug?.leaderName.orEmpty()) }
    var notes by remember(editingRembug?.id) { mutableStateOf(editingRembug?.notes.orEmpty()) }
    var reminderEnabled by remember(editingRembug?.id) { mutableStateOf(editingRembug?.reminderEnabled ?: false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val dayOptions = remember { listOf(REMBUG_DAILY_LABEL) + INDONESIAN_DAYS }
    val presetTimes = remember { listOf("07:00", "08:00", "09:00", "10:00", "13:00", "14:00", "16:00", "19:30") }
    val (parsedHour, parsedMinute) = remember(meetingTime) { parseMeetingTimeHM(meetingTime) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glassSheetContainerColor(),
        scrimColor = glassSheetScrimColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    isScheduleOnly -> "Atur Jam & Pengingat Rembug"
                    editingRembug == null -> "Tambah Data Rembug"
                    else -> "Edit Data Rembug"
                },
                style = MaterialTheme.typography.headlineSmall
            )
            if (isScheduleOnly && editingRembug != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = editingRembug.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (editingRembug.village.isNotBlank()) {
                            Text(
                                text = "Desa ${editingRembug.village}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text("Desa") },
                    placeholder = { Text("Contoh: KRAMATWATU") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Kode") },
                        placeholder = { Text("RMB-01") },
                        singleLine = true,
                        modifier = Modifier.weight(0.35f)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        label = { Text("Nama Rembug *") },
                        singleLine = true,
                        modifier = Modifier.weight(0.65f).testTag("rembug_name_input")
                    )
                }
            }

            Text("Hari / Frekuensi Pengingat", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dayOptions.forEach { day ->
                    FilterChip(
                        selected = meetingDay.equals(day, ignoreCase = true),
                        onClick = { meetingDay = day },
                        label = { Text(day) },
                        modifier = Modifier.testTag("rembug_day_${day.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Text("Jam Pertemuan / Pengingat", style = MaterialTheme.typography.labelMedium)
            OutlinedButton(
                onClick = { showTimePicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("rembug_pick_time_button")
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pilih Jam: ${formatTimeHM(parsedHour, parsedMinute)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetTimes.forEach { time ->
                    FilterChip(
                        selected = formatTimeHM(parsedHour, parsedMinute) == time,
                        onClick = { meetingTime = time },
                        label = { Text(time) }
                    )
                }
            }

            Surface(
                color = if (reminderEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { reminderEnabled = !reminderEnabled }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Aktifkan Pengingat Rembug",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        val formattedTime = formatTimeHM(parsedHour, parsedMinute)
                        Text(
                            text = when {
                                !reminderEnabled -> "Pengingat untuk rembug ini sedang dimatikan."
                                isDailyRembug(meetingDay) -> "Pengingat harian berbunyi setiap hari pukul $formattedTime (otomatis berulang)."
                                else -> "Pengingat berbunyi setiap $meetingDay pukul $formattedTime (otomatis berulang)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        modifier = Modifier.testTag("rembug_reminder_switch")
                    )
                }
            }

            if (!isScheduleOnly) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Lokasi / Tempat Kumpul") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = leaderName,
                    onValueChange = { leaderName = it },
                    label = { Text("Ketua / Penanggung Jawab") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!error.isNullOrBlank()) {
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val cleanTime = formatTimeHM(parsedHour, parsedMinute)
                    if (name.isBlank()) error = "Nama rembug wajib diisi."
                    else onSave(
                        editingRembug?.id,
                        code,
                        name,
                        village,
                        meetingDay,
                        cleanTime,
                        location,
                        leaderName,
                        notes,
                        reminderEnabled
                    )
                },
                enabled = !isBusy,
                contentPadding = PaddingValues(vertical = 14.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("save_rembug_button")
            ) {
                Text(
                    when {
                        isScheduleOnly -> "Simpan Jam & Pengingat"
                        editingRembug == null -> "Simpan Data Rembug"
                        else -> "Perbarui Rembug"
                    }
                )
            }
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = parsedHour,
            initialMinute = parsedMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam Rembug") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        meetingTime = formatTimeHM(timeState.hour, timeState.minute)
                        showTimePicker = false
                    },
                    modifier = Modifier.testTag("rembug_time_picker_confirm")
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }
}
