package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.formatShortDate
import com.example.data.model.startOfDayMillis
import com.example.ui.pdf.RecapPrintDocument
import com.example.ui.pdf.RecapPrintRow
import com.example.ui.pdf.RecapPrintTheme
import com.example.ui.util.CompatibleAsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pratinjau kertas rekap di layar, memakai data dan tema yang sama
 * dengan PDF yang akan dicetak.
 */
@Composable
fun RecapPrintPreview(
    document: RecapPrintDocument,
    theme: RecapPrintTheme,
    modifier: Modifier = Modifier
) {
    val printedAt = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
    }
    when (theme) {
        RecapPrintTheme.HIJAU_KRAMAT -> HijauPreview(document, printedAt, modifier)
        RecapPrintTheme.BUKU_KAS -> BukuKasPreview(document, printedAt, modifier)
        RecapPrintTheme.KARTU -> KartuPreview(document, printedAt, modifier)
        RecapPrintTheme.ARSIP_BIRU -> ArsipPreview(document, printedAt, modifier)
    }
}

@Composable
private fun PreviewPhoto(row: RecapPrintRow, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val localFile = remember(row.photoPath) {
        row.photoPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFEEF4EE)),
        contentAlignment = Alignment.Center
    ) {
        when {
            localFile != null -> AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(localFile)
                    .size(720)
                    .crossfade(true)
                    .build(),
                contentDescription = "Foto ${row.title}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.matchParentSize()
            )
            row.photoUrl.isNotBlank() -> CompatibleAsyncImage(
                rawUrl = row.photoUrl,
                contentDescription = "Foto ${row.title}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.matchParentSize()
            )
            else -> Text(
                text = "tanpa foto",
                fontSize = 10.sp,
                color = Color(0xFF5C6B60)
            )
        }
    }
}

@Composable
private fun HijauPreview(
    document: RecapPrintDocument,
    printedAt: String,
    modifier: Modifier
) {
    val hijau = Color(0xFF14532D)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title.uppercase(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF17211B)
                )
                Text(
                    text = "${document.headerName.trim().ifBlank { "Koperasi Kramat Inget" }} · ${document.dateText}",
                    fontSize = 11.sp,
                    color = Color(0xFF4B5A50)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Dicetak $printedAt", fontSize = 10.sp, color = Color(0xFF4B5A50))
                Text("Halaman 1", fontSize = 10.sp, color = Color(0xFF4B5A50))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = listOf(
                document.countText,
                document.totalText?.let { "Total $it" },
                document.petugasText.takeIf { it.isNotBlank() }?.let { "Petugas $it" }
            ).filterNotNull().joinToString("  ·  "),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF17211B)
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(hijau)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(hijau)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Text("NO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(28.dp))
            Text("ANGGOTA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
            if (document.rows.any { it.rightText.isNotBlank() }) {
                Text("NOMINAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.End, modifier = Modifier.width(84.dp))
            }
            if (document.includePhotos) {
                Text("FOTO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(76.dp).padding(start = 8.dp))
            }
        }
        document.rows.forEachIndexed { index, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (index % 2 == 1) Color(0xFFFAFAF8) else Color.White)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text("${index + 1}", fontSize = 11.sp, color = Color(0xFF17211B), modifier = Modifier.width(28.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(row.title.ifBlank { "-" }, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17211B))
                    row.lines.forEach { line ->
                        Text(line, fontSize = 10.5.sp, color = Color(0xFF4B5A50))
                    }
                }
                if (document.rows.any { it.rightText.isNotBlank() }) {
                    Text(
                        row.rightText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF17211B),
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(84.dp)
                    )
                }
                if (document.includePhotos) {
                    PreviewPhoto(row, Modifier.width(76.dp).height(96.dp).padding(start = 8.dp))
                }
            }
            HorizontalDivider(color = Color(0xFFD9E2DA))
        }
        if (document.totalText != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(hijau)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Text(
                    "Total ${document.countText}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF17211B),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    document.totalText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF17211B)
                )
                if (document.includePhotos) Spacer(Modifier.width(76.dp))
            }
        }
        Text(
            "Foto ditampilkan utuh tanpa potong.",
            fontSize = 10.sp,
            color = Color(0xFF4B5A50)
        )
    }
}

