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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
        val anyAuto = appPrefs.broadcastHaditsEnabled || appPrefs.broadcastAdzanEnabled ||
            appPrefs.broadcastSahurEnabled || appPrefs.broadcastJatuhTempoEnabled
        if ((enabled && text.isNotBlank()) || anyAuto) {
            AdminBroadcastWorker.schedule(context, hours)
        } else {
            AdminBroadcastWorker.cancel(context)
        }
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
                        if (enabled && message.isBlank()) {
                            Toast.makeText(
                                context,
                                "Isi pesan dulu sebelum mengaktifkan.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@Switch
                        }
                        persistAndReschedule(enabled, intervalHours, message)
                    },
                    modifier = Modifier.testTag("toggle_admin_broadcast")
                )
            }


            Text(
                text = "Pesan otomatis (bisa aktif semua)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            BroadcastToggleRow("📜 Kata pengingat hadits", "Bergilir tiap pengiriman", appPrefs.broadcastHaditsEnabled, "toggle_broadcast_hadits") { v ->
                AppPrefsStore.update(context) { it.copy(broadcastHaditsEnabled = v) }
                if (v) AdminBroadcastWorker.schedule(context, intervalHours)
            }
            BroadcastToggleRow("🕌 Pengingat adzan", "Waktu shalat berikutnya (perkiraan Lebak)", appPrefs.broadcastAdzanEnabled, "toggle_broadcast_adzan") { v ->
                AppPrefsStore.update(context) { it.copy(broadcastAdzanEnabled = v) }
                if (v) AdminBroadcastWorker.schedule(context, intervalHours)
            }
            BroadcastToggleRow("🌙 Pengingat sahur", "Sahur & berbuka, khusus Ramadan", appPrefs.broadcastSahurEnabled, "toggle_broadcast_sahur") { v ->
                AppPrefsStore.update(context) { it.copy(broadcastSahurEnabled = v) }
                if (v) AdminBroadcastWorker.schedule(context, intervalHours)
            }
            BroadcastToggleRow("⏰ Cek pengingat jatuh tempo", "Jumlah jatuh tempo & lewat tempo hari ini", appPrefs.broadcastJatuhTempoEnabled, "toggle_broadcast_jatuh_tempo") { v ->
                AppPrefsStore.update(context) { it.copy(broadcastJatuhTempoEnabled = v) }
                if (v) AdminBroadcastWorker.schedule(context, intervalHours)
            }

            Text(
                text = "Interval pengiriman",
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
                            "Pesan berkala aktif setiap ${appPrefs.adminBroadcastIntervalHours} jam."
                        } else {
                            "Pesan berkala nonaktif. Tombol kirim manual tetap bisa dipakai."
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
                            it.copy(adminBroadcastMessage = "", adminBroadcastEnabled = false)
                        }
                        AdminBroadcastWorker.cancel(context)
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

@Composable
private fun BroadcastToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onChange: (Boolean) -> Unit
) {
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
}
