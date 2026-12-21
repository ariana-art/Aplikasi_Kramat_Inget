package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.formatRupiah
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.TagihKuSearchBar

@Composable
fun MembersScreen(
    members: List<Member>,
    bills: List<Bill>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onAddMemberClick: () -> Unit,
    onEditMemberClick: (Member) -> Unit,
    onDeleteMember: (Member) -> Unit,
    onCreateBillForMember: (Member) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedRembug by remember { mutableStateOf<String?>(null) }
    var memberPendingDelete by remember { mutableStateOf<Member?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text("Data Anggota", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Text("Input & kelola anggota beserta rembugnya (Admin)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(12.dp))
        TagihKuSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Cari nama, kode, telepon, atau rembug",
            modifier = Modifier.testTag("members_search_input")
        )

        val rembugNames = remember(members) {
            members.mapNotNull { it.rembugName.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
        }
        if (rembugNames.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedRembug == null, onClick = { selectedRembug = null }, label = { Text("Semua (${members.size})") })
                rembugNames.forEach { name ->
                    FilterChip(selected = selectedRembug == name, onClick = { selectedRembug = if (selectedRembug == name) null else name }, label = { Text(name) })
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        val billStatsByMember = remember(bills) {
            bills.groupBy { it.memberId.ifBlank { it.memberName.lowercase() } }
                .mapValues { (_, memberBills) ->
                    val unpaid = memberBills.filter { it.effectiveStatus() != BillStatus.PAID }
                    unpaid.size to unpaid.sumOf { it.amount }
                }
        }
        val filtered = remember(members, searchQuery, selectedRembug) {
            val q = searchQuery.trim().lowercase()
            members.filter { mbr ->
                val matchRembug = selectedRembug == null || mbr.rembugName == selectedRembug
                val matchQuery = q.isEmpty() ||
                    mbr.fullName.lowercase().contains(q) ||
                    mbr.memberCode.lowercase().contains(q) ||
                    mbr.phone.lowercase().contains(q) ||
                    mbr.rembugName.lowercase().contains(q)
                matchRembug && matchQuery
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                title = if (members.isEmpty()) stringResource(R.string.empty_members_title) else "Anggota Tidak Ditemukan",
                description = if (members.isEmpty()) stringResource(R.string.empty_members_desc) else "Coba ubah pencarian atau filter rembug.",
                actionLabel = if (members.isEmpty()) "Tambah Anggota" else null,
                onAction = if (members.isEmpty()) onAddMemberClick else null,
                showIllustration = members.isEmpty()
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)) {
                items(filtered, key = { it.id }) { mbr ->
                    val stats = billStatsByMember[mbr.id] ?: billStatsByMember[mbr.fullName.lowercase()] ?: (0 to 0L)
                    MemberItemCard(
                        member = mbr,
                        activeBillCount = stats.first,
                        activeTotalAmount = stats.second,
                        onEdit = { onEditMemberClick(mbr) },
                        onDelete = { memberPendingDelete = mbr },
                        onAddBill = { onCreateBillForMember(mbr) }
                    )
                }
            }
        }
    }

    memberPendingDelete?.let { mbr ->
        AlertDialog(
            onDismissRequest = { memberPendingDelete = null },
            title = { Text("Hapus Anggota?") },
            text = { Text("Data anggota \"${mbr.fullName}\" (${mbr.memberCode}) akan dihapus dari HP ini.") },
            confirmButton = {
                Button(onClick = { onDeleteMember(mbr); memberPendingDelete = null }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { memberPendingDelete = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun MemberItemCard(
    member: Member,
    activeBillCount: Int,
    activeTotalAmount: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddBill: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                InitialsAvatar(name = member.fullName)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(member.memberCode, member.rembugName).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (member.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                            Text(member.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit anggota", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Hapus anggota", tint = MaterialTheme.colorScheme.error) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (activeBillCount > 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Filled.Groups,
                            contentDescription = null,
                            tint = if (activeBillCount > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (activeBillCount > 0) "$activeBillCount aktif • ${formatRupiah(activeTotalAmount)}" else "Tidak ada tunggakan",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (activeBillCount > 0) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = onAddBill) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tagihan")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberFormBottomSheet(
    editingMember: Member?,
    preselectedRembug: Rembug? = null,
    rembugList: List<Rembug>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        memberCode: String,
        fullName: String,
        phone: String,
        village: String,
        rembugId: String,
        rembugName: String,
        address: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var memberCode by remember { mutableStateOf(editingMember?.memberCode.orEmpty()) }
    var fullName by remember { mutableStateOf(editingMember?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(editingMember?.phone.orEmpty()) }
    var selectedRembug by remember {
        mutableStateOf(
            preselectedRembug ?: rembugList.firstOrNull {
                it.id == editingMember?.rembugId || it.name.equals(editingMember?.rembugName, ignoreCase = true)
            }
        )
    }
    var village by remember { mutableStateOf(editingMember?.village ?: preselectedRembug?.village.orEmpty()) }
    var showRembugPicker by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(editingMember?.address.orEmpty()) }
    var notes by remember { mutableStateOf(editingMember?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (editingMember == null) "Tambah Anggota" else "Edit Data Anggota", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; validationError = null },
                label = { Text("Nama Lengkap *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("member_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = memberCode, onValueChange = { memberCode = it }, label = { Text("Kode Anggota") }, placeholder = { Text("AGT-001") }, singleLine = true, modifier = Modifier.weight(0.45f))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("No. HP / WA") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(0.55f))
            }
            if (rembugList.isNotEmpty()) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { showRembugPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selectedRembug?.let { r ->
                            listOfNotNull(r.village.takeIf { it.isNotBlank() }, r.name).joinToString(" • ")
                        } ?: "Pilih Rembug...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedTextField(value = village, onValueChange = { village = it }, label = { Text("Desa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Alamat") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            if (!validationError.isNullOrBlank()) Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            Button(
                onClick = {
                    if (fullName.isBlank()) validationError = "Nama lengkap anggota wajib diisi."
                    else onSave(
                        editingMember?.id,
                        memberCode,
                        fullName,
                        phone,
                        village.ifBlank { selectedRembug?.village.orEmpty() },
                        selectedRembug?.id.orEmpty(),
                        selectedRembug?.name.orEmpty(),
                        address,
                        notes
                    )
                },
                enabled = !isBusy,
                contentPadding = PaddingValues(vertical = 14.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("save_member_button")
            ) { Text(if (editingMember == null) "Simpan Anggota" else "Perbarui Anggota") }
        }
    }

    if (showRembugPicker) {
        RembugPickerDialog(
            rembugList = rembugList,
            members = emptyList(),
            selectedRembug = selectedRembug,
            onDismiss = { showRembugPicker = false },
            onSelect = { picked ->
                selectedRembug = picked
                if (picked != null && picked.village.isNotBlank()) {
                    village = picked.village
                }
                showRembugPicker = false
            }
        )
    }
}