@Composable
private fun BukuKasPreview(
    document: RecapPrintDocument,
    printedAt: String,
    modifier: Modifier
) {
    val ink = Color(0xFF26221C)
    val muted = Color(0xFF5C564A)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFFDFBF6))
            .padding(18.dp)
    ) {
        Text(
            document.headerName.trim().ifBlank { "Koperasi Kramat Inget" }.uppercase(),
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            color = ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            document.title.lowercase().replaceFirstChar { it.uppercase() },
            fontFamily = FontFamily.Serif,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "${document.dateText} · dicetak $printedAt",
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            color = muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = ink)
        Spacer(Modifier.height(3.dp))
        HorizontalDivider(color = ink)
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                listOf(
                    document.countText,
                    document.petugasText.takeIf { it.isNotBlank() }?.let { "petugas $it" }
                ).filterNotNull().joinToString(" · "),
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                color = ink,
                modifier = Modifier.weight(1f)
            )
            document.totalText?.let {
                Text(
                    "Total $it",
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink
                )
            }
        }
        document.rows.forEachIndexed { index, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    "${index + 1}",
                    fontFamily = FontFamily.Serif,
                    fontSize = 18.sp,
                    color = Color(0xFF8A7D5C),
                    modifier = Modifier.width(30.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        row.title.ifBlank { "-" },
                        fontFamily = FontFamily.Serif,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink
                    )
                    row.lines.forEach { line ->
                        Text(line, fontFamily = FontFamily.Serif, fontSize = 11.sp, color = muted)
                    }
                    if (row.rightText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            row.rightText,
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink
                        )
                    }
                }
                if (document.includePhotos) {
                    PreviewPhoto(row, Modifier.width(72.dp).height(92.dp))
                }
            }
            HorizontalDivider(color = Color(0xFFD8D2C4))
        }
        if (document.totalText != null) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = ink)
            Spacer(Modifier.height(3.dp))
            HorizontalDivider(color = ink)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    "Jumlah seluruhnya",
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.sp,
                    color = ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    document.totalText,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink
                )
            }
        }
    }
}

