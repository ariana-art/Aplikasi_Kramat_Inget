package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.AppPrefsStore
import com.example.data.prefs.WidgetStyle
import com.example.widget.KramatWidgetUpdater

/**
 * Pilihan gaya widget layar utama.
 *
 * Mengganti gaya langsung memperbarui widget yang sudah terpasang,
 * tanpa perlu memasang ulang dari layar utama HP.
 */
@Composable
fun WidgetStyleSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()
    val selected = appPrefs.widgetStyle

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Widget Layar Utama",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Pilih gaya widget Kramat Inget di layar utama HP. " +
                        "Widget yang sudah terpasang langsung berubah mengikuti pilihan ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            WidgetStyle.entries.forEach { style ->
                WidgetStyleOption(
                    style = style,
                    isSelected = style == selected,
                    onClick = {
                        AppPrefsStore.update(context) { it.copy(widgetStyle = style) }
                        KramatWidgetUpdater.requestUpdate(context)
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetStyleOption(
    style: WidgetStyle,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("widget_style_${style.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetStylePreview(style = style)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = style.label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = style.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (isSelected) {
            Text(
                text = "Dipakai",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** Pratinjau kecil: angka lewat tempo besar di atas latar gaya itu. */
@Composable
private fun WidgetStylePreview(style: WidgetStyle) {
    val isHijau = style == WidgetStyle.HIJAU_KRAMAT
    Box(
        modifier = Modifier
            .width(72.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isHijau) Color(0xFF0F2E1F) else Color(0xFFFDFBF6))
            .border(
                width = 1.dp,
                color = if (isHijau) Color(0xFF0F2E1F) else Color(0xFFE7E0CF),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(8.dp)
    ) {
        Column {
            Text(
                text = "Kramat Inget",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (isHijau) FontFamily.Default else FontFamily.Serif
                ),
                color = if (isHijau) Color.White else Color(0xFF26221C),
                maxLines = 1
            )
            Text(
                text = "3 lewat tempo",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = if (isHijau) Color(0xFFFACC15) else Color(0xFF991B1B),
                maxLines = 1
            )
        }
    }
}
