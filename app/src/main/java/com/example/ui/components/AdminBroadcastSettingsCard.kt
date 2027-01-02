package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.formatDateTime
import com.example.data.prefs.AppPrefsStore
import com.example.notifications.AdminBroadcastWorker
import com.example.notifications.ReminderScheduler

private val INTERVAL_PRESETS = listOf(1L, 2L, 3L, 6L, 12L)

/**
 * Setelan khusus Admin: mengirim "Pesan Admin" ke semua akun di perangkat ini,
 * baik manual (langsung) maupun berkala (mis. tiap 3 jam).
 */
@Composable
fun AdminBroadcastSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()

    var message by rememberSaveable { mutableStateOf(appPrefs.adminBroadcastMessage) }
    var intervalHours by rememberSaveable { mutableStateOf(appPrefs.adminBroadcastIntervalHours) }

    fun persistAndReschedule(enabled: Boolean, hours: Long, text: String) {
        AppPrefsStore.update(context) {
            it.copy(
                adminBroadcastEnabled = enabled,
                adminBroadcastIntervalHours = hours,
                adminBroadcastMessage = text
            )
        }
        AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
    }

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f),
        elevation = 9.dp,
        lipDepth = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Campaign,
                    contentDescription = "Pesan Admin",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pesan Admin ke Semua Akun",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Khusus Admin • notifikasi pengingat tagihan/kunjungan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { newValue ->
                    message = newValue
                    AppPrefsStore.update(context) { it.copy(adminBroadcastMessage = newValue) }
                },
                label = { Text("Isi pesan untuk semua akun") },
                placeholder = { Text("Contoh: Jangan lupa tagihan minggu ini, mohon diselesaikan sebelum Jumat.") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_message_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kirim berkala otomatis",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = if (appPrefs.adminBroadcastLastSentAtMillis > 0L) {
                            "Terakhir terkirim: ${formatDateTime(appPrefs.adminBroadcastLastSentAtMillis)}"
                        } else {
                            "Belum pernah terkirim"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = appPrefs.adminBroadcastEnabled,
                    onCheckedChange = { enabled ->
                        persistAndReschedule(enabled, intervalHours, message)
                    },
                    modifier = Modifier.testTag("toggle_admin_broadcast")
                )
            }


            Text(
                text = "Pesan otomatis (bisa aktif semua)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = if (appPrefs.adminBroadcastEnabled) {
                    "Tiap pesan aktif dikirim sekali sehari pada jamnya. Ketuk jam untuk mengubah."
                } else {
                    "Saklar \u201cKirim berkala otomatis\u201d di atas masih mati, jadi pesan otomatis belum dikirim. Jam tetap bisa diatur dulu."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BroadcastToggleRow(
                "Kata pengingat hadits", "Bergilir tiap pengiriman",
                appPrefs.broadcastHaditsEnabled, appPrefs.broadcastHaditsTimeMinutes,
                "toggle_broadcast_hadits",
                onChange = { v ->
                    AppPrefsStore.update(context) { it.copy(broadcastHaditsEnabled = v) }
                    AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                },
                onTimeChange = { minutes ->
                    AppPrefsStore.update(context) { it.copy(broadcastHaditsTimeMinutes = minutes) }
                    AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                }
            )
            BroadcastToggleRow(
                "Pengingat adzan", "Waktu shalat berikutnya (perkiraan Lebak)",
                appPrefs.broadcastAdzanEnabled, appPrefs.broadcastAdzanTimeMinutes,
                "toggle_broadcast_adzan",
                onChange = { v ->
                    AppPrefsStore.update(context) { it.copy(broadcastAdzanEnabled = v) }
                    AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                },
                onTimeChange = { minutes ->
                    AppPrefsStore.update(context) { it.copy(broadcastAdzanTimeMinutes = minutes) }
                    AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                }
            )
            BroadcastToggleRow(
                "Pengingat sahur", "Sahur & berbuka, khusus Ramadan",
                appPrefs.broadcastSahurEnabled, appPrefs.broadcastSahurTimeMinutes,
                "toggle_broadcast_sahur",
                onChange = { v ->
                    AppPrefsStore.update(context) { it.copy(broadcastSahurEnabled = v) }
                    AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                },
                onTimeChange = { minutes ->
                    AppPrefsStore.update(context) { it.copy(broadcastSahurTimeMinutes = minutes) }
                    AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                }
            )
            BroadcastToggleRow(
                "⏰ Cek pengingat jatuh tempo", "Jumlah jatuh tempo & lewat tempo hari ini",
                appPrefs.broadcastJatuhTempoEnabled, appPrefs.broadcastJatuhTempoTimeMinutes,
                "toggle_broadcast_jatuh_tempo",
                onChange = { v ->
                    AppPrefsStore.update(context) { it.copy(broadcastJatuhTempoEnabled = v) }
                    AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                },
                onTimeChange = { minutes ->
                    AppPrefsStore.update(context) { it.copy(broadcastJatuhTempoTimeMinutes = minutes) }
                    AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                }
            )

            Text(
                text = "Interval pesan manual berkala",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                INTERVAL_PRESETS.forEach { hours ->
                    FilterChip(
                        selected = intervalHours == hours,
                        onClick = {
                            intervalHours = hours
                            persistAndReschedule(
                                enabled = appPrefs.adminBroadcastEnabled,
                                hours = hours,
                                text = message
                            )
                        },
                        label = { Text("${hours}j") },
                        modifier = Modifier.testTag("admin_broadcast_interval_$hours")
                    )
                }
            }

            Text(
                text = "Interval ini hanya untuk isi pesan manual di atas. Pesan otomatis mengikuti jamnya masing-masing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (appPrefs.adminBroadcastEnabled) {
                            "Kirim berkala otomatis aktif. Pesan otomatis jalan pada jamnya, pesan manual tiap ${appPrefs.adminBroadcastIntervalHours} jam."
                        } else {
                            "Kirim berkala otomatis nonaktif, pesan otomatis tidak dikirim. Tombol Kirim Sekarang tetap bisa dipakai."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (message.isBlank()) {
                            Toast.makeText(context, "Isi pesan dulu.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (!ReminderScheduler.hasNotificationPermission(context)) {
                            Toast.makeText(
                                context,
                                "Izin notifikasi belum aktif. Aktifkan di Pengaturan HP.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@Button
                        }
                        val sent = AdminBroadcastWorker.sendNow(context, message)
                        Toast.makeText(
                            context,
                            if (sent) "Pesan admin terkirim ke semua akun." else "Gagal mengirim pesan.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("admin_broadcast_send_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim Sekarang")
                }

                TextButton(
                    onClick = {
                        message = ""
                        AppPrefsStore.update(context) {
                            it.copy(adminBroadcastMessage = "")
                        }
                        AdminBroadcastWorker.scheduleAll(context, forceDailyReplace = true)
                    },
                    modifier = Modifier.testTag("admin_broadcast_clear_button")
                ) {
                    Text("Hapus")
                }
            }

            Text(
                text = "Pesan tampil sebagai notifikasi \"Pesan Admin\" dan berlaku untuk semua akun di HP ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BroadcastToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    timeMinutes: Int,
    testTag: String,
    onChange: (Boolean) -> Unit,
    onTimeChange: (Int) -> Unit
) {
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val timeText = "%02d:%02d".format(timeMinutes / 60, timeMinutes % 60)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(testTag))
        }
        OutlinedButton(
            onClick = { showTimePicker = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(44.dp).testTag("${testTag}_time")
        ) {
            Text("Dikirim jam $timeText")
        }
    }
    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = timeMinutes / 60,
            initialMinute = timeMinutes % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Jam kirim $title") },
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
                    onTimeChange(timeState.hour * 60 + timeState.minute)
                    showTimePicker = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }
}
