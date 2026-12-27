package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.prefs.AppPrefsStore
import com.example.ui.util.WatermarkRenderer
import java.io.File

/**
 * Setelan isi watermark foto Report Anggota.
 * Tersimpan di setelan aplikasi sehingga semua akun pada perangkat ini ikut.
 */
@Composable
fun WatermarkSettingsCard(modifier: Modifier = Modifier) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.26f),
        elevation = 8.dp,
        lipDepth = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.BrandingWatermark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Watermark Report Anggota",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Khusus Admin • dipakai semua akun di HP ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            WatermarkSettingsContent()
        }
    }
}

/**
 * Isi pengaturan watermark yang bisa dipakai ulang di kartu Setelan maupun
 * di bottom sheet Report Anggota: posisi, logo, dan keterangan yang tampil.
 */
@Composable
fun WatermarkSettingsContent(
    modifier: Modifier = Modifier,
    noteText: String? = null
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val prefs by AppPrefsStore.state.collectAsStateWithLifecycle()
    var footerDraft by rememberSaveable(prefs.wmFooterText) { mutableStateOf(prefs.wmFooterText) }

    val logoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = copyLogoToInternal(context, uri)
            if (saved != null) {
                AppPrefsStore.update(context) {
                    it.copy(wmLogoPath = saved.absolutePath, wmShowLogo = true)
                }
            }
        }
    }

    val currentPosition = remember(prefs.wmPosition) {
        WatermarkRenderer.Position.fromRaw(prefs.wmPosition)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (noteText != null) {
            Text(
                text = noteText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // --- Posisi watermark ---
        Text(
            text = "Posisi watermark",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            WatermarkRenderer.Position.entries.chunked(2).forEach { rowPositions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowPositions.forEach { position ->
                        WmChip(
                            label = position.label,
                            selected = currentPosition == position,
                            onClick = {
                                AppPrefsStore.update(context) { it.copy(wmPosition = position.name) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wm_pos_${position.name}")
                        )
                    }
                    if (rowPositions.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // --- Logo ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (prefs.wmLogoPath.isNotBlank()) {
                AsyncImage(
                    model = File(prefs.wmLogoPath),
                    contentDescription = "Logo watermark",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { logoPicker.launch("image/*") }
                        .testTag("wm_pick_logo_empty"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.BrandingWatermark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (prefs.wmLogoPath.isBlank()) "Belum ada logo" else "Logo terpasang",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "PNG transparan paling bagus",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (prefs.wmLogoPath.isNotBlank()) {
                IconButton(onClick = {
                    AppPrefsStore.update(context) { it.copy(wmLogoPath = "") }
                }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Hapus logo",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            OutlinedButton(
                onClick = { logoPicker.launch("image/*") },
                modifier = Modifier.testTag("wm_pick_logo")
            ) { Text(if (prefs.wmLogoPath.isBlank()) "Pilih" else "Ganti") }
        }

        // --- Keterangan yang ditampilkan ---
        Text(
            text = "Keterangan yang ditampilkan",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SwitchRow(
            title = "Tampilkan logo",
            checked = prefs.wmShowLogo,
            onCheckedChange = { value ->
                AppPrefsStore.update(context) { it.copy(wmShowLogo = value) }
            }
        )
        SwitchRow(
            title = "Tampilkan jam & tanggal",
            checked = prefs.wmShowClock,
            onCheckedChange = { value ->
                AppPrefsStore.update(context) { it.copy(wmShowClock = value) }
            }
        )
        if (prefs.wmShowClock) {
            Text(
                text = "Format jam",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CLOCK_FORMATS.chunked(2).forEach { rowFormats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowFormats.forEach { format ->
                            WmChip(
                                label = clockFormatLabel(format),
                                selected = prefs.wmClockFormat == format,
                                onClick = {
                                    AppPrefsStore.update(context) { it.copy(wmClockFormat = format) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowFormats.size == 1) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        SwitchRow(
            title = "Tampilkan koordinat GPS",
            checked = prefs.wmShowCoordinates,
            onCheckedChange = { value ->
                AppPrefsStore.update(context) { it.copy(wmShowCoordinates = value) }
            }
        )
        SwitchRow(
            title = "Tampilkan alamat",
            checked = prefs.wmShowAddress,
            onCheckedChange = { value ->
                AppPrefsStore.update(context) { it.copy(wmShowAddress = value) }
            }
        )
        SwitchRow(
            title = "Tampilkan rembug & desa",
            checked = prefs.wmShowRembug,
            onCheckedChange = { value ->
                AppPrefsStore.update(context) { it.copy(wmShowRembug = value) }
            }
        )
        SwitchRow(
            title = "Tampilkan teks footer",
            checked = prefs.wmShowFooter,
            onCheckedChange = { value ->
                AppPrefsStore.update(context) { it.copy(wmShowFooter = value) }
            }
        )
        if (prefs.wmShowFooter) {
            OutlinedTextField(
                value = footerDraft,
                onValueChange = { text ->
                    footerDraft = text
                    AppPrefsStore.update(context) { it.copy(wmFooterText = text) }
                },
                label = { Text("Teks footer watermark") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun WmChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            maxLines = 1
        )
    }
}

private val CLOCK_FORMATS = listOf(
    "dd MMM yyyy • HH:mm",
    "dd/MM/yyyy HH:mm",
    "EEEE, dd MMM yyyy • HH:mm",
    "dd MMM yyyy • HH:mm:ss"
)

private fun clockFormatLabel(format: String): String = when (format) {
    "dd MMM yyyy • HH:mm" -> "26 Des 2026 • 14:05"
    "dd/MM/yyyy HH:mm" -> "26/12/2026 14:05"
    "EEEE, dd MMM yyyy • HH:mm" -> "Sabtu, 26 Des • 14:05"
    "dd MMM yyyy • HH:mm:ss" -> "26 Des 2026 • 14:05:30"
    else -> format
}

private fun copyLogoToInternal(context: Context, uri: Uri): File? = runCatching {
    val dir = File(context.filesDir, "watermark_logo").apply { mkdirs() }
    val target = File(dir, "logo_${System.currentTimeMillis()}.png")
    context.contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    target
}.getOrNull()
