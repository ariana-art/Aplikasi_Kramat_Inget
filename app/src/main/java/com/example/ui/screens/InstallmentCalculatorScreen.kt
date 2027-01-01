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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstallmentRequest
import com.example.data.model.computeInstallment
import com.example.data.model.formatRupiah
import com.example.ui.theme.LocalAppAccents

private val PERIODE_PRESETS = listOf(25, 50, 75, 100)

/**
 * Kalkulator Angsuran pinjaman.
 *
 * Rumus:
 *   Total margin (%)  = margin per bulan x tenor
 *   Margin (Rp)       = plafon x total margin
 *   Angsuran / minggu = (plafon + margin) / jumlah periode (minggu) + simpanan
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
    val isDark = LocalAppAccents.current.isDark
    val marginPerMonthText = if (marginText.isBlank()) "Belum dihitung" else formatPercent(request.marginPercentPerMonth)
    val totalMarginPercentText = formatPercent(result.totalMarginPercent)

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
                            text = "ANGSURAN PER MINGGU",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (request.periode > 0) formatRupiah(result.angsuranPerPeriode) else "Belum dihitung",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("angsuran_result_value")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "(Plafon + Margin) ÷ Jumlah Periode (minggu) + Simpanan",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Total margin: $marginPerMonthText/bln × " +
                            "${request.tenorMonths.coerceAtLeast(0)} bln = $totalMarginPercentText" +
                            " (${formatRupiah(result.marginNominal)})",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                    )
                    if (request.periode <= 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Isi Periode (minggu) lebih dari 0 untuk melihat hasil.",
                            style = MaterialTheme.typography.bodySmall,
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
                        value = formatThousands(plafonText),
                        onValueChange = { plafonText = normalizeDigits(it) },
                        label = { Text("1. Plafon") },
                        prefix = { Text("Rp") },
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
                            value = formatThousands(simpananWajibText),
                            onValueChange = { simpananWajibText = normalizeDigits(it) },
                            label = { Text("4. Simpanan Wajib") },
                            prefix = { Text("Rp") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("calc_simpanan_wajib_input")
                        )
                        OutlinedTextField(
                            value = formatThousands(simpanLainText),
                            onValueChange = { simpanLainText = normalizeDigits(it) },
                            label = { Text("5. Simpan Lain") },
                            prefix = { Text("Rp") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("calc_simpan_lain_input")
                        )
                    }

                    val calcContext = LocalContext.current
                    TextButton(
                        onClick = {
                            val msg = "Simulasi angsuran Kramat Inget: angsuran per minggu " +
                                (if (request.periode > 0) formatRupiah(result.angsuranPerPeriode) else "-") +
                               ", total setoran " +
                                (if (request.periode > 0) formatRupiah(result.totalSetoranPeriode) else "-") + "."
                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, msg)
                                setPackage("com.whatsapp")
                            }
                            try { calcContext.startActivity(intent) } catch (e: Exception) {
                                calcContext.startActivity(
                                    android.content.Intent.createChooser(
                                        android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, msg)
                                        }, "Kirim simulasi"
                                    )
                                )
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Kirim ke WA")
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

        // ---------- Informasi / Rincian ----------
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

                    // Informasi utama yang diminta: total margin
                    RincianRow(
                        "1. Total margin",
                        "$totalMarginPercentText  •  ${formatRupiah(result.marginNominal)}",
                        emphasize = true
                    )
                    RincianRow("Margin per bulan", "$marginPerMonthText  •  ${formatRupiah(result.marginPerMonth)}")
                    RincianRow("Tenor", "${request.tenorMonths.coerceAtLeast(0)} bulan")
                    RincianRow("Pokok + margin", formatRupiah(result.pokokPlusMargin))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    RincianRow("Simpanan wajib", formatRupiah(request.simpananWajib.coerceAtLeast(0L)))
                    RincianRow("Simpan lain", formatRupiah(request.simpanLain.coerceAtLeast(0L)))
                    RincianRow("Total simpanan", formatRupiah(result.totalSimpanan), emphasize = true)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    RincianRow(
                        "Pokok per minggu (Plafon ÷ Periode)",
                        if (request.periode > 0) formatRupiah(result.pokokPerPeriode) else "Belum dihitung"
                    )
                    RincianRow(
                        "Pokok per bulan (Plafon ÷ Tenor)",
                        if (request.tenorMonths > 0) formatRupiah(result.pokokPerBulan) else "Belum dihitung"
                    )
                    RincianRow(
                        "Total setoran (angsuran × periode)",
                        if (request.periode > 0) formatRupiah(result.totalSetoranPeriode) else "Belum dihitung"
                    )
                }
            }
        }

        // ---------- Catatan ----------
        item {
            Text(
                text = "Margin dihitung dari Plafon × (margin per bulan × tenor). " +
                    "Periode dihitung dalam minggu, dan simpanan ditambahkan ke angsuran tiap minggu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

private fun formatPercent(value: Double): String {
    val rounded = Math.round(value * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}%" else "$rounded%"
}

/** Menyimpan hanya digit, tanpa nol di depan, agar mudah diformat ulang. */
private fun normalizeDigits(input: String): String {
    val digits = input.filter(Char::isDigit)
    if (digits.isEmpty()) return ""
    return digits.trimStart('0').ifEmpty { "0" }
}

/** Format ribuan dengan titik, mis. 5000000 -> "5.000.000". */
private fun formatThousands(digits: String): String {
    if (digits.isEmpty()) return ""
    val builder = StringBuilder()
    var counter = 0
    for (index in digits.lastIndex downTo 0) {
        if (counter > 0 && counter % 3 == 0) builder.append('.')
        builder.append(digits[index])
        counter++
    }
    return builder.reverse().toString()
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