@Composable
private fun KartuPreview(
    document: RecapPrintDocument,
    printedAt: String,
    modifier: Modifier
) {
    val ink = Color(0xFF171717)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    document.headerName.trim().ifBlank { "Koperasi Kramat Inget" }.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF525252)
                )
                Text(
                    document.title.lowercase().replaceFirstChar { it.uppercase() },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink
                )
                Text(
                    "${document.dateText} · ${document.countText}",
                    fontSize = 11.sp,
                    color = Color(0xFF525252)
                )
            }
            if (document.totalText != null) {
                Column(
                    modifier = Modifier
                        .background(Color(0xFFFACC15))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("TOTAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ink)
                    Text(document.totalText, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        document.rows.withIndex().chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (index, row) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .border(BorderStroke(1.5.dp, ink))
                            .padding(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                row.title.ifBlank { "-" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                String.format(Locale.US, "%02d", index + 1),
                                fontSize = 10.sp,
                                color = Color(0xFF737373)
                            )
                        }
                        row.lines.forEach { line ->
                            Text(line, fontSize = 10.5.sp, color = Color(0xFF525252))
                        }
                        if (document.includePhotos) {
                            Spacer(Modifier.height(8.dp))
                            PreviewPhoto(row, Modifier.fillMaxWidth().height(150.dp))
                        }
                        if (row.rightText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                row.rightText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = ink
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(
            "Dicetak $printedAt · foto ditampilkan utuh tanpa potong",
            fontSize = 10.sp,
            color = Color(0xFF525252)
        )
    }
}

@Composable
private fun ArsipPreview(
    document: RecapPrintDocument,
    printedAt: String,
    modifier: Modifier
) {
    val biru = Color(0xFF1E3A5F)
    val ink = Color(0xFF17202B)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .width(92.dp)
                .background(biru)
                .padding(12.dp)
        ) {
            Text(
                document.headerName.trim().ifBlank { "Koperasi Kramat Inget" }.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFB9CBE0)
            )
            Spacer(Modifier.height(8.dp))
            document.title.lowercase().replaceFirstChar { it.uppercase() }
                .split(" ").forEach { word ->
                    Text(word, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            Spacer(Modifier.height(8.dp))
            Text(document.dateText, fontSize = 10.sp, color = Color(0xFFD7E3F0))
            Spacer(Modifier.height(24.dp))
            Text(document.countText, fontSize = 11.sp, color = Color.White)
            document.totalText?.let {
                Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            if (document.petugasText.isNotBlank()) {
                Text(document.petugasText, fontSize = 10.sp, color = Color(0xFFD7E3F0))
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text("NO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = biru, modifier = Modifier.width(24.dp))
                Text("ANGGOTA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = biru, modifier = Modifier.weight(1f))
                if (document.rows.any { it.rightText.isNotBlank() }) {
                    Text("NOMINAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = biru, textAlign = TextAlign.End, modifier = Modifier.width(76.dp))
                }
                if (document.includePhotos) {
                    Text("BUKTI", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = biru, modifier = Modifier.width(64.dp).padding(start = 6.dp))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(biru)
            )
            document.rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("${index + 1}", fontSize = 11.sp, color = ink, modifier = Modifier.width(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.title.ifBlank { "-" }, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ink)
                        row.lines.forEach { line ->
                            Text(line, fontSize = 10.5.sp, color = Color(0xFF52657A))
                        }
                    }
                    if (document.rows.any { it.rightText.isNotBlank() }) {
                        Text(
                            row.rightText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(76.dp)
                        )
                    }
                    if (document.includePhotos) {
                        PreviewPhoto(row, Modifier.width(64.dp).height(82.dp).padding(start = 6.dp))
                    }
                }
                HorizontalDivider(color = Color(0xFFE2E8F0))
            }
            if (document.totalText != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(biru)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        "Total ${document.countText}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(document.totalText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ink)
                    if (document.includePhotos) Spacer(Modifier.width(64.dp))
                }
            }
            Text(
                "Dicetak $printedAt · foto utuh tanpa potong",
                fontSize = 10.sp,
                color = Color(0xFF52657A)
            )
        }
    }
}

/** Pilihan 4 tema cetak, dua kolom agar nama tema tidak terpotong. */
@Composable
fun RecapPrintThemeSelector(
    selected: RecapPrintTheme,
    onSelect: (RecapPrintTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val dots = mapOf(
        RecapPrintTheme.HIJAU_KRAMAT to Color(0xFF14532D),
        RecapPrintTheme.BUKU_KAS to Color(0xFF8A7D5C),
        RecapPrintTheme.KARTU to Color(0xFFFACC15),
        RecapPrintTheme.ARSIP_BIRU to Color(0xFF1E3A5F)
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RecapPrintTheme.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { theme ->
                    val isSelected = theme == selected
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { onSelect(theme) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(dots.getValue(theme))
                                    .border(1.dp, Color(0xFF9AA39C), CircleShape)
                            )
                            Text(
                                text = theme.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pilihan tanggal tunggal untuk cetak: Hari ini, Kemarin, atau tanggal lain.
 * Hanya data tanggal terpilih yang masuk preview dan PDF.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecapPrintDateSelector(
    selectedDayMillis: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { startOfDayMillis(System.currentTimeMillis()) }
    val yesterday = today - 24L * 60L * 60L * 1000L
    val selectedDay = startOfDayMillis(selectedDayMillis)
    var showDatePicker by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrintDateChip(
                label = "Hari ini",
                selected = selectedDay == today,
                onClick = { onSelect(today) },
                modifier = Modifier.weight(1f)
            )
            PrintDateChip(
                label = "Kemarin",
                selected = selectedDay == yesterday,
                onClick = { onSelect(yesterday) },
                modifier = Modifier.weight(1f)
            )
            PrintDateChip(
                label = "Pilih tanggal",
                selected = selectedDay != today && selectedDay != yesterday,
                onClick = { showDatePicker = true },
                modifier = Modifier.weight(1.2f)
            )
        }
        Text(
            text = "Tanggal dicetak: ${formatShortDate(selectedDay)} (hanya tanggal ini)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedDay)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { picked ->
                        onSelect(utcPickerToLocalDayForPrint(picked))
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun PrintDateChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** DatePicker Material memakai tengah malam UTC, ubah ke hari lokal. */
private fun utcPickerToLocalDayForPrint(utcMillis: Long): Long {
    val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val local = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.YEAR, utc.get(java.util.Calendar.YEAR))
        set(java.util.Calendar.MONTH, utc.get(java.util.Calendar.MONTH))
        set(java.util.Calendar.DAY_OF_MONTH, utc.get(java.util.Calendar.DAY_OF_MONTH))
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    return local.timeInMillis
}

/**
 * Layar preview sebelum cetak: pilihan tanggal tunggal, pilihan tema,
 * pratinjau kertas dengan data nyata, lalu tombol cetak.
 */
@Composable
fun RecapPrintDialog(
    title: String,
    document: RecapPrintDocument,
    theme: RecapPrintTheme,
    onThemeChange: (RecapPrintTheme) -> Unit,
    selectedDayMillis: Long,
    onSelectDay: (Long) -> Unit,
    breakdownText: String,
    emptyText: String,
    includeOtherPetugas: Boolean,
    onToggleIncludeOtherPetugas: (Boolean) -> Unit,
    includePhotos: Boolean,
    onIncludePhotosChange: (Boolean) -> Unit,
    remoteLoading: Boolean,
    isGeneratingPdf: Boolean,
    onDismiss: () -> Unit,
    onPrint: () -> Unit,
    onOpenPdf: () -> Unit,
    onSharePdf: () -> Unit,
    extraSettings: @Composable () -> Unit = {}
) {
    val canPrint = document.rows.isNotEmpty() && !isGeneratingPdf
    Dialog(
        onDismissRequest = { if (!isGeneratingPdf) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = breakdownText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onDismiss, enabled = !isGeneratingPdf) {
                        Text("Tutup")
                    }
                }
                if (remoteLoading || isGeneratingPdf) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = if (isGeneratingPdf) {
                                "Menyiapkan PDF dan memuat foto..."
                            } else {
                                "Menyinkronkan data petugas lain..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column {
                            Text(
                                text = "Tanggal yang dicetak",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            RecapPrintDateSelector(
                                selectedDayMillis = selectedDayMillis,
                                onSelect = onSelectDay
                            )
                        }
                    }
                    item {
                        Column {
                            Text(
                                text = "Tema cetak",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            RecapPrintThemeSelector(selected = theme, onSelect = onThemeChange)
                        }
                    }
                    item {
                        Column {
                        Text(
                            text = "Preview",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        if (document.rows.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Tidak ada data pada tanggal ini",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = emptyText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                shadowElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RecapPrintPreview(document = document, theme = theme)
                            }
                        }
                        }
                    }
                    item {
                        Column {
                            PrintToggleRow(
                                label = "Sertakan inputan semua petugas",
                                checked = includeOtherPetugas,
                                onCheckedChange = onToggleIncludeOtherPetugas
                            )
                            PrintToggleRow(
                                label = "Sertakan foto",
                                checked = includePhotos,
                                onCheckedChange = onIncludePhotosChange
                            )
                            extraSettings()
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPrint,
                        enabled = canPrint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = if (isGeneratingPdf) "Menyiapkan..." else "Cetak",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenPdf,
                            enabled = canPrint,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) { Text("Buka PDF") }
                        OutlinedButton(
                            onClick = onSharePdf,
                            enabled = canPrint,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) { Text("Bagikan") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrintToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
