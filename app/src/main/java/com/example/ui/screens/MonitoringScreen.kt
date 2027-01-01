package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Menu Monitoring Pembiayaan, diadaptasi dari repo Monitoring_Pemb:
 * form data anggota, kunjungan, hasil monitoring, dokumentasi, dan arsip lokal.
 */
@Composable
fun MonitoringScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var nama by rememberSaveable { mutableStateOf("") }
    var noPembiayaan by rememberSaveable { mutableStateOf("") }
    var plafon by rememberSaveable { mutableStateOf("") }
    var petugas by rememberSaveable { mutableStateOf("") }
    var alamat by rememberSaveable { mutableStateOf("") }
    var kesesuaian by rememberSaveable { mutableStateOf("") }
    var kondisiUsaha by rememberSaveable { mutableStateOf("") }
    var kemampuanBayar by rememberSaveable { mutableStateOf("") }
    var temuan by rememberSaveable { mutableStateOf("") }
    var fotoRumah by rememberSaveable { mutableStateOf(false) }
    var fotoUsaha by rememberSaveable { mutableStateOf(false) }
    var fotoAset by rememberSaveable { mutableStateOf(false) }
    var arsip by remember { mutableStateOf(loadArsip(context)) }
    var pesan by rememberSaveable { mutableStateOf("") }

    fun ringkasan(): String =
        "Monitoring Pembiayaan\nAnggota: $nama\nNo Pembiayaan: $noPembiayaan\n" +
            "Plafon: Rp ${plafon.filter(Char::isDigit).reversed().chunked(3).joinToString(".").reversed()}\n" +
            "Petugas: $petugas\nAlamat kunjungan: $alamat\nKesesuaian: $kesesuaian\n" +
            "Kondisi usaha: $kondisiUsaha\nKemampuan bayar: $kemampuanBayar\nTemuan: $temuan\n" +
            "Dokumentasi: rumah=${if (fotoRumah) "✓" else "-"} usaha=${if (fotoUsaha) "✓" else "-"} aset=${if (fotoAset) "✓" else "-"}"

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("monitoring_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Monitoring Pembiayaan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Form kunjungan monitoring anggota, tersimpan di arsip HP.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item { SectionTitle("A. Data Anggota") }
        item { Field("Nama anggota *", nama) { nama = it } }
        item { Field("No pembiayaan", noPembiayaan) { noPembiayaan = it } }
        item {
            OutlinedTextField(
                value = plafon.filter(Char::isDigit).reversed().chunked(3).joinToString(".").reversed(),
                onValueChange = { plafon = it.filter(Char::isDigit) },
                label = { Text("Plafon pembiayaan") },
                prefix = { Text("Rp ") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { SectionTitle("B. Data Kunjungan") }
        item { Field("Petugas lapangan", petugas) { petugas = it } }
        item { Field("Alamat kunjungan", alamat) { alamat = it } }
        item { SectionTitle("C. Hasil Monitoring") }
        item { Field("Kesesuaian pembiayaan", kesesuaian) { kesesuaian = it } }
        item { Field("Kondisi usaha", kondisiUsaha) { kondisiUsaha = it } }
        item { Field("Kemampuan bayar", kemampuanBayar) { kemampuanBayar = it } }
        item { Field("Temuan lain", temuan) { temuan = it } }
        item { SectionTitle("D. Dokumentasi") }
        item {
            Column {
                CheckRow("Foto rumah", fotoRumah) { fotoRumah = it }
                CheckRow("Foto usaha", fotoUsaha) { fotoUsaha = it }
                CheckRow("Foto aset", fotoAset) { fotoAset = it }
            }
        }
        if (pesan.isNotBlank()) {
            item { Text(pesan, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (nama.isBlank()) {
                            pesan = "Nama anggota wajib diisi."
                        } else {
                            val entry = ringkasan()
                            arsip = listOf(entry) + arsip
                            saveArsip(context, arsip)
                            pesan = "Tersimpan ke arsip ✓"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("monitoring_save")
                ) { Text("Simpan ke Arsip") }
                OutlinedButton(
                    onClick = {
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, ringkasan())
                            setPackage("com.whatsapp")
                        }
                        try { context.startActivity(intent) } catch (e: Exception) {
                            context.startActivity(
                                android.content.Intent.createChooser(
                                    android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(android.content.Intent.EXTRA_TEXT, ringkasan())
                                    }, "Kirim monitoring"
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Kirim WA") }
            }
        }
        item { SectionTitle("Arsip Monitoring (${arsip.size})") }
        items(arsip) { entry ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(entry, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}

private fun loadArsip(context: Context): List<String> =
    context.getSharedPreferences("monitoring_pembiayaan", Context.MODE_PRIVATE)
        .getString("arsip", "").orEmpty()
        .split("\n---\n").filter { it.isNotBlank() }

private fun saveArsip(context: Context, arsip: List<String>) {
    context.getSharedPreferences("monitoring_pembiayaan", Context.MODE_PRIVATE)
        .edit().putString("arsip", arsip.joinToString("\n---\n")).apply()
}
