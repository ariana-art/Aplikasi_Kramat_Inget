package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstallmentRequest
import com.example.data.model.computeInstallment
import com.example.data.model.formatRupiah

private val PERIODE_PRESETS = listOf(25, 50, 75, 100)

/**
 * Kalkulator Angsuran pinjaman.
 *
 * Rumus: Angsuran per Periode = (Plafon x Margin%) / Jumlah Periode (minggu) + Simpanan
 */
@Composable
fun InstallmentCalculatorScreen(
    modifier: Modifier = Modifier
) {
    var plafonText by rememberSaveable { mutableStateOf("") }
    var marginText by rememberSaveable { mutableStateOf("") }
    var tenorText by rememberSaveable { mutableStateOf("") }
    var periodeText by rememberSaveable { mutableStateOf("") }
    var simpananWajibText by rememberSaveable { mutableStateOf("") }
    var simpanLainText by rememberSaveable { mutableStateOf("") }

    val request = InstallmentRequest(
        plafon = plafonText.toLongOrNull() ?: 0L,
        marginPercentPerMonth = marginText.replace(',', '.').toDoubleOrNull() ?: 0.0,
        tenorMonths = tenorText.toIntOrNull() ?: 0,
        periode = periodeText.toIntOrNull() ?: 0,
        simpananWajib = simpananWajibText.toLongOrNull() ?: 0L,
        simpanLain = simpanLainText.toLongOrNull() ?: 0L
    )
    val result = remember(request) { computeInstallment(request) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---------- Hasil ----------
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.35f else 0.22f)
                ),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = null,
                            modifier = Modifier.height(18.dp)
                        )
                        Text(
                            text = "ANGSURAN PER PERIODE (MINGGU)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (request.periode > 0) formatRupiah(result.angsuranPerPeriode) else "—",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("angsuran_result_value")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Rumus: (Plafon × Margin%) ÷ Jumlah Periode (minggu) + Simpanan",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (request.periode <= 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Isi Periode (minggu) lebih dari 0 untuk melihat hasil.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // ---------- Input ----------
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Data Pinjaman",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )

                    OutlinedTextField(
                        value = plafonText,
                        onValueChange = { plafonText = it.filter(Char::isDigit) },
                        label = { Text("1. Plafon") },
                        prefix = { Text("Rp ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("calc_plafon_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = marginText,
                            onValueChange = { input ->
                                marginText = input.filter { it.isDigit() || it == '.' || it == ',' }
                            },
                            label = { Text("2. Margin") },
                            suffix = { Text("% / bln") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("calc_margin_input")
                        )
                        OutlinedTextField(
                            value = tenorText,
                            onValueChange = { tenorText = it.filter(Char::isDigit) },
                            label = { Text("Tenor") },
                            suffix = { Text("bln") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("calc_tenor_input")
                        )
                    }

                    Text(
                        text = "3. Periode (minggu)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PERIODE_PRESETS.forEach { preset ->
                            val selected = periodeText.toIntOrNull() == preset
                            FilterChip(
                                selected = selected,
                                onClick = { periodeText = preset.toString() },
                                label = { Text(preset.toString()) },
                                modifier = Modifier.testTag("calc_periode_chip_$preset")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = periodeText,
                        onValueChange = { periodeText = it.filter(Char::isDigit) },
                        label = { Text("Jumlah periode") },
                        suffix = { Text("minggu") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("calc_periode_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = simpananWajibText,
                            onValueChange = { simpananWajibText = it.filter(Char::isDigit) },
                            label = { Text("4. Simpanan Wajib") },
                            prefix = { Text("Rp ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("calc_simpanan_wajib_input")
                        )
                        OutlinedTextField(
                            value = simpanLainText,
                            onValueChange = { simpanLainText = it.filter(Char::isDigit) },
                            label = { Text("5. Simpan Lain") },
                            prefix = { Text("Rp ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("calc_simpan_lain_input")
                        )
                    }

                    TextButton(
                        onClick = {
                            plafonText = ""
                            marginText = ""
                            tenorText = ""
                            periodeText = ""
                            simpananWajibText = ""
                            simpanLainText = ""
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Reset")
                    }
                }
            }
        }

        // ---------- Rincian ----------
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.height(16.dp)
                        )
                        Text(
                            text = "Rincian",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    RincianRow("Margin nominal (Plafon × Margin%)", formatRupiah(result.marginNominal))
                    RincianRow("Simpanan wajib", formatRupiah(request.simpananWajib.coerceAtLeast(0L)))
                    RincianRow("Simpan lain", formatRupiah(request.simpanLain.coerceAtLeast(0L)))
                    RincianRow("Total simpanan", formatRupiah(result.totalSimpanan), emphasize = true)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    RincianRow(
                        "Pokok per minggu (Plafon ÷ Periode)",
                        if (request.periode > 0) formatRupiah(result.pokokPerPeriode) else "—"
                    )
                    RincianRow(
                        "Pokok per bulan (Plafon ÷ Tenor)",
                        if (request.tenorMonths > 0) formatRupiah(result.pokokPerBulan) else "—"
                    )
                    RincianRow(
                        "Total margin selama tenor",
                        if (request.tenorMonths > 0) formatRupiah(result.totalMarginSelamaTenor) else "—"
                    )
                    RincianRow(
                        "Total setoran (angsuran × periode)",
                        if (request.periode > 0) formatRupiah(result.totalSetoranPeriode) else "—"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    RincianRow(
                        "Setoran lengkap per minggu (pokok + margin + simpanan)",
                        if (request.periode > 0) formatRupiah(result.setoranLengkapPerPeriode) else "—",
                        emphasize = true
                    )
                }
            }
        }

        // ---------- Catatan ----------
        item {
            Text(
                text = "Periode dihitung dalam MINGGU (mis. 25 minggu). Hasil utama adalah angsuran " +
                    "margin + simpanan per minggu; pokok pinjaman ditampilkan terpisah pada rincian " +
                    "dan digabungkan pada baris setoran lengkap.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun RincianRow(
    label: String,
    value: String,
    emphasize: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (emphasize) {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}