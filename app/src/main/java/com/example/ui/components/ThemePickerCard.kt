package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.AppPrefsStore
import com.example.data.prefs.AppThemePalette
import com.example.data.prefs.ThemeMode

/**
 * Setelan tampilan: palet rekomendasi terkurasi atau warna pilihan sendiri.
 *
 * Apa pun warnanya, tampilannya tetap solid tanpa gradasi dan glow, dan
 * kontras teks dijaga otomatis oleh tema. Satu font Plus Jakarta.
 */
@Composable
fun ThemePickerCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Tampilan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Pilih warna rekomendasi atau warna sendiri. Kontras teks dijaga otomatis, tanpa gradasi dan glow.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Rekomendasi",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            AppThemePalette.recommended.chunked(2).forEach { rowPalettes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPalettes.forEach { palette ->
                        PaletteChoice(
                            palette = palette,
                            selected = appPrefs.themePalette == palette,
                            onClick = {
                                AppPrefsStore.update(context) { it.copy(themePalette = palette) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowPalettes.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }

            Text(
                text = "Warna sendiri",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            CustomColorPicker(
                selected = appPrefs.themePalette == AppThemePalette.CUSTOM,
                customColorHex = appPrefs.customThemeColorHex,
                onColorChange = { hex ->
                    AppPrefsStore.update(context) {
                        it.copy(
                            themePalette = AppThemePalette.CUSTOM,
                            customThemeColorHex = hex
                        )
                    }
                }
            )

            Text(
                text = "Terang atau gelap",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            ThemeModeRow(
                selected = appPrefs.themeMode,
                onSelect = { mode ->
                    AppPrefsStore.update(context) { it.copy(themeMode = mode) }
                }
            )
        }
    }
}

@Composable
private fun PaletteChoice(
    palette: AppThemePalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.testTag("theme_palette_${palette.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(palette.seedHex))
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Terpilih",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Column {
                Text(
                    text = palette.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Text(
                    text = palette.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun CustomColorPicker(
    selected: Boolean,
    customColorHex: Long,
    onColorChange: (Long) -> Unit
) {
    val initialHsv = remember(customColorHex) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(Color(customColorHex).toArgb(), hsv)
        hsv
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0.15f, 1f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.2f, 1f)) }

    fun apply() {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
        onColorChange(argb.toLong() and 0xFFFFFFFFL)
    }

    val preview = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value)))
    val hexText = "#%06X".format(preview.toArgb() and 0xFFFFFF)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(preview)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { apply() }
                    .testTag("theme_custom_preview")
            ) {
                Text(
                    text = if (selected) "Warna sendiri $hexText" else "Ketuk untuk pakai $hexText",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (preview.luminance() > 0.35f) Color.Black else Color.White
                )
            }
        }
        Text(
            text = "Warna",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = hue,
            onValueChange = { hue = it },
            onValueChangeFinished = { apply() },
            valueRange = 0f..360f,
            modifier = Modifier.testTag("theme_custom_hue")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0f, 30f, 60f, 120f, 180f, 210f, 270f, 330f).forEach { h ->
                val dot = Color(
                    android.graphics.Color.HSVToColor(floatArrayOf(h, saturation, value))
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(dot)
                        .clickable {
                            hue = h
                            apply()
                        }
                )
            }
        }
        Text(
            text = "Kejenuhan",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = saturation,
            onValueChange = { saturation = it },
            onValueChangeFinished = { apply() },
            valueRange = 0.15f..1f,
            modifier = Modifier.testTag("theme_custom_saturation")
        )
        Text(
            text = "Kecerahan",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { apply() },
            valueRange = 0.2f..1f,
            modifier = Modifier.testTag("theme_custom_value")
        )
        Text(
            text = "Warna yang terlalu terang otomatis digelapkan secukupnya agar teks putih tetap terbaca.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ThemeModeRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ThemeMode.entries.forEach { mode ->
            val isSelected = selected == mode
            Surface(
                onClick = { onSelect(mode) },
                shape = RoundedCornerShape(999.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_mode_${mode.name.lowercase()}")
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp)
                )
            }
        }
    }
}

/** Pilihan cepat warna rekomendasi dan terang atau gelap dari Beranda dan Akun. */
@Composable
fun QuickThemePickerDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tampilan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Warna rekomendasi, kontras teks dijaga otomatis. Warna sendiri bisa diatur di Akun, bagian Tampilan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppThemePalette.recommended.chunked(2).forEach { rowPalettes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPalettes.forEach { palette ->
                            PaletteChoice(
                                palette = palette,
                                selected = appPrefs.themePalette == palette,
                                onClick = {
                                    AppPrefsStore.update(context) {
                                        it.copy(themePalette = palette)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowPalettes.size == 1) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
                ThemeModeRow(
                    selected = appPrefs.themeMode,
                    onSelect = { mode ->
                        AppPrefsStore.update(context) { it.copy(themeMode = mode) }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Selesai")
            }
        }
    )
}
