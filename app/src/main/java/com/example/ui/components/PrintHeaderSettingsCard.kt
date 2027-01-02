package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.AppPrefsStore
import com.example.data.prefs.DEFAULT_PRINT_HEADER_NAME

/**
 * Setelan nama kop cetak.
 *
 * Nama ini muncul di kop hasil cetak rekap transfer dan rekap foto
 * anggota, di semua tema cetak. Kosong berarti kembali ke nama bawaan.
 */
@Composable
fun PrintHeaderSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()

    var name by remember(appPrefs.printHeaderName) {
        mutableStateOf(appPrefs.printHeaderName)
    }
    var savedNote by remember { mutableStateOf("") }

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
                    text = "Cetak",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Nama kop ini muncul di hasil cetak rekap transfer " +
                        "dan rekap foto anggota, di semua tema cetak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(80)
                    savedNote = ""
                },
                label = { Text("Nama kop cetak") },
                placeholder = { Text(DEFAULT_PRINT_HEADER_NAME) },
                supportingText = {
                    Text(
                        "Tulis nama resmi koperasi atau unit kalian. " +
                            "Kalau dikosongkan, kembali ke $DEFAULT_PRINT_HEADER_NAME."
                    )
                },
                singleLine = false,
                minLines = 1,
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("print_header_name_field")
            )
            Button(
                onClick = {
                    val saved = AppPrefsStore.update(context) {
                        it.copy(printHeaderName = name)
                    }
                    name = saved.printHeaderName
                    savedNote = "Tersimpan. Kop cetak sekarang: ${saved.printHeaderName}"
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("print_header_name_save")
            ) {
                Text("Simpan Nama Kop")
            }
            if (savedNote.isNotBlank()) {
                Text(
                    text = savedNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
