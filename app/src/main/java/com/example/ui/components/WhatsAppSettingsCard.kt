package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.AppPrefsStore
import com.example.data.prefs.WhatsAppAppOption
import com.example.data.prefs.WhatsAppTemplateDefaults
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.LocalAppAccents
import com.example.ui.theme.WhatsAppBubbleDark
import com.example.ui.theme.WhatsAppBubbleLight
import com.example.ui.theme.WhatsAppGreen

@Composable
fun WhatsAppSettingsCard(
    activeUserName: String,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()
    val accents = LocalAppAccents.current

    var templateText by rememberSaveable { mutableStateOf(appPrefs.waTemplate) }
    var countryCode by rememberSaveable { mutableStateOf(appPrefs.waCountryCode) }
    var teamName by rememberSaveable { mutableStateOf(appPrefs.waTeamName) }
    var testPhone by rememberSaveable { mutableStateOf(appPrefs.waTestPhone) }
    LaunchedEffect(appPrefs.waTestPhone) {
        if (appPrefs.waTestPhone.isNotBlank() && testPhone.isBlank()) {
            testPhone = appPrefs.waTestPhone
        }
    }

    LaunchedEffect(appPrefs.waTemplate) {
        if (templateText != appPrefs.waTemplate && templateText.isBlank()) {
            templateText = appPrefs.waTemplate
        }
    }

    val previewMessage = remember(templateText, teamName, activeUserName) {
        ReminderScheduler.formatWhatsAppPreview(
            template = templateText.ifBlank { WhatsAppTemplateDefaults.DEFAULT_TEMPLATE },
            petugasName = teamName.ifBlank { activeUserName.ifBlank { "Petugas" } }
        )
    }

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        borderColor = WhatsAppGreen.copy(alpha = 0.35f),
        elevation = 10.dp,
        lipDepth = 3.5.dp,
        shadowTint = WhatsAppGreen.copy(alpha = 0.22f),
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
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(WhatsAppGreen.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = "Pengaturan chat WhatsApp",
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengaturan Chat WhatsApp",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Format pesan otomatis saat tombol WA diklik",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Aplikasi WA tujuan
            Text(
                text = "Aplikasi WhatsApp Tujuan",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WhatsAppAppOption.entries.forEach { option ->
                    FilterChip(
                        selected = appPrefs.waAppOption == option,
                        onClick = { AppPrefsStore.update(context) { it.copy(waAppOption = option) } },
                        label = { Text(option.label, maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wa_app_${option.name.lowercase()}")
                    )
                }
            }

            // Kode negara & nama tim
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = countryCode,
                    onValueChange = { countryCode = it.filter(Char::isDigit).take(4) },
                    label = { Text("Kode Negara") },
                    prefix = { Text("+") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.38f)
                )
                OutlinedTextField(
                    value = teamName,
                    onValueChange = { teamName = it },
                    label = { Text("Nama Tim / Petugas") },
                    singleLine = true,
                    modifier = Modifier.weight(0.62f)
                )
            }

            // Template Editor
            OutlinedTextField(
                value = templateText,
                onValueChange = { templateText = it },
                label = { Text("Template Pesan Chat WA") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wa_template_input")
            )

            // Placeholder helper chips
            Text(
                text = "Ketuk untuk menyisipkan otomatis:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WhatsAppTemplateDefaults.PLACEHOLDERS.forEach { (token, desc) ->
                    SuggestionChip(
                        onClick = {
                            templateText = if (templateText.endsWith(" ") || templateText.isEmpty()) {
                                templateText + token
                            } else {
                                "$templateText $token"
                            }
                        },
                        label = { Text(desc, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Live WA Bubble Preview
            Surface(
                color = if (accents.isDark) WhatsAppBubbleDark else WhatsAppBubbleLight,
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 4.dp,
                    bottomEnd = 16.dp,
                    bottomStart = 16.dp
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Pratinjau Pesan WA",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (accents.isDark) Color(0xFF86EFAC) else Color(0xFF14532D)
                    )
                    Text(
                        text = previewMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (accents.isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF1F2937)
                    )
                }
            }

            // Save & Reset buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        templateText = WhatsAppTemplateDefaults.DEFAULT_TEMPLATE
                        countryCode = "62"
                        teamName = "Kramat Inget"
                        AppPrefsStore.update(context) {
                            it.copy(
                                waTemplate = WhatsAppTemplateDefaults.DEFAULT_TEMPLATE,
                                waCountryCode = "62",
                                waTeamName = "Kramat Inget"
                            )
                        }
                        onFeedback("Template chat WA dikembalikan ke bawaan.")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.4f)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(
                    onClick = {
                        AppPrefsStore.update(context) {
                            it.copy(
                                waTemplate = templateText,
                                waCountryCode = countryCode,
                                waTeamName = teamName,
                                waTestPhone = testPhone
                            )
                        }
                        onFeedback("Pengaturan chat WhatsApp disimpan.")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("save_wa_settings_button")
                ) {
                    Text("Simpan Template WA")
                }
            }

            // Test WA phone
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = testPhone,
                    onValueChange = { testPhone = it.filter { ch -> ch.isDigit() || ch == '+' } },
                    label = { Text("No. HP Tes WA") },
                    placeholder = { Text("0812xxxx") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    trailingIcon = {
                        ContactPickerIconButton(
                            testTag = "wa_test_pick_contact_button",
                            onContactPicked = { picked ->
                                testPhone = picked.phone
                                AppPrefsStore.update(context) { it.copy(waTestPhone = picked.phone) }
                            }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        AppPrefsStore.update(context) {
                            it.copy(
                                waTemplate = templateText,
                                waCountryCode = countryCode,
                                waTeamName = teamName,
                                waTestPhone = testPhone
                            )
                        }
                        val ok = ReminderScheduler.openWhatsAppDirect(
                            context = context,
                            phone = testPhone,
                            message = previewMessage
                        )
                        if (!ok) {
                            onFeedback("Masukkan nomor HP valid atau pastikan WhatsApp terpasang.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("test_open_wa_button")
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tes WA")
                }
            }
        }
    }
}
