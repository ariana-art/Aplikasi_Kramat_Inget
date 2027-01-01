package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Bill
import com.example.data.model.BillPurpose
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.Member
import com.example.data.model.RecurrenceRule
import com.example.data.model.Rembug
import com.example.data.model.formatDateTime
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.data.model.formatTimeHM
import com.example.ui.components.BillPurposeTag
import com.example.ui.components.BillSourceTag
import com.example.ui.components.BillStatusBadge
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayAmberContainer
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillFormBottomSheet(
    editingBill: Bill?,
    preselectedMember: Member?,
    members: List<Member>,
    rembugList: List<Rembug>,
    defaultReminderHour: Int,
    defaultReminderMinute: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        existingStatus: BillStatus,
        memberId: String,
        memberCode: String,
        memberName: String,
        memberPhone: String,
        village: String,
        rembugName: String,
        purpose: BillPurpose,
        title: String,
        amount: Long,
        dueDateMillis: Long,
        reminderTimeMillis: Long,
        reminderEnabled: Boolean,
        notes: String,
        source: BillSource,
        recurrence: RecurrenceRule
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 1. Keperluan (Tagihan / Kunjungan)
    var selectedPurposeName by rememberSaveable {
        mutableStateOf((editingBill?.parsedPurpose ?: BillPurpose.TAGIHAN).name)
    }
    val selectedPurpose = remember(selectedPurposeName) {
        BillPurpose.entries.firstOrNull { it.name == selectedPurposeName } ?: BillPurpose.TAGIHAN
    }

    // 2. Rembug (auto-linked from editingBill / preselectedMember)
    val initialRembug = remember(editingBill, preselectedMember, rembugList) {
        val targetName = editingBill?.groupName ?: preselectedMember?.rembugName.orEmpty()
        val targetVillage = editingBill?.village ?: preselectedMember?.village.orEmpty()
        if (targetName.isBlank()) null
        else rembugList.firstOrNull {
            it.name.equals(targetName, ignoreCase = true) &&
                (targetVillage.isBlank() || it.village.equals(targetVillage, ignoreCase = true))
        } ?: rembugList.firstOrNull { it.name.equals(targetName, ignoreCase = true) }
    }
    var selectedRembugId by rememberSaveable { mutableStateOf(initialRembug?.id) }
    val selectedRembug = remember(selectedRembugId, rembugList, initialRembug) {
        selectedRembugId?.let { id -> rembugList.firstOrNull { it.id == id } } ?: initialRembug
    }
    var showRembugPicker by rememberSaveable { mutableStateOf(false) }

    // 3. Anggota (OTOMATIS tergantung Rembug yang dipilih)
    val membersInSelectedRembug = remember(selectedRembug, members) {
        val r = selectedRembug ?: return@remember emptyList()
        members.filter { m ->
            m.rembugId == r.id || (
                m.rembugName.equals(r.name, ignoreCase = true) &&
                    (r.village.isBlank() || m.village.isBlank() || m.village.equals(r.village, ignoreCase = true))
                )
        }.sortedBy { it.fullName.lowercase() }
    }

    val initialMember = remember(editingBill, preselectedMember, members) {
        preselectedMember ?: members.firstOrNull { it.id == editingBill?.memberId }
    }
    var selectedMemberId by rememberSaveable { mutableStateOf(initialMember?.id) }
    var memberResetByRembug by rememberSaveable { mutableStateOf(false) }
    val selectedMember = remember(selectedMemberId, memberResetByRembug, members, initialMember) {
        when {
            memberResetByRembug -> selectedMemberId?.let { id -> members.firstOrNull { it.id == id } }
            selectedMemberId != null -> members.firstOrNull { it.id == selectedMemberId } ?: initialMember
            else -> initialMember
        }
    }
    var showMemberPicker by rememberSaveable { mutableStateOf(false) }

    // 4. Tanggal & Jam
    val initialCal = remember(editingBill, defaultReminderHour, defaultReminderMinute) {
        Calendar.getInstance().apply {
            if (editingBill != null && editingBill.dueDateMillis > 0L) {
                timeInMillis = editingBill.dueDateMillis
            } else {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, defaultReminderHour.coerceIn(0, 23))
                set(Calendar.MINUTE, defaultReminderMinute.coerceIn(0, 59))
            }
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    var selectedDateMillis by rememberSaveable { mutableLongStateOf(initialCal.timeInMillis) }
    var selectedHour by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val combinedDateTimeMillis = remember(selectedDateMillis, selectedHour, selectedMinute) {
        Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // Optional collapsible extras
    var showExtras by rememberSaveable {
        mutableStateOf(
            (editingBill?.amount ?: 0L) > 0L ||
                !editingBill?.memberPhone.isNullOrBlank() ||
                !editingBill?.notes.isNullOrBlank()
        )
    }
    var amountText by rememberSaveable {
        mutableStateOf(editingBill?.amount?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var phoneText by rememberSaveable {
        mutableStateOf(editingBill?.memberPhone ?: preselectedMember?.phone.orEmpty())
    }
    var notesText by rememberSaveable { mutableStateOf(editingBill?.notes.orEmpty()) }
    var reminderEnabled by rememberSaveable { mutableStateOf(editingBill?.reminderEnabled ?: true) }
    var selectedRecurrenceName by rememberSaveable {
        mutableStateOf((editingBill?.parsedRecurrence ?: RecurrenceRule.NONE).name)
    }
    val selectedRecurrence = remember(selectedRecurrenceName) {
        RecurrenceRule.entries.firstOrNull { it.name == selectedRecurrenceName } ?: RecurrenceRule.NONE
    }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    var showSaveConfirmation by rememberSaveable { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingBill == null) "Buat Pengingat Baru" else "Edit Pengingat",
                style = MaterialTheme.typography.headlineSmall
            )

            // STEP 1: KEPERLUAN
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepLabel(number = "1", title = "Keperluan")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PurposeOptionCard(
                        label = "Tagihan",
                        icon = Icons.Filled.ReceiptLong,
                        selected = selectedPurpose == BillPurpose.TAGIHAN,
                        onClick = { selectedPurposeName = BillPurpose.TAGIHAN.name },
                        modifier = Modifier.weight(1f).testTag("purpose_tagihan_button")
                    )
                    PurposeOptionCard(
                        label = "Kunjungan",
                        icon = Icons.Filled.DirectionsWalk,
                        selected = selectedPurpose == BillPurpose.KUNJUNGAN,
                        onClick = { selectedPurposeName = BillPurpose.KUNJUNGAN.name },
                        modifier = Modifier.weight(1f).testTag("purpose_kunjungan_button")
                    )
                }
            }

            // STEP 2: REMBUG
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StepLabel(number = "2", title = "Rembug")
                PickerFieldCard(
                    icon = Icons.Filled.Groups,
                    label = selectedRembug?.name ?: "Pilih Rembug...",
                    subtitle = selectedRembug?.let { r ->
                        val count = membersInSelectedRembug.size
                        listOf(
                            r.village.takeIf { it.isNotBlank() }?.let { "Desa $it" },
                            "$count anggota"
                        ).filterNotNull().joinToString(" • ")
                    } ?: "${rembugList.size} rembug tersedia (bisa filter per desa)",
                    isPlaceholder = selectedRembug == null,
                    enabled = true,
                    onClick = {
                        validationError = null
                        showRembugPicker = true
                    },
                    modifier = Modifier.testTag("select_rembug_field")
                )
            }

            // STEP 3: ANGGOTA (Otomatis tergantung Rembug)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StepLabel(number = "3", title = "Anggota")
                val canPickMember = selectedRembug != null
                PickerFieldCard(
                    icon = Icons.Filled.Person,
                    label = when {
                        !canPickMember -> "Pilih rembug terlebih dahulu"
                        selectedMember != null -> selectedMember!!.fullName
                        else -> "Pilih Anggota (${membersInSelectedRembug.size} tersedia)..."
                    },
                    subtitle = when {
                        !canPickMember -> "Daftar anggota otomatis mengikuti rembug"
                        selectedMember != null -> listOf(
                            selectedMember!!.village.takeIf { it.isNotBlank() }?.let { "Desa $it" },
                            selectedMember!!.rembugName
                        ).filterNotNull().joinToString(" • ")
                        else -> "Otomatis dari rembug ${selectedRembug!!.name}"
                    },
                    isPlaceholder = selectedMember == null,
                    enabled = canPickMember,
                    onClick = {
                        validationError = null
                        showMemberPicker = true
                    },
                    modifier = Modifier.testTag("select_member_field")
                )
            }

            // STEP 4: TANGGAL DAN JAM
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepLabel(number = "4", title = "Tanggal dan Jam")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        modifier = Modifier.weight(1.25f).testTag("select_date_button")
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(formatShortDate(combinedDateTimeMillis), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        modifier = Modifier.weight(0.75f).testTag("select_time_button")
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(formatTimeHM(selectedHour, selectedMinute), maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(8 to 0, 9 to 0, 10 to 0, 13 to 0, 15 to 0, 16 to 0).forEach { (h, m) ->
                        FilterChip(
                            selected = selectedHour == h && selectedMinute == m,
                            onClick = { selectedHour = h; selectedMinute = m },
                            label = { Text(formatTimeHM(h, m)) }
                        )
                    }
                }
            }

            // STEP 5: JADWAL RUTIN / BERULANG OTOMATIS
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepLabel(number = "5", title = "Ulangi Jadwal (Otomatis)")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecurrenceRule.entries.forEach { rule ->
                        FilterChip(
                            selected = selectedRecurrence == rule,
                            onClick = { selectedRecurrenceName = rule.name },
                            leadingIcon = if (rule != RecurrenceRule.NONE && selectedRecurrence == rule) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Autorenew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(rule.label) },
                            modifier = Modifier.testTag("recurrence_chip_${rule.name.lowercase()}")
                        )
                    }
                }
                if (selectedRecurrence != RecurrenceRule.NONE) {
                    Text(
                        text = "Saat ditandai selesai/lunas, jadwal ${selectedRecurrence.label.lowercase()} berikutnya otomatis dibuat.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Optional collapsible section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showExtras = !showExtras },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Opsi Tambahan (Opsional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showExtras) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Tampilkan opsi tambahan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showExtras) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Aktifkan Alarm Notifikasi", style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                            }
                            OutlinedTextField(
                                value = amountText.filter(Char::isDigit)
                                    .reversed().chunked(3).joinToString(".").reversed(),
                                onValueChange = { amountText = it.filter(Char::isDigit) },
                                label = { Text("Nominal Tagihan (Opsional)") },
                                prefix = { Text("Rp ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("bill_amount_input")
                            )
                            OutlinedTextField(
                                value = phoneText,
                                onValueChange = { phoneText = it },
                                label = { Text("No. HP / WA (Opsional)") },
                                placeholder = { Text("Ketik atau pilih ikon kontak") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                trailingIcon = {
                                    com.example.ui.components.ContactPickerIconButton(
                                        testTag = "bill_pick_contact_button",
                                        onContactPicked = { picked -> phoneText = picked.phone }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("bill_phone_input")
                            )
                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                label = { Text("Catatan (Opsional)") },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val r = selectedRembug
                    val m = selectedMember
                    when {
                        r == null -> validationError = "Pilih rembug terlebih dahulu."
                        m == null -> validationError = "Pilih anggota terlebih dahulu."
                        else -> {
                            validationError = null
                            showSaveConfirmation = true
                        }
                    }
                },
                enabled = !isBusy,
                contentPadding = PaddingValues(vertical = 15.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("save_bill_button")
            ) {
                Text(if (editingBill == null) "Simpan Pengingat" else "Simpan Perubahan")
            }
        }
    }

    if (showSaveConfirmation && selectedRembug != null && selectedMember != null) {
        val r = selectedRembug!!
        val m = selectedMember!!
        val amount = amountText.toLongOrNull() ?: 0L
        AlertDialog(
            onDismissRequest = { showSaveConfirmation = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(if (editingBill == null) "Konfirmasi Simpan Data" else "Konfirmasi Perubahan Data")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pastikan data berikut sudah benar sebelum disimpan dan dikirim ke database online:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Keperluan: ${selectedPurpose.label}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Anggota: ${m.fullName}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Rembug: ${r.name}${r.village.takeIf { it.isNotBlank() }?.let { " • Desa $it" }.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                            Text("Jadwal: ${formatShortDate(combinedDateTimeMillis)} • ${formatTimeHM(selectedHour, selectedMinute)}", style = MaterialTheme.typography.bodySmall)
                            if (selectedRecurrence != RecurrenceRule.NONE) {
                                Text("Rutin: ${selectedRecurrence.label}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (amount > 0L) {
                                Text("Nominal: ${formatRupiah(amount)}", style = MaterialTheme.typography.bodySmall)
                            }
                            val displayPhone = phoneText.ifBlank { m.phone }
                            if (displayPhone.isNotBlank()) {
                                Text("No. HP/WA: $displayPhone", style = MaterialTheme.typography.bodySmall)
                            }
                            if (notesText.isNotBlank()) {
                                Text("Catatan: $notesText", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveConfirmation = false
                        val autoTitle = editingBill?.title?.takeIf { it.isNotBlank() }
                            ?: "${selectedPurpose.label} • ${m.fullName}"
                        onSave(
                            editingBill?.id,
                            editingBill?.parsedStatus ?: BillStatus.PENDING,
                            m.id,
                            m.memberCode.ifBlank { "AGT" },
                            m.fullName,
                            phoneText.ifBlank { m.phone },
                            r.village.ifBlank { m.village },
                            r.name,
                            selectedPurpose,
                            autoTitle,
                            amount,
                            combinedDateTimeMillis,
                            combinedDateTimeMillis,
                            reminderEnabled,
                            notesText,
                            editingBill?.parsedSource ?: BillSource.MANUAL,
                            selectedRecurrence
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("confirm_save_bill_button")
                ) {
                    Text("Ya, Simpan & Kirim")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSaveConfirmation = false },
                    enabled = !isBusy
                ) {
                    Text("Periksa Lagi")
                }
            }
        )
    }

    if (showRembugPicker) {
        RembugPickerDialog(
            rembugList = rembugList,
            members = members,
            selectedRembug = selectedRembug,
            onDismiss = { showRembugPicker = false },
            onSelect = { picked ->
                if (picked != null && picked.id != selectedRembug?.id) {
                    selectedRembugId = picked.id
                    // Auto-reset member so it always belongs to the chosen Rembug
                    selectedMemberId = null
                    memberResetByRembug = true
                }
                showRembugPicker = false
            }
        )
    }

    if (showMemberPicker && selectedRembug != null) {
        MemberPickerDialog(
            rembugLabel = selectedRembug!!.name,
            members = membersInSelectedRembug,
            selectedMember = selectedMember,
            onDismiss = { showMemberPicker = false },
            onSelect = { picked ->
                selectedMemberId = picked.id
                memberResetByRembug = false
                if (phoneText.isBlank() && picked.phone.isNotBlank()) {
                    phoneText = picked.phone
                }
                showMemberPicker = false
            }
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { picked ->
                        selectedDateMillis = picked
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } }
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam Pengingat") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedHour = timeState.hour
                    selectedMinute = timeState.minute
                    showTimePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun StepLabel(number: String, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.size(22.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PurposeOptionCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PickerFieldCard(
    icon: ImageVector,
    label: String,
    subtitle: String,
    isPlaceholder: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) MaterialTheme.colorScheme.surfaceContainerLow
        else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (!isPlaceholder && enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (!isPlaceholder && enabled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.SemiBold
                    ),
                    color = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillDetailBottomSheet(
    bill: Bill,
    canManage: Boolean,
    canDelete: Boolean = canManage,
    onDismiss: () -> Unit,
    onMarkPaid: () -> Unit,
    onReopen: () -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWhatsApp: () -> Unit,
    onDial: () -> Unit,
    onSendTestReminder: () -> Unit,
    onPromiseToPay: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmDelete by remember { mutableStateOf(false) }
    val effective = bill.effectiveStatus()
    val isPaid = effective == BillStatus.PAID
    val isVisit = bill.parsedPurpose == BillPurpose.KUNJUNGAN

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(bill.memberName, style = MaterialTheme.typography.headlineSmall)
                    val meta = listOf(
                        bill.village.takeIf { it.isNotBlank() }?.let { "Desa $it" },
                        bill.groupName
                    ).filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BillPurposeTag(purpose = bill.parsedPurpose)
                        if (bill.parsedRecurrence != RecurrenceRule.NONE) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Autorenew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Rutin: ${bill.parsedRecurrence.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
                BillStatusBadge(status = effective, isDueToday = bill.isDueToday())
            }

            if (bill.promiseCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DueTodayAmberContainer,
                    border = BorderStroke(1.dp, DueTodayAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EventRepeat,
                            contentDescription = null,
                            tint = DueTodayAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Janji Bayar ke-${bill.promiseCount}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF451A03)
                            )
                            Text(
                                text = buildString {
                                    bill.promiseDateMillis?.let { append("Tanggal: ${formatShortDate(it)}") }
                                    if (bill.promiseNote.isNotBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append(bill.promiseNote)
                                    }
                                }.ifBlank { "Jadwal sudah disesuaikan ulang." },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF78350F)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = bill.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (bill.amount > 0L) {
                        Text(
                            text = formatRupiah(bill.amount),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BillSourceTag(source = bill.parsedSource)
                        Text(
                            text = "Jadwal: ${formatDateTime(bill.dueDateMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isPaid) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Alarm Pengingat HP Ini",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Switch(checked = bill.reminderEnabled, onCheckedChange = onToggleReminder)
                        }
                    }
                    DetailInfoRow(
                        Icons.Filled.Schedule,
                        "Jadwal Alarm",
                        if (bill.reminderEnabled && !isPaid) formatDateTime(bill.reminderTimeMillis) else "Nonaktif"
                    )
                    if (bill.village.isNotBlank()) {
                        DetailInfoRow(Icons.Filled.LocationOn, "Desa", bill.village)
                    }
                    if (bill.memberPhone.isNotBlank()) {
                        DetailInfoRow(Icons.Filled.Call, "Telepon / WA", bill.memberPhone)
                    }
                    if (isPaid && bill.paidAtMillis != null) {
                        DetailInfoRow(
                            Icons.Filled.CheckCircle,
                            if (isVisit) "Selesai" else "Ditagih / Lunas",
                            formatDateTime(bill.paidAtMillis)
                        )
                    }
                    if (bill.createdBy.isNotBlank()) {
                        DetailInfoRow(Icons.Filled.Person, "Diinput oleh", bill.createdBy)
                    }
                    DetailInfoRow(
                        Icons.Filled.CloudDone,
                        "Sinkron Tim",
                        if (bill.syncPending) "Menunggu dikirim ke DATA JADWAL" else "Tersinkron Online"
                    )
                    if (bill.notes.isNotBlank()) {
                        Text(
                            "Catatan: ${bill.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onWhatsApp, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp")
                }
                OutlinedButton(
                    onClick = onDial,
                    enabled = bill.memberPhone.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Telepon")
                }
            }

            if (!isPaid) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPromiseToPay,
                        modifier = Modifier.weight(1f).testTag("promise_to_pay_button")
                    ) {
                        Icon(Icons.Filled.EventRepeat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Janji Bayar")
                    }
                    OutlinedButton(
                        onClick = onSendTestReminder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tes Alarm")
                    }
                }
            }

            if (isPaid) {
                OutlinedButton(onClick = onReopen, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buka Kembali ke Pengingat Aktif")
                }
            } else {
                Button(
                    onClick = onMarkPaid,
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("mark_bill_paid_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isVisit) "Tandai Selesai Kunjungan" else "Tandai Sudah Ditagih / Lunas")
                }
            }

            val showEdit = canManage && !isPaid
            if (showEdit || canDelete) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (showEdit) {
                        OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                    }
                    if (canDelete) {
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).testTag("delete_bill_button")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hapus")
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete && canDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus Pengingat?") },
            text = { Text("Pengingat ${bill.parsedPurpose.label} untuk ${bill.memberName} akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun DetailInfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(105.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
