package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.NotificationDisplayStyle
import com.example.notifications.NotificationPrefsStore
import com.example.notifications.NotificationSoundMode
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayAmberContainer
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer

@Composable
fun NotificationTestSettingsCard(
    hasNotificationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onTestTagihan: () -> Unit,
    onTestKunjungan: () -> Unit,
    onTestRembug: () -> Unit,
    onTestFullScreen: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { NotificationPrefsStore.ensureLoaded(context) }
    val prefs by NotificationPrefsStore.state.collectAsStateWithLifecycle()
    var isPlayingPreview by remember { mutableStateOf(false) }

    val canFullScreen = remember(prefs.displayStyle) {
        NotificationPrefsStore.canUseFullScreenIntent(context)
    }

    DisposableEffect(Unit) {
        onDispose {
            NotificationPrefsStore.stopPreview()
        }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                val title = NotificationPrefsStore.resolveRingtoneTitle(context, uri)
                NotificationPrefsStore.update(context) {
                    it.copy(
                        soundMode = NotificationSoundMode.CUSTOM,
                        customSoundUri = uri.toString(),
                        customSoundName = title
                    )
                }
            } else {
                NotificationPrefsStore.update(context) {
                    it.copy(soundMode = NotificationSoundMode.SILENT)
                }
            }
        }
    }

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        borderColor = if (hasNotificationPermission) PaidGreen.copy(alpha = 0.35f)
        else DueTodayAmber.copy(alpha = 0.5f),
        elevation = 10.dp,
        lipDepth = 3.5.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Permission status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (hasNotificationPermission) PaidGreenContainer else DueTodayAmberContainer)
                ) {
                    Icon(
                        imageVector = if (hasNotificationPermission) Icons.Filled.NotificationsActive
                        else Icons.Filled.NotificationsOff,
                        contentDescription = "Status izin notifikasi",
                        tint = if (hasNotificationPermission) PaidGreen else DueTodayAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Setelan Suara & Gaya Notifikasi",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (hasNotificationPermission) "Izin aktif • ${prefs.displayStyle.label} • ${prefs.soundMode.label}"
                        else "Izin notifikasi belum aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasNotificationPermission) PaidGreen else DueTodayAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasNotificationPermission) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Aktif",
                        tint = PaidGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!hasNotificationPermission) {
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DueTodayAmber,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("grant_notif_settings_button")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Izinkan Notifikasi Terlebih Dahulu")
                }
            }

            // 1. Gaya Tampilan Notifikasi
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Gaya Tampilan Notifikasi",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationDisplayStyle.entries.forEach { style ->
                        val selected = prefs.displayStyle == style
                        val icon = when (style) {
                            NotificationDisplayStyle.SHORT -> Icons.Filled.ShortText
                            NotificationDisplayStyle.DETAILED -> Icons.Filled.Subject
                            NotificationDisplayStyle.FULL_SCREEN -> Icons.Filled.Fullscreen
                        }
                        Surface(
                            onClick = {
                                NotificationPrefsStore.update(context) { it.copy(displayStyle = style) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.weight(1f).testTag("notif_style_${style.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = style.label,
                                    tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = style.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Text(
                    text = prefs.displayStyle.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (prefs.displayStyle == NotificationDisplayStyle.FULL_SCREEN && !canFullScreen) {
                    OutlinedButton(
                        onClick = { NotificationPrefsStore.openFullScreenIntentSettings(context) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Izinkan Tampil Full Layar di HP")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 2. Opsi Suara Notifikasi
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Opsi Suara",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationSoundMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.soundMode == mode,
                            onClick = {
                                NotificationPrefsStore.stopPreview()
                                isPlayingPreview = false
                                NotificationPrefsStore.update(context) { it.copy(soundMode = mode) }
                            },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("notif_sound_${mode.name.lowercase()}")
                        )
                    }
                }

                if (prefs.soundMode == NotificationSoundMode.CUSTOM) {
                    OutlinedButton(
                        onClick = {
                            val currentUri = prefs.customSoundUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Pilih Nada Pengingat Kramat Inget")
                                if (currentUri != null) {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                                }
                            }
                            runCatching { ringtonePickerLauncher.launch(intent) }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("pick_custom_ringtone_button")
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (prefs.customSoundName.isNotBlank()) "Nada: ${prefs.customSoundName}"
                            else "Pilih Nada dari Memori HP",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (prefs.soundMode != NotificationSoundMode.SILENT) {
                    OutlinedButton(
                        onClick = {
                            if (isPlayingPreview) {
                                NotificationPrefsStore.stopPreview()
                                isPlayingPreview = false
                            } else {
                                isPlayingPreview = NotificationPrefsStore.playPreview(context, prefs)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("preview_sound_button")
                    ) {
                        Icon(
                            imageVector = if (isPlayingPreview) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPlayingPreview) "Hentikan Contoh Suara" else "Dengar Contoh Suara (${prefs.soundMode.label})")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 3. Opsi Tambahan (Getar, Mengambang, Layar Kunci, Ulangi Suara, Durasi Tunda)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Opsi Tambahan",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )

                OptionSwitchRow(
                    icon = Icons.Filled.Vibration,
                    label = "Getar Saat Muncul",
                    checked = prefs.vibrateEnabled,
                    onCheckedChange = { v ->
                        NotificationPrefsStore.update(context) { it.copy(vibrateEnabled = v) }
                    }
                )
                OptionSwitchRow(
                    label = "Muncul Mengambang (Heads-Up)",
                    checked = prefs.headsUpEnabled,
                    onCheckedChange = { v ->
                        NotificationPrefsStore.update(context) { it.copy(headsUpEnabled = v) }
                    }
                )
                OptionSwitchRow(
                    label = "Tampilkan Detail di Layar Kunci",
                    checked = prefs.showOnLockScreen,
                    onCheckedChange = { v ->
                        NotificationPrefsStore.update(context) { it.copy(showOnLockScreen = v) }
                    }
                )
                // Durasi Full Layar agar tidak menyala terus
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Durasi Pemberitahuan Full Layar (${prefs.fullScreenDurationSeconds} detik)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Otomatis mematikan suara, getar & layar agar tidak menyala terus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NotificationPrefsStore.FULL_SCREEN_DURATION_OPTIONS.forEach { secs ->
                            FilterChip(
                                selected = prefs.fullScreenDurationSeconds == secs,
                                onClick = {
                                    NotificationPrefsStore.update(context) {
                                        it.copy(fullScreenDurationSeconds = secs)
                                    }
                                },
                                label = { Text("$secs dtk") },
                                modifier = Modifier.testTag("fullscreen_duration_${secs}s")
                            )
                        }
                    }
                    OptionSwitchRow(
                        label = "Tutup Layar Otomatis Saat Habis",
                        checked = prefs.autoCloseFullScreen,
                        onCheckedChange = { v ->
                            NotificationPrefsStore.update(context) { it.copy(autoCloseFullScreen = v) }
                        }
                    )
                    OptionSwitchRow(
                        label = "Ulangi Suara Selama Durasi Aktif",
                        checked = prefs.loopSoundInFullScreen,
                        onCheckedChange = { v ->
                            NotificationPrefsStore.update(context) { it.copy(loopSoundInFullScreen = v) }
                        }
                    )
                }

                Text(
                    text = "Durasi Tunda (Snooze)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15, 30).forEach { mins ->
                        FilterChip(
                            selected = prefs.snoozeMinutes == mins,
                            onClick = {
                                NotificationPrefsStore.update(context) { it.copy(snoozeMinutes = mins) }
                            },
                            label = { Text("$mins mnt") }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 4. Tombol Uji Coba Langsung
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tes Notifikasi Langsung",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!hasNotificationPermission) onRequestPermission()
                            else onTestTagihan()
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).testTag("test_notif_tagihan_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Tes\nTagihan", style = MaterialTheme.typography.labelSmall, maxLines = 2)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (!hasNotificationPermission) onRequestPermission()
                            else onTestKunjungan()
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).testTag("test_notif_kunjungan_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.DirectionsWalk, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Tes\nKunjungan", style = MaterialTheme.typography.labelSmall, maxLines = 2)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (!hasNotificationPermission) onRequestPermission()
                            else onTestRembug()
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).testTag("test_notif_rembug_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Tes\nRembug", style = MaterialTheme.typography.labelSmall, maxLines = 2)
                        }
                    }
                }
                Button(
                    onClick = {
                        NotificationPrefsStore.stopPreview()
                        isPlayingPreview = false
                        if (onTestFullScreen != null) onTestFullScreen()
                        else ReminderScheduler.launchFullScreenPreview(context)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("test_notif_fullscreen_button")
                ) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tes Notifikasi Full Layar")
                }
            }
        }
    }
}

@Composable
private fun OptionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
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
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
