package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.PersonAdd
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
import com.example.ui.theme.glassSheetContainerColor
import com.example.ui.theme.glassSheetScrimColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.formatRupiah
import com.example.ui.components.Card3D
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IconOrb3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.TagihKuSearchBar
import com.example.ui.components.buildDateGroups
import com.example.ui.components.dateGroupedItems
import com.example.ui.components.rememberExpandedDays

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersScreen(
    rembugList: List<Rembug>,
    members: List<Member>,
    bills: List<Bill>,
    reports: List<com.example.data.model.MemberReport> = emptyList(),
    proofs: List<com.example.data.model.TransferProof> = emptyList(),
    searchQuery: String,
    isBusy: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onQuickAddMember: (fullName: String, village: String, rembug: Rembug, onSaved: () -> Unit) -> Unit,
    onAddMemberClick: () -> Unit,
    onEditMemberClick: (Member) -> Unit,
    onDeleteMember: (Member) -> Unit,
    onCreateBillForMember: (Member) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val villages = remember(rembugList) {
        rembugList.map { it.village.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    var selectedVillage by remember { mutableStateOf("") }
    var villageExpanded by remember { mutableStateOf(false) }

    val rembugsInVillage = remember(rembugList, selectedVillage) {
        if (selectedVillage.isBlank()) {
            if (villages.isEmpty()) rembugList.sortedBy { it.name.lowercase() } else emptyList()
        } else {
            rembugList.filter { it.village.trim().equals(selectedVillage.trim(), ignoreCase = true) }
                .sortedBy { it.name.lowercase() }
        }
    }

    var selectedRembugId by remember { mutableStateOf("") }
    var rembugExpanded by remember { mutableStateOf(false) }
    val selectedRembug = remember(rembugsInVillage, selectedRembugId) {
        rembugsInVillage.firstOrNull { it.id == selectedRembugId }
    }

    // Keep village and rembug selections valid when data updates (e.g. after online sync)
    LaunchedEffect(villages) {
        if (selectedVillage.isNotBlank() && villages.none { it.equals(selectedVillage, ignoreCase = true) }) {
            selectedVillage = ""
            selectedRembugId = ""
        }
    }
    LaunchedEffect(rembugsInVillage) {
        if (rembugsInVillage.size == 1) {
            selectedRembugId = rembugsInVillage.first().id
        } else if (selectedRembugId.isNotBlank() && rembugsInVillage.none { it.id == selectedRembugId }) {
            selectedRembugId = ""
        }
    }

    var newMemberName by remember { mutableStateOf("") }
    var quickAddError by remember { mutableStateOf<String?>(null) }
    var filterBySelection by remember { mutableStateOf(true) }
    var memberPendingDelete by remember { mutableStateOf<Member?>(null) }
    var profileMember by remember { mutableStateOf<Member?>(null) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var expandedVillage by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedRembugKey by remember { mutableStateOf<String?>(null) }

    val submitQuickAdd: () -> Unit = {
        val trimmedName = newMemberName.trim()
        when {
            villages.isNotEmpty() && selectedVillage.isBlank() -> {
                quickAddError = "Pilih desa terlebih dahulu."
            }
            selectedRembug == null -> {
                quickAddError = "Pilih rembug terlebih dahulu."
            }
            trimmedName.isEmpty() -> {
                quickAddError = "Nama anggota wajib diisi."
            }
            else -> {
                quickAddError = null
                val targetVillage = selectedVillage.ifBlank { selectedRembug.village }
                onQuickAddMember(trimmedName, targetVillage, selectedRembug) {
                    newMemberName = ""
                    filterBySelection = true
                    focusManager.clearFocus()
                }
            }
        }
    }

    val billStatsByMember = remember(bills) {
        bills.groupBy { it.memberId.ifBlank { it.memberName.lowercase() } }
            .mapValues { (_, memberBills) ->
                val unpaid = memberBills.filter { it.effectiveStatus() != BillStatus.PAID }
                unpaid.size to unpaid.sumOf { it.amount }
            }
    }

    // Pencocokan histori HARUS sesuai anggota yang diinput semua petugas:
    // utamakan memberId; cocok nama saja hanya bila desa DAN rembug juga
    // sama, agar anggota bernama sama di desa/rembug lain tidak tercampur.
    fun samePlace(village: String, rembug: String, mbr: Member): Boolean {
        val villageOk = village.isBlank() || mbr.village.isBlank() ||
            village.equals(mbr.village, ignoreCase = true)
        val rembugOk = rembug.isBlank() || mbr.rembugName.isBlank() ||
            rembug.equals(mbr.rembugName, ignoreCase = true)
        return villageOk && rembugOk
    }
    fun billBelongsTo(bill: Bill, mbr: Member): Boolean =
        (bill.memberId.isNotBlank() && bill.memberId == mbr.id) ||
            (bill.memberName.equals(mbr.fullName, ignoreCase = true) &&
                samePlace(bill.village, bill.groupName, mbr))
    fun reportBelongsTo(report: com.example.data.model.MemberReport, mbr: Member): Boolean =
        report.memberName.equals(mbr.fullName, ignoreCase = true) &&
            samePlace(report.village, report.rembugName, mbr)
    fun proofBelongsTo(proof: com.example.data.model.TransferProof, mbr: Member): Boolean =
        (proof.memberId.isNotBlank() && proof.memberId == mbr.id) ||
            (proof.memberName.equals(mbr.fullName, ignoreCase = true) &&
                samePlace(proof.village, proof.rembugName, mbr))
    fun hasData(mbr: Member): Boolean =
        bills.any { billBelongsTo(it, mbr) } ||
            reports.any { reportBelongsTo(it, mbr) } ||
            proofs.any { proofBelongsTo(it, mbr) }

    val filtered = remember(members, searchQuery, filterBySelection, selectedVillage, selectedRembug) {
        val q = searchQuery.trim().lowercase()
        members.filter { mbr ->
            val matchScope = if (!filterBySelection) {
                true
            } else when {
                selectedRembug != null ->
                    mbr.rembugId == selectedRembug.id ||
                        (mbr.rembugName.equals(selectedRembug.name, ignoreCase = true) &&
                            (selectedVillage.isBlank() || mbr.village.isBlank() || mbr.village.equals(selectedVillage, ignoreCase = true)))
                selectedVillage.isNotBlank() ->
                    mbr.village.equals(selectedVillage, ignoreCase = true)
                else -> true
            }
            val matchQuery = q.isEmpty() ||
                mbr.fullName.lowercase().contains(q) ||
                mbr.memberCode.lowercase().contains(q) ||
                mbr.phone.lowercase().contains(q) ||
                mbr.rembugName.lowercase().contains(q) ||
                mbr.village.lowercase().contains(q)
            matchScope && matchQuery
        }.sortedBy { it.fullName.lowercase() }
    }

    // Daftar anggota dikelompokkan per tanggal lebih dulu, jadi nama orang
    // tidak langsung terlihat. Saat mencari, hasil pencarian tampil langsung.
    val cappedList = remember(filtered, filterBySelection, selectedVillage, selectedRembug) {
        if (filtered.size > 200 && (!filterBySelection || (selectedVillage.isBlank() && selectedRembug == null))) {
            filtered.take(200)
        } else {
            filtered
        }
    }
    val memberGroups = remember(cappedList) {
        buildDateGroups(cappedList) { member -> member.updatedAtMillis }
    }
    val expandedMemberDays = rememberExpandedDays()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Data Anggota",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Ketuk desa, lalu rembug, lalu anggota untuk melihat histori",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Tambah cepat disembunyikan agar menu fokus Desa-Rembug-Anggota
        item(key = "quick_add_toggle") {
            OutlinedButton(
                onClick = { showQuickAdd = !showQuickAdd },
                modifier = Modifier.fillMaxWidth().testTag("members_quick_add_toggle")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showQuickAdd) "Tutup Tambah Anggota Cepat" else "Tambah Anggota Cepat")
            }
        }
        if (showQuickAdd) item(key = "quick_add_card") {
            Card3D(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                elevation = 10.dp,
                lipDepth = 3.5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconOrb3D(
                            baseColor = MaterialTheme.colorScheme.primaryContainer,
                            size = 38.dp,
                            shape = RoundedCornerShape(12.dp),
                            elevation = 5.dp
                        ) {
                            Icon(
                                Icons.Filled.PersonAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Tambah Anggota Cepat",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Tersimpan & langsung sinkron ke DATA REMBUG",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (rembugList.isEmpty()) {
                        Text(
                            "Belum ada data desa dan rembug. Tambahkan rembug atau tarik data terlebih dahulu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        // Desa dropdown
                        if (villages.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = villageExpanded,
                                onExpandedChange = { villageExpanded = it },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedVillage,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Desa *") },
                                    placeholder = { Text("Pilih desa") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.LocationCity,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = villageExpanded)
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("quick_village_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = villageExpanded,
                                    onDismissRequest = { villageExpanded = false }
                                ) {
                                    villages.forEach { village ->
                                        DropdownMenuItem(
                                            text = {
                                                val count = rembugList.count { it.village.trim().equals(village, ignoreCase = true) }
                                                Text("$village ($count rembug)")
                                            },
                                            onClick = {
                                                selectedVillage = village
                                                selectedRembugId = ""
                                                villageExpanded = false
                                                quickAddError = null
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Rembug dropdown (filtered by chosen Desa)
                        ExposedDropdownMenuBox(
                            expanded = rembugExpanded,
                            onExpandedChange = {
                                if (villages.isEmpty() || selectedVillage.isNotBlank()) {
                                    rembugExpanded = it
                                } else {
                                    quickAddError = "Pilih desa terlebih dahulu."
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = selectedRembug?.name.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                enabled = villages.isEmpty() || selectedVillage.isNotBlank(),
                                label = { Text("Rembug *") },
                                placeholder = {
                                    Text(
                                        if (villages.isNotEmpty() && selectedVillage.isBlank()) "Pilih desa dulu"
                                        else "Pilih rembug"
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = rembugExpanded)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("quick_rembug_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = rembugExpanded,
                                onDismissRequest = { rembugExpanded = false }
                            ) {
                                rembugsInVillage.forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(r.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        onClick = {
                                            selectedRembugId = r.id
                                            rembugExpanded = false
                                            quickAddError = null
                                        }
                                    )
                                }
                            }
                        }

                        // Nama anggota input (hanya masukan nama saja)
                        OutlinedTextField(
                            value = newMemberName,
                            onValueChange = {
                                newMemberName = it
                                quickAddError = null
                            },
                            label = { Text("Nama Anggota *") },
                            placeholder = { Text("Ketik nama anggota") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitQuickAdd() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_member_name_input")
                        )

                        if (!quickAddError.isNullOrBlank()) {
                            Text(
                                quickAddError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = submitQuickAdd,
                            enabled = !isBusy && rembugList.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quick_add_member_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isBusy) "Menyimpan..." else "Tambah Anggota",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Filter & Search header
        item(key = "list_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val scopeLabel = when {
                        filterBySelection && selectedRembug != null -> "${selectedRembug.name} (${filtered.size})"
                        filterBySelection && selectedVillage.isNotBlank() -> "Desa $selectedVillage (${filtered.size})"
                        else -> "Desa (${filtered.map { it.village }.distinct().size}) • ${filtered.size} anggota"
                    }
                    Text(
                        scopeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedVillage.isNotBlank() || selectedRembug != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        FilterChip(
                            selected = !filterBySelection,
                            onClick = { filterBySelection = !filterBySelection },
                            label = {
                                Text(
                                    if (filterBySelection) "Lihat Semua" else "Sesuai Pilihan",
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("members_filter_toggle_chip")
                        )
                    }
                }
                TagihKuSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Cari nama, desa, atau rembug",
                    modifier = Modifier.testTag("members_search_input")
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty_state") {
                EmptyStateCard(
                    title = if (members.isEmpty()) stringResource(R.string.empty_members_title) else "Anggota Tidak Ditemukan",
                    description = if (members.isEmpty()) {
                        stringResource(R.string.empty_members_desc)
                    } else if (filterBySelection && (selectedVillage.isNotBlank() || selectedRembug != null)) {
                        "Belum ada anggota di pilihan desa/rembug ini atau ubah kata pencarian."
                    } else {
                        "Coba ubah kata pencarian."
                    },
                    actionLabel = if (members.isEmpty()) "Tambah Anggota" else null,
                    onAction = if (members.isEmpty()) onAddMemberClick else null,
                    showIllustration = members.isEmpty()
                )
            }
        } else {
            // Daftar anggota dikelompokkan per tanggal lebih dulu, jadi nama
            // orang tidak langsung terlihat. Saat mencari, hasil langsung tampil.
            if (searchQuery.isNotBlank()) {
                items(cappedList, key = { it.id }) { mbr ->
                    val stats = billStatsByMember[mbr.id]
                        ?: billStatsByMember[mbr.fullName.lowercase()] ?: (0 to 0L)
                    MemberItemCard(
                        member = mbr,
                        activeBillCount = stats.first,
                        activeTotalAmount = stats.second,
                        onEdit = { onEditMemberClick(mbr) },
                        onProfile = { profileMember = mbr },
                        onDelete = { memberPendingDelete = mbr },
                        onAddBill = { onCreateBillForMember(mbr) },
                        hasData = hasData(mbr)
                    )
                }
            } else {
                // Jelajah hierarki saja: Desa -> Rembug -> Anggota.
                val byVillage = filtered.groupBy { it.village.ifBlank { "Tanpa Desa" } }
                    .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                byVillage.forEach { (village, villageMembers) ->
                    val villageOpen = expandedVillage == village
                    item(key = "village_$village") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (villageOpen) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                                .clickable { expandedVillage = if (villageOpen) null else village }
                                .testTag("member_village_$village")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.LocationCity, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Desa $village", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("${villageMembers.map { it.rembugName }.distinct().size} rembug • ${villageMembers.size} anggota",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val villageData = villageMembers.count { hasData(it) }
                                    if (villageData > 0) Text(
                                        "● $villageData anggota ada datanya",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = androidx.compose.ui.graphics.Color(0xFFD97706)
                                    )
                                }
                                Icon(if (villageOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (villageOpen) {
                        val byRembug = villageMembers.groupBy { it.rembugName.ifBlank { "Tanpa Rembug" } }
                            .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                        byRembug.forEach { (rembug, rembugMembers) ->
                            val rembugKey = "$village|$rembug"
                            val rembugOpen = expandedRembugKey == rembugKey
                            item(key = "rembug_$rembugKey") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (rembugOpen) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp)
                                        .clickable { expandedRembugKey = if (rembugOpen) null else rembugKey }
                                        .testTag("member_rembug_$rembugKey")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Groups, contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rembug, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text("${rembugMembers.size} anggota", style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            val rembugData = rembugMembers.count { hasData(it) }
                                            if (rembugData > 0) Text(
                                                "● $rembugData anggota ada datanya",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = androidx.compose.ui.graphics.Color(0xFFD97706)
                                            )
                                        }
                                        Icon(if (rembugOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            if (rembugOpen) {
                                items(rembugMembers.sortedBy { it.fullName.lowercase() }, key = { it.id }) { mbr ->
                                    val stats = billStatsByMember[mbr.id]
                                        ?: billStatsByMember[mbr.fullName.lowercase()] ?: (0 to 0L)
                                    Box(modifier = Modifier.padding(start = 36.dp)) {
                                        MemberItemCard(
                                            member = mbr,
                                            activeBillCount = stats.first,
                                            activeTotalAmount = stats.second,
                                            onEdit = { onEditMemberClick(mbr) },
                                            onProfile = { profileMember = mbr },
                                            onDelete = { memberPendingDelete = mbr },
                                            onAddBill = { onCreateBillForMember(mbr) },
                                            hasData = hasData(mbr)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    profileMember?.let { mbr ->
        val context = androidx.compose.ui.platform.LocalContext.current
        val memberBills = bills.filter { billBelongsTo(it, mbr) }
            .distinctBy { it.id }
            .sortedByDescending { it.dueDateMillis }
        val active = memberBills.filter { it.effectiveStatus() != BillStatus.PAID }
        val overdueBills = memberBills.filter { it.effectiveStatus() == BillStatus.OVERDUE }
        val paid = memberBills.count { it.effectiveStatus() == BillStatus.PAID }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { profileMember = null },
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Kepala profil hijau persis mockup
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = androidx.compose.ui.graphics.Color(0xFF14532D),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = androidx.compose.ui.graphics.Color(0xFFFACC15),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mbr.fullName.trim().take(1).uppercase().ifBlank { "A" },
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = androidx.compose.ui.graphics.Color(0xFF422006)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mbr.fullName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = androidx.compose.ui.graphics.Color.White
                            )
                            val meta = listOf(mbr.village, mbr.rembugName)
                                .filter { it.isNotBlank() }.joinToString(" • ")
                            if (meta.isNotBlank()) Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = androidx.compose.ui.graphics.Color(0xFFDCFCE7)
                            )
                            if (mbr.phone.isNotBlank()) Text(
                                text = "WA: ${mbr.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = androidx.compose.ui.graphics.Color(0xFFDCFCE7)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val digits = mbr.phone.filter { it.isDigit() }
                            val waNumber = if (digits.startsWith("0")) "62" + digits.drop(1) else digits
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse("https://wa.me/$waNumber")
                                    )
                                )
                            }
                        },
                        enabled = mbr.phone.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("member_profile_wa")
                    ) { Text("WA Anggota") }
                    OutlinedButton(
                        onClick = { profileMember = null; onCreateBillForMember(mbr) },
                        modifier = Modifier.weight(1f).testTag("member_profile_add_bill")
                    ) { Text("Buat Pengingat") }
                    OutlinedButton(
                        onClick = { profileMember = null; onEditMemberClick(mbr) },
                        modifier = Modifier.weight(0.7f)
                    ) { Text("Edit") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    listOf(
                        "${memberBills.size}x" to "TOTAL JADWAL",
                        "${paid}x" to "SELESAI",
                        "${overdueBills.size}" to "LEWAT TEMPO"
                    ).forEach { (value, label) ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (label == "LEWAT TEMPO" && overdueBills.isNotEmpty())
                                        MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (active.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (overdueBills.isNotEmpty()) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tagihan aktif (${active.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                if (overdueBills.isNotEmpty()) Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = androidx.compose.ui.graphics.Color(0xFFFEE2E2)
                                ) {
                                    Text(
                                        text = "${overdueBills.size} lewat tempo",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = androidx.compose.ui.graphics.Color(0xFF991B1B),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Text(
                                text = formatRupiah(active.sumOf { it.amount }),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            active.firstOrNull()?.let { next ->
                                Text(
                                    text = "Berikutnya: ${next.title} • " +
                                        com.example.data.model.formatShortDate(next.dueDateMillis) +
                                        if (next.promiseCount > 0) " • janji ke-${next.promiseCount}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "HISTORI LENGKAP: TAGIH • KUNJUNGAN • TRANSFER (SEMUA PETUGAS)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                val memberReports = reports.filter { reportBelongsTo(it, mbr) }
                    .distinctBy { it.id }
                val memberProofs = proofs.filter { proofBelongsTo(it, mbr) }
                    .distinctBy { it.id }
                data class Histori(val time: Long, val title: String, val detail: String, val keterangan: String, val color: androidx.compose.ui.graphics.Color)
                val histori = (
                    memberBills.map { bill ->
                        Histori(
                            bill.dueDateMillis,
                            "Penagihan: " + bill.title.ifBlank { bill.memberName } +
                                if (bill.amount > 0) " • ${formatRupiah(bill.amount)}" else "",
                            com.example.data.model.formatShortDate(bill.dueDateMillis) + " • " +
                                when (bill.effectiveStatus()) {
                                    BillStatus.PAID -> "Selesai/lunas"
                                    BillStatus.OVERDUE -> "Lewat tempo"
                                    else -> "Aktif"
                                } + if (bill.createdBy.isNotBlank()) " • oleh ${bill.createdBy}" else "",
                            listOf(bill.notes, bill.promiseNote).filter { it.isNotBlank() }.distinct().joinToString(" • "),
                            when (bill.effectiveStatus()) {
                                BillStatus.PAID -> androidx.compose.ui.graphics.Color(0xFF22C55E)
                                BillStatus.OVERDUE -> androidx.compose.ui.graphics.Color(0xFFEF4444)
                                else -> androidx.compose.ui.graphics.Color(0xFFFACC15)
                            }
                        )
                    } + memberReports.map { r ->
                        Histori(
                            r.capturedAtMillis,
                            "Kunjungan / Report foto",
                            com.example.data.model.formatShortDate(r.capturedAtMillis) +
                                if (r.createdBy.isNotBlank()) " • oleh ${r.createdBy}" else "" +
                                if (r.address.isNotBlank()) " • ${r.address}" else "",
                            r.note,
                            androidx.compose.ui.graphics.Color(0xFFEC4899)
                        )
                    } + memberProofs.map { t ->
                        Histori(
                            t.transferDateMillis,
                            "Bukti transfer" + if (t.amount > 0) " • ${formatRupiah(t.amount)}" else "",
                            com.example.data.model.formatShortDate(t.transferDateMillis) +
                                if (t.createdBy.isNotBlank()) " • oleh ${t.createdBy}" else "",
                            t.notes,
                            androidx.compose.ui.graphics.Color(0xFF0EA5E9)
                        )
                    }
                ).sortedByDescending { it.time }
                if (histori.isEmpty()) {
                    Text(
                        text = "Belum ada histori penagihan, kunjungan, atau transfer untuk anggota ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    histori.take(40).forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = h.color,
                                modifier = Modifier.padding(top = 5.dp).size(10.dp)
                            ) {}
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = h.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = h.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (h.keterangan.isNotBlank()) Text(
                                    text = "Keterangan: ${h.keterangan}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    memberPendingDelete?.let { mbr ->
        AlertDialog(
            onDismissRequest = { memberPendingDelete = null },
            title = { Text("Hapus Anggota?") },
            text = {
                val rembugInfo = listOf(mbr.village, mbr.rembugName).filter { it.isNotBlank() }.joinToString(" • ")
                val suffix = if (rembugInfo.isNotBlank()) " ($rembugInfo)" else ""
                Text("Data anggota \"${mbr.fullName}\"$suffix akan dihapus dan disinkronkan ke DATA REMBUG.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMember(mbr)
                        memberPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { memberPendingDelete = null }) { Text("Batal") }
            }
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
    onAddBill: () -> Unit,
    onProfile: () -> Unit = onEdit,
    hasData: Boolean = false
) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        elevation = 8.dp,
        lipDepth = 3.dp,
        onClick = onProfile,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                InitialsAvatar(name = member.fullName)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (hasData) "● ${member.fullName}" else member.fullName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (hasData) FontWeight.ExtraBold else FontWeight.Normal
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasData) Text(
                        "Ada data histori (semua petugas)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = androidx.compose.ui.graphics.Color(0xFFD97706)
                    )
                    val meta = listOf(member.village, member.rembugName).filter { it.isNotBlank() }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (member.phone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.Call,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                member.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit anggota",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Hapus anggota",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (activeBillCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$activeBillCount aktif • ${formatRupiah(activeTotalAmount)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    TextButton(onClick = onAddBill) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pengingat")
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onAddBill) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pengingat")
                    }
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
    var memberCode by rememberSaveable { mutableStateOf(editingMember?.memberCode.orEmpty()) }
    var fullName by rememberSaveable { mutableStateOf(editingMember?.fullName.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(editingMember?.phone.orEmpty()) }
    val initialRembug = remember(editingMember, preselectedRembug, rembugList) {
        preselectedRembug ?: rembugList.firstOrNull {
            it.id == editingMember?.rembugId ||
                (it.name.equals(editingMember?.rembugName, ignoreCase = true) &&
                    (editingMember?.village.isNullOrBlank() || it.village.equals(editingMember?.village, ignoreCase = true)))
        }
    }
    var selectedRembugId by rememberSaveable { mutableStateOf(initialRembug?.id) }
    var selectedRembug by remember(selectedRembugId, rembugList) {
        mutableStateOf(
            selectedRembugId?.let { id -> rembugList.firstOrNull { it.id == id } } ?: initialRembug
        )
    }
    var village by rememberSaveable { mutableStateOf(editingMember?.village ?: preselectedRembug?.village.orEmpty()) }
    var showRembugPicker by rememberSaveable { mutableStateOf(false) }
    var address by rememberSaveable { mutableStateOf(editingMember?.address.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(editingMember?.notes.orEmpty()) }
    var showOptionalFields by rememberSaveable { mutableStateOf(editingMember != null) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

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
                if (editingMember == null) "Tambah Anggota" else "Edit Data Anggota",
                style = MaterialTheme.typography.headlineSmall
            )
            if (rembugList.isNotEmpty()) {
                OutlinedButton(
                    onClick = { showRembugPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = selectedRembug?.let { r ->
                            listOfNotNull(r.village.takeIf { it.isNotBlank() }, r.name).joinToString(" • ")
                        } ?: "Pilih Desa & Rembug...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; validationError = null },
                label = { Text("Nama Lengkap *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_name_input")
            )
            TextButton(
                onClick = { showOptionalFields = !showOptionalFields },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Icon(
                    if (showOptionalFields) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showOptionalFields) "Sembunyikan Info Tambahan" else "Info Tambahan (Opsional)")
            }
            if (showOptionalFields) {
                OutlinedTextField(
                    value = memberCode,
                    onValueChange = { memberCode = it },
                    label = { Text("Kode Anggota") },
                    placeholder = { Text("AGT-001") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("No. HP / WA") },
                    placeholder = { Text("Ketik atau pilih ikon kontak") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    trailingIcon = {
                        com.example.ui.components.ContactPickerIconButton(
                            testTag = "member_pick_contact_button",
                            onContactPicked = { picked ->
                                phone = picked.phone
                                if (fullName.isBlank() && picked.name.isNotBlank()) {
                                    fullName = picked.name
                                }
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("member_phone_input")
                )
                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text("Desa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat") },
                    minLines = 2,
                    maxLines = 3,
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
            if (!validationError.isNullOrBlank()) {
                Text(
                    validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Button(
                onClick = {
                    if (fullName.isBlank()) {
                        validationError = "Nama lengkap anggota wajib diisi."
                    } else if (rembugList.isNotEmpty() && selectedRembug == null) {
                        validationError = "Pilih desa & rembug terlebih dahulu."
                    } else {
                        onSave(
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
                    }
                },
                enabled = !isBusy,
                contentPadding = PaddingValues(vertical = 14.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_member_button")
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
                selectedRembugId = picked?.id
                selectedRembug = picked
                if (picked != null && picked.village.isNotBlank()) {
                    village = picked.village
                }
                showRembugPicker = false
            }
        )
    }
}
