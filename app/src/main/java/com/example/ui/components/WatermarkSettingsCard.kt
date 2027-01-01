package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.prefs.AppPrefsStore
import com.example.data.prefs.PhotoSizePreset
import com.example.ui.util.WatermarkRenderer
import com.example.ui.util.toWatermarkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

        // --- Pratinjau langsung ---
        Text(
            text = "Pratinjau",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        WatermarkPreview(
            logoPath = prefs.wmLogoPath,
            showLogo = prefs.wmShowLogo,
            scale = prefs.wmScale,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .testTag("wm_preview")
        )

        // --- Tema watermark ---
        Text(
            text = "Tema watermark",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WatermarkRenderer.Theme.entries.forEach { theme ->
                WmChip(
                    label = theme.label,
                    selected = WatermarkRenderer.Theme.fromRaw(prefs.wmTheme) == theme,
                    onClick = {
                        AppPrefsStore.update(context) { it.copy(wmTheme = theme.name) }
                    },
                    modifier = Modifier.testTag("wm_theme_${theme.name}")
                )
            }
        }

        // --- Ukuran watermark ---
        Text(
            text = "Ukuran watermark",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WM_SCALE_PRESETS.forEach { preset ->
                    WmChip(
                        label = preset.label,
                        selected = kotlin.math.abs(prefs.wmScale - preset.scale) < 0.02f,
                        onClick = {
                            AppPrefsStore.update(context) { it.copy(wmScale = preset.scale) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wm_scale_${preset.label.lowercase()}")
                    )
                }
            }
            Slider(
                value = prefs.wmScale,
                onValueChange = { value ->
                    AppPrefsStore.update(context) { it.copy(wmScale = value) }
                },
                valueRange = 0.6f..1.8f,
                steps = 11,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wm_scale_slider")
            )
            Text(
                text = "Ukuran sekarang: ${(prefs.wmScale * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // --- Ukuran foto yang disimpan ---
        Text(
            text = "Ukuran foto yang disimpan",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PhotoSizePreset.entries.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowPresets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (prefs.photoSizePreset == preset) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (prefs.photoSizePreset == preset) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    AppPrefsStore.update(context) {
                                        it.copy(photoSizePreset = preset)
                                    }
                                }
                                .testTag("photo_size_${preset.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (prefs.photoSizePreset == preset) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1
                                )
                                Text(
                                    text = "${preset.maxSide} px • ${preset.sizeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prefs.photoSizePreset == preset) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (rowPresets.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
            Text(
                text = "Foto diperkecil otomatis saat disimpan agar tidak memakan ruang penyimpanan.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // --- Rasio foto hasil akhir ---
        Text(
            text = "Rasio foto (agar tidak terpotong)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.example.data.prefs.PhotoAspectRatio.entries.forEach { ratio ->
                val selected = prefs.photoAspectRatio == ratio
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .clickable {
                            AppPrefsStore.update(context) { it.copy(photoAspectRatio = ratio) }
                        }
                        .testTag("photo_ratio_${ratio.name.lowercase()}")
                ) {
                    Text(
                        text = ratio.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
        Text(
            text = "3:4 cocok untuk foto tegak petugas. Penuh = foto apa adanya tanpa potong.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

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

        OutlinedButton(
            onClick = {
                val saved = copyAppLogoToInternal(context)
                if (saved != null) {
                    AppPrefsStore.update(context) {
                        it.copy(wmLogoPath = saved.absolutePath, wmShowLogo = true)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wm_use_app_logo")
        ) { Text("Pakai logo aplikasi") }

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

/**
 * Pratinjau hasil watermark pada foto contoh, memakai setelan yang aktif.
 * Membantu pengguna mengatur posisi & ukuran sebelum memotret.
 */
@Composable
fun WatermarkPreview(
    logoPath: String,
    showLogo: Boolean,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val prefs by AppPrefsStore.state.collectAsStateWithLifecycle()

    // Foto contoh cukup dibuat sekali; watermark dirender ulang saat setelan berubah.
    // Render dilakukan di background supaya slider tetap lancar.
    val sample = remember { WatermarkRenderer.samplePhoto(width = 960, height = 720) }
    var preview by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LaunchedEffect(
        sample,
        prefs.wmPosition,
        prefs.wmShowClock,
        prefs.wmClockFormat,
        prefs.wmShowCoordinates,
        prefs.wmShowAddress,
        prefs.wmShowRembug,
        prefs.wmShowFooter,
        prefs.wmFooterText,
        prefs.wmShowLogo,
        prefs.wmTheme,
        logoPath,
        showLogo,
        scale
    ) {
        preview = withContext(Dispatchers.Default) {
            runCatching {
                WatermarkRenderer.render(
                    source = sample,
                    config = prefs.toWatermarkConfig().copy(
                        showLogo = showLogo,
                        logoPath = logoPath,
                        scale = scale
                    ),
                    info = WatermarkRenderer.Info(
                        memberName = "Contoh Nama Anggota",
                        rembugName = "Rembug Contoh",
                        village = "Desa Contoh",
                        address = "Jl. Contoh No. 1, Kecamatan Contoh",
                        latitude = -7.2145,
                        longitude = 107.9025,
                        capturedAtMillis = System.currentTimeMillis()
                    )
                ).asImageBitmap()
            }.getOrNull()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        val current = preview
        if (current != null) {
            Image(
                bitmap = current,
                contentDescription = "Pratinjau watermark",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Pratinjau tidak tersedia",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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

private data class ScalePreset(val label: String, val scale: Float)

private val WM_SCALE_PRESETS = listOf(
    ScalePreset("Kecil", 0.75f),
    ScalePreset("Normal", 1f),
    ScalePreset("Besar", 1.3f),
    ScalePreset("Ekstra", 1.65f)
)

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

/** Salin logo/ikon aplikasi ini menjadi file logo watermark. */
private fun copyAppLogoToInternal(context: Context): File? = runCatching {
    val drawable = context.packageManager.getApplicationIcon(context.packageName)
    val size = 512
    val bitmap = android.graphics.Bitmap.createBitmap(
        size, size, android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(bitmap)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    val dir = File(context.filesDir, "watermark_logo").apply { mkdirs() }
    val target = File(dir, "logo_aplikasi.png")
    target.outputStream().use { output ->
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)
    }
    bitmap.recycle()
    target
}.getOrNull()
