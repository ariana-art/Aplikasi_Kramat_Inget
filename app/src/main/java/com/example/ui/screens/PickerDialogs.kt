package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.ui.components.TagihKuSearchBar
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassDialogContainerColor

@Composable
fun RembugPickerDialog(
    rembugList: List<Rembug>,
    members: List<Member>,
    selectedRembug: Rembug?,
    allowClearAll: Boolean = false,
    onDismiss: () -> Unit,
    onSelect: (Rembug?) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedVillage by remember { mutableStateOf<String?>(null) }

    val villages = remember(rembugList) {
        rembugList.mapNotNull { it.village.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
    }

    val memberCountByRembugKey = remember(members) {
        members.groupingBy { "${it.village.trim().lowercase()}|${it.rembugName.trim().lowercase()}" }
            .eachCount()
    }

    val filtered = remember(rembugList, search, selectedVillage) {
        val q = search.trim().lowercase()
        rembugList.filter { r ->
            val matchVillage = selectedVillage == null || r.village.equals(selectedVillage, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                r.name.lowercase().contains(q) ||
                r.village.lowercase().contains(q) ||
                r.code.lowercase().contains(q)
            matchVillage && matchQuery
        }.sortedWith(compareBy({ it.village.lowercase() }, { it.name.lowercase() }))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = glassDialogContainerColor(),
            border = BorderStroke(1.dp, glassBorderColor()),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pilih Rembug", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${filtered.size} rembug tersedia",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                TagihKuSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Cari nama rembug atau desa...",
                    modifier = Modifier.testTag("rembug_picker_search")
                )

                if (villages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedVillage == null,
                            onClick = { selectedVillage = null },
                            label = { Text("Semua Desa") }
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

                if (allowClearAll) {
                    Surface(
                        color = if (selectedRembug == null) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(null) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Semua Rembug (Tanpa Filter)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (selectedRembug == null) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Rembug tidak ditemukan", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Coba ubah kata kunci atau filter desa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(filtered, key = { it.id }) { r ->
                            val isSelected = selectedRembug?.id == r.id
                            val count = memberCountByRembugKey["${r.village.trim().lowercase()}|${r.name.trim().lowercase()}"] ?: 0
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(r) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = r.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (r.village.isNotBlank()) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = r.village,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (count > 0) {
                                                Text(
                                                    text = (if (r.village.isNotBlank()) "• " else "") + "$count anggota",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Terpilih",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Tutup") }
                }
            }
        }
    }
}

@Composable
fun MultiRembugPickerDialog(
    rembugList: List<Rembug>,
    members: List<Member> = emptyList(),
    selectedRembugNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedVillage by remember { mutableStateOf<String?>(null) }
    var draftSelection by remember(selectedRembugNames) {
        val initial = LinkedHashMap<String, String>()
        selectedRembugNames.forEach { raw ->
            val cleaned = raw.trim()
            if (cleaned.isNotEmpty()) {
                initial.putIfAbsent(cleaned.lowercase(), cleaned)
            }
        }
        mutableStateOf(initial.toMap())
    }

    val villages = remember(rembugList) {
        rembugList.mapNotNull { it.village.trim().takeIf(String::isNotEmpty) }.distinct().sorted()
    }

    val memberCountByRembugKey = remember(members) {
        members.groupingBy { "${it.village.trim().lowercase()}|${it.rembugName.trim().lowercase()}" }
            .eachCount()
    }

    val filtered = remember(rembugList, search, selectedVillage) {
        val q = search.trim().lowercase()
        rembugList.filter { r ->
            val matchVillage = selectedVillage == null || r.village.equals(selectedVillage, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                r.name.lowercase().contains(q) ||
                r.village.lowercase().contains(q) ||
                r.code.lowercase().contains(q)
            matchVillage && matchQuery
        }.sortedWith(compareBy({ it.village.lowercase() }, { it.name.lowercase() }))
    }

    val toggleRembug: (Rembug) -> Unit = { r ->
        val key = r.name.trim().lowercase()
        if (key.isNotEmpty()) {
            val next = LinkedHashMap(draftSelection)
            if (next.containsKey(key)) {
                next.remove(key)
            } else {
                next[key] = r.name.trim()
            }
            draftSelection = next
        }
    }

    val allFilteredSelected = remember(filtered, draftSelection) {
        filtered.isNotEmpty() && filtered.all { draftSelection.containsKey(it.name.trim().lowercase()) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = glassDialogContainerColor(),
            border = BorderStroke(1.dp, glassBorderColor()),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 650.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pilih Rembug", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (draftSelection.isEmpty()) {
                                "${filtered.size} rembug tersedia • Bisa pilih lebih dari satu"
                            } else {
                                "${draftSelection.size} dipilih dari ${rembugList.size} rembug"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                TagihKuSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Cari nama rembug atau desa...",
                    modifier = Modifier.testTag("multi_rembug_picker_search")
                )

                if (villages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedVillage == null,
                            onClick = { selectedVillage = null },
                            label = { Text("Semua Desa") }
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

                Surface(
                    color = if (draftSelection.isEmpty()) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { draftSelection = emptyMap() }
                        .testTag("multi_rembug_select_all_none")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Semua Rembug (Tanpa Filter)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (draftSelection.isEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Dipilih",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (filtered.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                val next = LinkedHashMap(draftSelection)
                                if (allFilteredSelected) {
                                    filtered.forEach { next.remove(it.name.trim().lowercase()) }
                                } else {
                                    filtered.forEach { r ->
                                        val key = r.name.trim().lowercase()
                                        if (key.isNotEmpty()) next[key] = r.name.trim()
                                    }
                                }
                                draftSelection = next
                            },
                            modifier = Modifier.testTag("multi_rembug_toggle_visible_button")
                        ) {
                            Text(
                                text = when {
                                    allFilteredSelected && selectedVillage != null -> "Batal pilih $selectedVillage"
                                    allFilteredSelected -> "Batal pilih semua tampil"
                                    selectedVillage != null -> "Pilih semua $selectedVillage (${filtered.size})"
                                    else -> "Pilih semua tampil (${filtered.size})"
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (draftSelection.isNotEmpty()) {
                            TextButton(
                                onClick = { draftSelection = emptyMap() },
                                modifier = Modifier.testTag("multi_rembug_clear_button")
                            ) {
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Rembug tidak ditemukan", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Coba ubah kata kunci atau filter desa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(filtered, key = { it.id }) { r ->
                            val isSelected = draftSelection.containsKey(r.name.trim().lowercase())
                            val count = memberCountByRembugKey["${r.village.trim().lowercase()}|${r.name.trim().lowercase()}"] ?: 0
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { toggleRembug(r) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = r.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (r.village.isNotBlank()) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = r.village,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (count > 0) {
                                                Text(
                                                    text = (if (r.village.isNotBlank()) "• " else "") + "$count anggota",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { toggleRembug(r) }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal")
                    }
                    Button(
                        onClick = { onConfirm(draftSelection.values.toList()) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("multi_rembug_confirm_button")
                    ) {
                        Text(
                            if (draftSelection.isEmpty()) "Terapkan (Semua)"
                            else "Terapkan (${draftSelection.size})"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MemberPickerDialog(
    rembugLabel: String,
    members: List<Member>,
    selectedMember: Member?,
    onDismiss: () -> Unit,
    onSelect: (Member) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(members, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) members.sortedBy { it.fullName.lowercase() }
        else members.filter {
            it.fullName.lowercase().contains(q) ||
                it.memberCode.lowercase().contains(q) ||
                it.phone.lowercase().contains(q)
        }.sortedBy { it.fullName.lowercase() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = glassDialogContainerColor(),
            border = BorderStroke(1.dp, glassBorderColor()),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pilih Anggota", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Rembug: $rembugLabel (${filtered.size} anggota)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                TagihKuSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Cari nama anggota...",
                    modifier = Modifier.testTag("member_picker_search")
                )

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Anggota tidak ditemukan", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Pastikan rembug yang dipilih memiliki data anggota.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(filtered, key = { it.id }) { m ->
                            val isSelected = selectedMember?.id == m.id
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(m) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.fullName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val detail = listOf(m.village, m.phone)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                        if (detail.isNotBlank()) {
                                            Text(
                                                text = detail,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Terpilih",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Tutup") }
                }
            }
        }
    }
}
