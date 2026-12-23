package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AccountRole
import com.example.data.model.formatTimeHM
import com.example.notifications.NotificationDisplayStyle
import com.example.notifications.NotificationPrefsStore
import com.example.notifications.ReminderScheduler
import com.example.ui.components.Card3D
import com.example.ui.components.IconOrb3D
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer

@Composable
fun InitialSetupWizardScreen(
    isBusy: Boolean,
    onCompleteSetup: (
        displayName: String,
        username: String,
        pin: String,
        reminderHour: Int,
        reminderMinute: Int,
        remindDaysBefore: Int,
        dailySummaryEnabled: Boolean,
        onError: (String) -> Unit
    ) -> Unit,
    onSkipToLogin: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val notifPrefs by NotificationPrefsStore.state.collectAsStateWithLifecycle()

    var currentStep by remember { mutableIntStateOf(0) } // 0: Nama, 1: Notifikasi, 2: Pengingat Harian
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var dailyEnabled by remember { mutableStateOf(true) }
    var reminderHour by remember { mutableIntStateOf(8) }
    var reminderMinute by remember { mutableIntStateOf(0) }
    var remindDaysBefore by remember { mutableIntStateOf(1) }

    var notifActive by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    var batteryFree by remember { mutableStateOf(ReminderScheduler.isBatteryOptimizationIgnored(context)) }
    var exactAlarmOk by remember { mutableStateOf(ReminderScheduler.canScheduleExactAlarmsCompat(context)) }
    var fullScreenOk by remember { mutableStateOf(NotificationPrefsStore.canUseFullScreenIntent(context)) }
    var testSentText by remember { mutableStateOf<String?>(null) }

    val refreshDiagnostics = {
        notifActive = ReminderScheduler.hasNotificationPermission(context)
        batteryFree = ReminderScheduler.isBatteryOptimizationIgnored(context)
        exactAlarmOk = ReminderScheduler.canScheduleExactAlarmsCompat(context)
        fullScreenOk = NotificationPrefsStore.canUseFullScreenIntent(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshDiagnostics()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshDiagnostics() }

    BackHandler(enabled = currentStep > 0) {
        errorMsg = null
        currentStep -= 1
    }

    val stepTitles = listOf("Buat Nama", "Notifikasi", "Harian")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header & Skip to Login
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconOrb3D(
                            baseColor = MaterialTheme.colorScheme.primary,
                            size = 42.dp,
                            shape = RoundedCornerShape(14.dp),
                            elevation = 6.dp
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "Kramat Inget",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Pengaturan Awal",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "Langkah ${currentStep + 1} dari 3 • Siap pakai",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(
                        onClick = onSkipToLogin,
                        modifier = Modifier.testTag("setup_skip_to_login_button")
                    ) {
                        Text("Masuk", fontWeight = FontWeight.Bold)
                    }
                }

                // 3-step Progress Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    stepTitles.forEachIndexed { idx, label ->
                        val active = idx == currentStep
                        val done = idx < currentStep
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        when {
                                            done -> PaidGreen
                                            active -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                        }
                                    )
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active || done) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = when {
                                    done -> PaidGreen
                                    active -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                // Scrollable Step Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (fadeIn() + slideInHorizontally { it / 4 * dir }) togetherWith
                                (fadeOut() + slideOutHorizontally { -it / 4 * dir })
                        },
                        label = "setup_wizard_step"
                    ) { step ->
                        when (step) {
                            0 -> SetupNameStep(
                                displayName = displayName,
                                username = username,
                                pin = pin,
                                errorMsg = errorMsg,
                                onNameChange = {
                                    displayName = it
                                    errorMsg = null
                                },
                                onUsernameChange = {
                                    username = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' || ch == '-' }
                                    errorMsg = null
                                },
                                onPinChange = { pin = it.filter(Char::isDigit).take(6) }
                            )

                            1 -> SetupNotificationStep(
                                notifActive = notifActive,
                                batteryFree = batteryFree,
                                exactAlarmOk = exactAlarmOk,
                                fullScreenOk = fullScreenOk,
                                displayStyle = notifPrefs.displayStyle,
                                testSentText = testSentText,
                                onActivateNotif = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderScheduler.hasRuntimeNotificationPermission(context)
                                    ) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        ReminderScheduler.openAppNotificationSettings(context)
                                    }
                                },
                                onOpenBattery = { ReminderScheduler.openBatteryOptimizationSettings(context) },
                                onOpenExactAlarm = { ReminderScheduler.openExactAlarmSettings(context) },
                                onOpenFullScreen = { NotificationPrefsStore.openFullScreenIntentSettings(context) },
                                onSelectStyle = { style ->
                                    NotificationPrefsStore.update(context) { it.copy(displayStyle = style) }
                                    testSentText = null
                                },
                                onTestNotification = {
                                    if (!ReminderScheduler.hasNotificationPermission(context)) {
                                        testSentText = "Aktifkan izin notifikasi terlebih dahulu."
                                    } else {
                                        val ok = ReminderScheduler.showTestNotification(context, 1, 1)
                                        testSentText = if (ok) {
                                            "Notifikasi uji dikirim! Periksa bilah atas HP."
                                        } else {
                                            "Belum bisa mengirim notifikasi, cek izin HP."
                                        }
                                    }
                                }
                            )

                            else -> SetupDailyReminderStep(
                                displayName = displayName.trim().ifBlank { "Petugas" },
                                dailyEnabled = dailyEnabled,
                                reminderHour = reminderHour,
                                reminderMinute = reminderMinute,
                                remindDaysBefore = remindDaysBefore,
                                displayStyle = notifPrefs.displayStyle,
                                notifActive = notifActive,
                                errorMsg = errorMsg,
                                onToggleDaily = { dailyEnabled = it },
                                onPickTime = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            reminderHour = h
                                            reminderMinute = m
                                        },
                                        reminderHour,
                                        reminderMinute,
                                        true
                                    ).show()
                                },
                                onSelectDaysBefore = { remindDaysBefore = it }
                            )
                        }
                    }
                }

                // Footer Navigation Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = {
                                errorMsg = null
                                currentStep -= 1
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("setup_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kembali")
                        }
                    }
                    Button(
                        onClick = {
                            when (currentStep) {
                                0 -> {
                                    if (displayName.trim().isEmpty()) {
                                        errorMsg = "Silakan isi nama Anda terlebih dahulu."
                                    } else {
                                        errorMsg = null
                                        currentStep = 1
                                    }
                                }
                                1 -> {
                                    errorMsg = null
                                    currentStep = 2
                                }
                                else -> {
                                    errorMsg = null
                                    onCompleteSetup(
                                        displayName.trim(),
                                        username.trim(),
                                        pin.trim(),
                                        reminderHour,
                                        reminderMinute,
                                        remindDaysBefore,
                                        dailyEnabled
                                    ) { err ->
                                        errorMsg = err
                                        if (err.contains("Nama", ignoreCase = true) || err.contains("Username", ignoreCase = true)) {
                                            currentStep = 0
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(if (currentStep < 2) "setup_step_next_button" else "setup_finish_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Menyimpan...")
                        } else if (currentStep < 2) {
                            Text(
                                text = "Lanjut",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Selesai & Mulai",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupNameStep(
    displayName: String,
    username: String,
    pin: String,
    errorMsg: String?,
    onNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPinChange: (String) -> Unit
) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        elevation = 8.dp,
        lipDepth = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column {
                    Text("Kenalan dulu!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "Nama ini dipakai untuk notifikasi & riwayat input per akun.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = onNameChange,
                label = { Text("Nama Lengkap / Petugas *") },
                placeholder = { Text("Contoh: Budi Santoso") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_name_input")
            )

            OutlinedTextField(
                value = username,
                onValueChange = onUsernameChange,
                label = { Text("Username (opsional)") },
                placeholder = { Text("Otomatis dari nama jika dikosongkan") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_username_input")
            )

            OutlinedTextField(
                value = pin,
                onValueChange = onPinChange,
                label = { Text("PIN Akun (opsional, 4–6 angka)") },
                placeholder = { Text("Kosongkan jika tanpa PIN") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_pin_input")
            )

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SetupNotificationStep(
    notifActive: Boolean,
    batteryFree: Boolean,
    exactAlarmOk: Boolean,
    fullScreenOk: Boolean,
    displayStyle: NotificationDisplayStyle,
    testSentText: String?,
    onActivateNotif: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenExactAlarm: () -> Unit,
    onOpenFullScreen: () -> Unit,
    onSelectStyle: (NotificationDisplayStyle) -> Unit,
    onTestNotification: () -> Unit
) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        elevation = 8.dp,
        lipDepth = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Aktivasi & Diagnostik Notifikasi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "Aktifkan agar notifikasi bar & push instan tidak delay saat layar mati.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SetupDiagRow(
                icon = if (notifActive) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                title = "Izin Notifikasi HP",
                subtitle = if (notifActive) "Aktif" else "Wajib diaktifkan",
                ok = notifActive,
                actionLabel = if (notifActive) null else "Aktifkan",
                onAction = onActivateNotif
            )
            SetupDiagRow(
                icon = if (batteryFree) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryAlert,
                title = "Bebas Hemat Baterai",
                subtitle = if (batteryFree) "Optimal (tanpa tunda)" else "Disarankan agar tidak delay",
                ok = batteryFree,
                actionLabel = if (batteryFree) null else "Atur",
                onAction = onOpenBattery
            )
            SetupDiagRow(
                icon = if (exactAlarmOk) Icons.Filled.Schedule else Icons.Filled.ErrorOutline,
                title = "Alarm Tepat Waktu",
                subtitle = if (exactAlarmOk) "Aktif" else "Mode standar",
                ok = exactAlarmOk,
                actionLabel = if (exactAlarmOk) null else "Izinkan",
                onAction = onOpenExactAlarm
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                SetupDiagRow(
                    icon = Icons.Filled.Fullscreen,
                    title = "Layar Penuh Saat Layar Mati",
                    subtitle = if (fullScreenOk) "Diizinkan" else "Opsional (untuk alarm full layar)",
                    ok = fullScreenOk,
                    actionLabel = if (fullScreenOk) null else "Izinkan",
                    onAction = onOpenFullScreen
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Gaya Muncul Notifikasi",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        NotificationDisplayStyle.DETAILED to "Banner Cepat",
                        NotificationDisplayStyle.FULL_SCREEN to "Full Layar",
                        NotificationDisplayStyle.SHORT to "Ringkas"
                    ).forEach { (style, label) ->
                        FilterChip(
                            selected = displayStyle == style,
                            onClick = { onSelectStyle(style) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("setup_style_${style.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = if (displayStyle == NotificationDisplayStyle.FULL_SCREEN) {
                        "Alarm terjadwal akan membangunkan layar penuh saat layar mati."
                    } else {
                        "Notifikasi tampil cepat di bilah atas tanpa mengambil alih layar penuh."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onTestNotification,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_test_notif_button")
            ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tes Muncul Notifikasi")
            }

            if (!testSentText.isNullOrBlank()) {
                Text(
                    text = testSentText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (notifActive) PaidGreen else DueTodayAmber
                )
            }
        }
    }
}

@Composable
private fun SetupDiagRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ok: Boolean,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (ok) PaidGreenContainer.copy(alpha = 0.48f) else DueTodayAmber.copy(alpha = 0.12f),
        border = BorderStroke(
            1.dp,
            if (ok) PaidGreen.copy(alpha = 0.35f) else DueTodayAmber.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (ok) PaidGreen else DueTodayAmber,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
            if (actionLabel != null) {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Aktif",
                    tint = PaidGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SetupDailyReminderStep(
    displayName: String,
    dailyEnabled: Boolean,
    reminderHour: Int,
    reminderMinute: Int,
    remindDaysBefore: Int,
    displayStyle: NotificationDisplayStyle,
    notifActive: Boolean,
    errorMsg: String?,
    onToggleDaily: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    onSelectDaysBefore: (Int) -> Unit
) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        elevation = 8.dp,
        lipDepth = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Pengingat Harian",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Ringkasan otomatis jadwal tagihan & kunjungan setiap hari.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = dailyEnabled,
                    onCheckedChange = onToggleDaily,
                    modifier = Modifier.testTag("setup_daily_toggle")
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = dailyEnabled, onClick = onPickTime)
                    .testTag("setup_pick_time_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = if (dailyEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text("Jam Pengingat Harian", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Text(
                                if (dailyEnabled) "Ketuk untuk mengubah jam" else "Nonaktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = formatTimeHM(reminderHour, reminderMinute),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (dailyEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Ingatkan Berapa Hari Sebelum Jatuh Tempo?",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Hari H", 1 to "H-1", 2 to "H-2", 3 to "H-3", 7 to "H-7").forEach { (days, label) ->
                        FilterChip(
                            selected = remindDaysBefore == days,
                            onClick = { onSelectDaysBefore(days) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("setup_days_before_$days")
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Compact summary card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Ringkasan Setup Awal",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Nama: $displayName • Notifikasi: ${if (notifActive) "Aktif" else "Belum Aktif"} (${displayStyle.shortLabel})",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Pengingat harian: ${if (dailyEnabled) formatTimeHM(reminderHour, reminderMinute) else "Mati"} • Jadwal H-$remindDaysBefore",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
