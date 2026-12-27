package com.example.ui.screens

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.PinHasher
import com.example.data.model.ActivityLog
import com.example.data.model.Bill
import com.example.data.model.WhatsAppSituation
import com.example.data.model.formatDateTime
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.data.model.formatTimeHM
import com.example.notifications.ReminderScheduler
import com.example.ui.components.Card3D
import com.example.ui.components.IconOrb3D
import com.example.ui.components.Pill3D
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayAmberContainer
import com.example.ui.theme.LocalAppAccents
import com.example.ui.theme.OverdueRed
import com.example.ui.theme.OverdueRedContainer
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromiseToPayDialog(
    bill: Bill,
    onDismiss: () -> Unit,
    onConfirm: (newDateMillis: Long, note: String) -> Unit
) {
    val baseCal = remember(bill.dueDateMillis) {
        Calendar.getInstance().apply {
            val base = maxOf(System.currentTimeMillis(), bill.dueDateMillis)
            timeInMillis = base
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    var selectedDateMillis by remember { mutableLongStateOf(baseCal.timeInMillis) }
    var selectedHour by remember { mutableIntStateOf(baseCal.get(Calendar.HOUR_OF_DAY).coerceIn(7, 20)) }
    var selectedMinute by remember { mutableIntStateOf(baseCal.get(Calendar.MINUTE)) }
    var noteText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val combinedMillis = remember(selectedDateMillis, selectedHour, selectedMinute) {
        Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun applyQuickOffset(days: Int) {
        val c = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        selectedDateMillis = c.timeInMillis
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            IconOrb3D(
                baseColor = DueTodayAmberContainer,
                size = 44.dp,
                elevation = 5.dp
            ) {
                Icon(
                    imageVector = Icons.Filled.EventRepeat,
                    contentDescription = null,
                    tint = DueTodayAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = "Catat Janji Bayar",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DueTodayAmberContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = bill.memberName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF451A03)
                        )
                        Text(
                            text = "Jadwal saat ini: ${formatDateTime(bill.dueDateMillis)}" +
                                if (bill.promiseCount > 0) " • Janji ke-${bill.promiseCount + 1}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF78350F)
                        )
                    }
                }

                Text(
                    text = "Pilih Tanggal Baru Cepat",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1 to "Besok", 3 to "+3 Hari", 7 to "+7 Hari", 14 to "+2 Minggu").forEach { (days, lbl) ->
                        FilterChip(
                            selected = false,
                            onClick = { applyQuickOffset(days) },
                            label = { Text(lbl) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("promise_date_button")
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(formatShortDate(combinedMillis), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(0.75f)
                            .testTag("promise_time_button")
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(formatTimeHM(selectedHour, selectedMinute), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Alasan / Catatan Janji (Opsional)") },
                    placeholder = { Text("Contoh: Tunggu panen / transfer sore") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promise_note_input")
                )

                Text(
                    text = "Jadwal dan alarm akan otomatis dipindahkan ke tanggal baru serta tercatat di catatan untuk sinkron tim.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(combinedMillis, noteText.trim()) },
                modifier = Modifier.testTag("promise_confirm_button")
            ) {
                Text("Simpan & Jadwal Ulang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { selectedDateMillis = it }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam Pengingat Baru") },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppTemplateSheet(
    bill: Bill,
    activeUserName: String,
    onDismiss: () -> Unit,
    onSend: (WhatsAppSituation) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSituation by remember(bill.id) {
        mutableStateOf(ReminderScheduler.pickDefaultWhatsAppSituation(bill))
    }
    val previewText = remember(bill, selectedSituation, activeUserName) {
        ReminderScheduler.formatWhatsAppForSituation(
            context = context,
            bill = bill,
            situation = selectedSituation,
            petugasName = activeUserName
        )
    }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconOrb3D(
                    baseColor = PaidGreenContainer,
                    size = 44.dp,
                    elevation = 5.dp
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = null,
                        tint = PaidGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pilih Template WhatsApp",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = bill.memberName + if (bill.amount > 0L) " • ${formatRupiah(bill.amount)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = "Pilih situasi pesan (disarankan otomatis sesuai status):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WhatsAppSituation.entries.forEach { situation ->
                    val isSelected = selectedSituation == situation
                    val isRecommended = situation == remember(bill.id) {
                        ReminderScheduler.pickDefaultWhatsAppSituation(bill)
                    }
                    Surface(
                        onClick = { selectedSituation = situation },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) PaidGreenContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) PaidGreen
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wa_situation_${situation.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = situation.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) Color(0xFF14532D) else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isRecommended) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = PaidGreen.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "Saran",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = PaidGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = situation.shortDesc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Dipilih",
                                    tint = PaidGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pratinjau Pesan",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Button(
                onClick = { onSend(selectedSituation) },
                colors = ButtonDefaults.buttonColors(containerColor = PaidGreen, contentColor = Color.White),
                contentPadding = PaddingValues(vertical = 14.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("send_wa_situation_button")
            ) {
                Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (bill.memberPhone.isBlank()) "Kirim via WhatsApp (Pilih Kontak)"
                    else "Kirim WhatsApp Sekarang",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AppLockOverlayScreen(
    expectedHash: String,
    expectedSalt: String,
    onUnlocked: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun submitPin(pin: String) {
        if (PinHasher.verifyPin(pin, expectedHash, expectedSalt)) {
            errorText = null
            enteredPin = ""
            onUnlocked()
        } else {
            errorText = "PIN salah. Coba lagi."
            enteredPin = ""
        }
    }

    fun onDigit(digit: String) {
        if (enteredPin.length >= 6) return
        errorText = null
        enteredPin += digit
    }

    val gradient = Brush.verticalGradient(LocalAppAccents.current.heroGradient)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            IconOrb3D(
                baseColor = Color.White.copy(alpha = 0.24f),
                size = 76.dp,
                shape = RoundedCornerShape(24.dp),
                elevation = 10.dp
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Aplikasi terkunci",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Kramat Inget Terkunci",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Masukkan PIN Kunci Aplikasi (4–6 digit)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(6) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(if (filled) 16.dp else 12.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) Color.White
                                else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }

            Text(
                text = errorText ?: " ",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFFEE2E2)
            )

            // 3D numeric keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("HAPUS", "0", "OK")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            Surface(
                                onClick = {
                                    when (key) {
                                        "HAPUS" -> {
                                            if (enteredPin.isNotEmpty()) {
                                                enteredPin = enteredPin.dropLast(1)
                                            }
                                            errorText = null
                                        }
                                        "OK" -> {
                                            if (enteredPin.length < 4) {
                                                errorText = "Masukkan minimal 4 digit PIN."
                                            } else {
                                                submitPin(enteredPin)
                                            }
                                        }
                                        else -> onDigit(key)
                                    }
                                },
                                shape = CircleShape,
                                color = if (key == "OK") Color.White else Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(72.dp)
                                    .testTag("lock_key_${key.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (key) {
                                        "HAPUS" -> Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Hapus digit",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        "OK" -> Icon(
                                            imageVector = Icons.Filled.LockOpen,
                                            contentDescription = "Buka kunci",
                                            tint = LocalAppAccents.current.heroGradient.first(),
                                            modifier = Modifier.size(26.dp)
                                        )
                                        else -> Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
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
}

@Composable
fun AdminActivityAndSecurityCard(
    activityLogs: List<ActivityLog>,
    appLockEnabled: Boolean,
    appLockPinHash: String,
    appLockPinSalt: String,
    onUpdateAppLock: (enabled: Boolean, newPinHash: String?, newPinSalt: String?) -> Unit,
    onClearActivityLogs: () -> Unit,
    onFeedback: (String) -> Unit
) {
    var showLogsDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showVerifyDisableDialog by remember { mutableStateOf(false) }
    var showVerifyChangeDialog by remember { mutableStateOf(false) }

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        elevation = 9.dp,
        lipDepth = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconOrb3D(
                    baseColor = MaterialTheme.colorScheme.secondaryContainer,
                    size = 42.dp,
                    shape = RoundedCornerShape(13.dp),
                    elevation = 5.dp
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = "Keamanan & Aktivitas Admin",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Riwayat Aktivitas & Kunci Aplikasi",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Audit perubahan data tim dan lindungi aplikasi dengan PIN",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // App Lock Toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (appLockEnabled) Icons.Filled.Lock else Icons.Filled.Shield,
                                contentDescription = null,
                                tint = if (appLockEnabled) PaidGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Kunci Aplikasi (PIN)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (appLockEnabled) "Aktif • Minta PIN saat aplikasi dibuka"
                                    else "Nonaktif • Aktifkan untuk keamanan Admin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (appLockEnabled) PaidGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = appLockEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    showSetPinDialog = true
                                } else {
                                    if (appLockPinHash.isNotBlank()) showVerifyDisableDialog = true
                                    else onUpdateAppLock(false, "", "")
                                }
                            },
                            modifier = Modifier.testTag("toggle_app_lock_switch")
                        )
                    }
                    if (appLockEnabled && appLockPinHash.isNotBlank()) {
                        OutlinedButton(
                            onClick = { showVerifyChangeDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ubah PIN Kunci Aplikasi")
                        }
                    }
                }
            }

            Button(
                onClick = { showLogsDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_activity_logs_button")
            ) {
                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lihat Riwayat Aktivitas (${activityLogs.size})")
            }
        }
    }

    if (showSetPinDialog) {
        SetAppLockPinDialog(
            title = if (appLockEnabled) "Atur PIN Kunci Baru" else "Aktifkan Kunci Aplikasi",
            onDismiss = { showSetPinDialog = false },
            onConfirm = { pin ->
                val salt = PinHasher.generateSalt()
                val hash = PinHasher.hashPin(pin, salt)
                onUpdateAppLock(true, hash, salt)
                showSetPinDialog = false
                onFeedback("Kunci Aplikasi aktif! PIN tersimpan aman (terenkripsi).")
            }
        )
    }

    if (showVerifyDisableDialog) {
        VerifyCurrentPinDialog(
            title = "Matikan Kunci Aplikasi",
            message = "Masukkan PIN saat ini untuk menonaktifkan kunci aplikasi.",
            expectedHash = appLockPinHash,
            expectedSalt = appLockPinSalt,
            onDismiss = { showVerifyDisableDialog = false },
            onVerified = {
                onUpdateAppLock(false, "", "")
                showVerifyDisableDialog = false
                onFeedback("Kunci Aplikasi dinonaktifkan.")
            }
        )
    }

    if (showVerifyChangeDialog) {
        VerifyCurrentPinDialog(
            title = "Verifikasi PIN Saat Ini",
            message = "Masukkan PIN saat ini sebelum membuat PIN baru.",
            expectedHash = appLockPinHash,
            expectedSalt = appLockPinSalt,
            onDismiss = { showVerifyChangeDialog = false },
            onVerified = {
                showVerifyChangeDialog = false
                showSetPinDialog = true
            }
        )
    }

    if (showLogsDialog) {
        ActivityLogsDialog(
            logs = activityLogs,
            onDismiss = { showLogsDialog = false },
            onClearAll = {
                onClearActivityLogs()
                onFeedback("Riwayat aktivitas dibersihkan.")
            }
        )
    }
}

@Composable
private fun SetAppLockPinDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Buat PIN angka 4–6 digit. PIN ini akan diminta setiap kali aplikasi dibuka.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6) { pin = it.filter(Char::isDigit); error = null } },
                    label = { Text("PIN Baru (4–6 angka)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_app_lock_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6) { confirmPin = it.filter(Char::isDigit); error = null } },
                    label = { Text("Ulangi PIN Baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("confirm_app_lock_pin_input")
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length < 4 -> error = "PIN minimal 4 digit angka."
                        pin != confirmPin -> error = "Konfirmasi PIN tidak cocok."
                        else -> onConfirm(pin)
                    }
                },
                modifier = Modifier.testTag("save_app_lock_pin_button")
            ) { Text("Simpan PIN") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun VerifyCurrentPinDialog(
    title: String,
    message: String,
    expectedHash: String,
    expectedSalt: String,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6) { pin = it.filter(Char::isDigit); error = null } },
                    label = { Text("PIN Saat Ini") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (PinHasher.verifyPin(pin, expectedHash, expectedSalt)) {
                    onVerified()
                } else {
                    error = "PIN salah."
                }
            }) { Text("Verifikasi") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun ActivityLogsDialog(
    logs: List<ActivityLog>,
    onDismiss: () -> Unit,
    onClearAll: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("SEMUA") }
    var confirmClear by remember { mutableStateOf(false) }

    val filtered = remember(logs, selectedFilter) {
        when (selectedFilter) {
            "UBAH" -> logs.filter { it.action in listOf("TAMBAH", "EDIT") }
            "JANJI" -> logs.filter { it.action == "JANJI_BAYAR" }
            "SELESAI" -> logs.filter { it.action in listOf("SELESAI", "RUTIN", "BUKA_ULANG") }
            "HAPUS" -> logs.filter { it.action == "HAPUS" }
            "KEAMANAN" -> logs.filter { it.action == "KUNCI_APP" }
            else -> logs
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Riwayat Aktivitas", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                if (logs.isNotEmpty()) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text("Bersihkan", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "SEMUA" to "Semua",
                        "UBAH" to "Tambah/Edit",
                        "JANJI" to "Janji Bayar",
                        "SELESAI" to "Selesai/Rutin",
                        "HAPUS" to "Hapus",
                        "KEAMANAN" to "Keamanan"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) }
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = "Belum ada catatan aktivitas pada filter ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { log ->
                            ActivityLogRowItem(log = log)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Tutup") }
        }
    )

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Bersihkan Riwayat Aktivitas?") },
            text = { Text("Semua log aktivitas di HP ini akan dihapus. Data pengingat tetap aman.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus Log") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ActivityLogRowItem(log: ActivityLog) {
    val (icon, tint, bg) = when (log.action) {
        "TAMBAH" -> Triple(Icons.Filled.AddCircleOutline, PaidGreen, PaidGreenContainer)
        "EDIT" -> Triple(Icons.Filled.Edit, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
        "JANJI_BAYAR" -> Triple(Icons.Filled.EventRepeat, DueTodayAmber, DueTodayAmberContainer)
        "SELESAI" -> Triple(Icons.Filled.CheckCircle, PaidGreen, PaidGreenContainer)
        "RUTIN" -> Triple(Icons.Filled.Autorenew, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
        "BUKA_ULANG" -> Triple(Icons.Filled.Restore, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
        "HAPUS" -> Triple(Icons.Filled.Delete, OverdueRed, OverdueRedContainer)
        "KUNCI_APP" -> Triple(Icons.Filled.Lock, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
        else -> Triple(Icons.Filled.History, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(bg)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = log.entityName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (log.detail.isNotBlank()) {
                    Text(
                        text = log.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${log.action} • ${log.actorName.ifBlank { "Sistem" }} • ${formatDateTime(log.createdAtMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun InstantPushGuideCard(
    isSyncing: Boolean,
    bgSyncIntervalMinutes: Long = 5L,
    lastBgSyncAtMillis: Long = 0L,
    lastBgSyncSummary: String = "",
    hasNotificationPermission: Boolean = true,
    onChangeInterval: (Long) -> Unit = {},
    onRequestPermission: () -> Unit = {},
    onCheckNowClick: () -> Unit,
    onSendInstantTestNotification: () -> Unit = {},
    fcmStatusText: String = "",
    fcmToken: String = "",
    fcmTopicsText: String = "",
    onRefreshFcm: () -> Unit = {},
    onCopyFcmToken: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var expanded by remember { mutableStateOf(false) }
    var notifActive by remember(hasNotificationPermission) {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    var batteryFree by remember {
        mutableStateOf(ReminderScheduler.isBatteryOptimizationIgnored(context))
    }
    var exactAlarmOk by remember {
        mutableStateOf(ReminderScheduler.canScheduleExactAlarmsCompat(context))
    }
    var fullScreenOk by remember {
        mutableStateOf(com.example.notifications.NotificationPrefsStore.canUseFullScreenIntent(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifActive = ReminderScheduler.hasNotificationPermission(context)
                batteryFree = ReminderScheduler.isBatteryOptimizationIgnored(context)
                exactAlarmOk = ReminderScheduler.canScheduleExactAlarmsCompat(context)
                fullScreenOk = com.example.notifications.NotificationPrefsStore.canUseFullScreenIntent(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        borderColor = if (notifActive && batteryFree) PaidGreen.copy(alpha = 0.35f)
        else DueTodayAmber.copy(alpha = 0.45f),
        elevation = 9.dp,
        lipDepth = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconOrb3D(
                    baseColor = if (notifActive) PaidGreenContainer else OverdueRedContainer,
                    size = 42.dp,
                    shape = RoundedCornerShape(13.dp),
                    elevation = 5.dp
                ) {
                    Icon(
                        imageVector = if (notifActive) Icons.Filled.Bolt else Icons.Filled.NotificationsOff,
                        contentDescription = "Notifikasi Instan",
                        tint = if (notifActive) PaidGreen else OverdueRed
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aktivasi & Diagnostik Notifikasi",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Aktifkan notifikasi masuk & latar belakang tanpa instal ulang",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live 3-step diagnostics checklist
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiagnosticStatusRow(
                    icon = if (notifActive) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                    title = "Izin Notifikasi HP",
                    statusText = if (notifActive) "Aktif" else "Belum Aktif / Diblokir",
                    ok = notifActive,
                    actionLabel = if (notifActive) null else "Aktifkan",
                    onActionClick = {
                        if (ReminderScheduler.hasRuntimeNotificationPermission(context)) {
                            ReminderScheduler.openAppNotificationSettings(context)
                        } else {
                            onRequestPermission()
                        }
                    }
                )
                DiagnosticStatusRow(
                    icon = if (batteryFree) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryAlert,
                    title = "Bebas Hemat Baterai",
                    statusText = if (batteryFree) "Optimal (Tidak dibatasi)" else "Dibatasi OS (bisa tunda notif)",
                    ok = batteryFree,
                    actionLabel = if (batteryFree) null else "Atur",
                    onActionClick = { ReminderScheduler.openBatteryOptimizationSettings(context) }
                )
                DiagnosticStatusRow(
                    icon = if (exactAlarmOk) Icons.Filled.Schedule else Icons.Filled.ErrorOutline,
                    title = "Alarm Tepat Waktu",
                    statusText = if (exactAlarmOk) "Aktif" else "Mode Standar",
                    ok = exactAlarmOk,
                    actionLabel = if (exactAlarmOk) null else "Izinkan",
                    onActionClick = { ReminderScheduler.openExactAlarmSettings(context) }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    DiagnosticStatusRow(
                        icon = Icons.Filled.Fullscreen,
                        title = "Layar Penuh Saat Layar Mati",
                        statusText = if (fullScreenOk) "Diizinkan" else "Belum Diizinkan (Opsional)",
                        ok = fullScreenOk,
                        actionLabel = if (fullScreenOk) null else "Izinkan",
                        onActionClick = { com.example.notifications.NotificationPrefsStore.openFullScreenIntentSettings(context) }
                    )
                }
            }

            // WorkManager background sync interval selector (network-constrained & Doze-safe)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Interval Sinkron Otomatis (WorkManager • Hemat Baterai)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        15L to "15 mnt (Standar)",
                        30L to "30 mnt (Hemat)",
                        60L to "60 mnt (Ekstra Hemat)"
                    ).forEach { (mins, label) ->
                        FilterChip(
                            selected = bgSyncIntervalMinutes == mins,
                            onClick = { onChangeInterval(mins) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("bg_sync_interval_${mins}m")
                        )
                    }
                }
                Text(
                    text = "Hanya berjalan saat ada koneksi internet & tahan mode Doze.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (lastBgSyncAtMillis > 0L) {
                        "Terakhir cek otomatis: ${formatDateTime(lastBgSyncAtMillis)}" +
                            if (lastBgSyncSummary.isNotBlank()) " • $lastBgSyncSummary" else ""
                    } else {
                        "Belum ada log cek otomatis. Tekan tombol di bawah untuk menguji."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCheckNowClick,
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("check_notifications_now_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek...", maxLines = 1)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek Sekarang", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onSendInstantTestNotification,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_instant_notif_button")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tes Muncul", maxLines = 1)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Live FCM registration panel
            val fcmOk = fcmToken.isNotBlank()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (fcmOk) PaidGreenContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (fcmOk) PaidGreen.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (fcmOk) Icons.Filled.Bolt else Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = if (fcmOk) PaidGreen else DueTodayAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Firebase Cloud Messaging (FCM)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = fcmStatusText.ifBlank { "Menunggu registrasi..." },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fcmOk) Color(0xFF14532D) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (fcmTopicsText.isNotBlank()) {
                        Text(
                            text = "Topik aktif: $fcmTopicsText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (fcmToken.isNotBlank()) {
                        Text(
                            text = "Token: ${fcmToken.take(22)}...${fcmToken.takeLast(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRefreshFcm,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("refresh_fcm_button")
                        ) {
                            Text("Daftar Ulang", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onCopyFcmToken,
                            enabled = fcmToken.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("copy_fcm_token_button")
                        ) {
                            Text("Salin Token", maxLines = 1)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Langkah Terakhir di Google Apps Script",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = "Tampilkan panduan Apps Script FCM",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Aplikasi Android sudah siap menerima FCM untuk proyek gen-lang-client-0772216523.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "1. Di Google Cloud / Firebase Console, aktifkan Firebase Cloud Messaging API (V1) lalu buat Service Account key (JSON).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "2. Di Apps Script → Project Settings → Script Properties, tambahkan FCM_PROJECT_ID, FCM_CLIENT_EMAIL, dan FCM_PRIVATE_KEY.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "3. Tambahkan fungsi sendFcmTopicPush() ke doPost() lalu Deploy ulang versi baru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticStatusRow(
    icon: ImageVector,
    title: String,
    statusText: String,
    ok: Boolean,
    actionLabel: String?,
    onActionClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (ok) PaidGreenContainer.copy(alpha = 0.55f) else DueTodayAmberContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (ok) PaidGreen else DueTodayAmber,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ok) Color(0xFF14532D) else Color(0xFF78350F)
                )
            }
            if (actionLabel != null) {
                TextButton(
                    onClick = onActionClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Aktif",
                    tint = PaidGreen,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
