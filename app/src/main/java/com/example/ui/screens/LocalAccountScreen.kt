package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountRole
import com.example.data.model.LocalAccount
import com.example.data.model.Rembug
import com.example.ui.components.Card3D
import com.example.ui.components.ErrorBanner
import com.example.ui.components.IconOrb3D
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.Pill3D
import com.example.ui.components.QuickThemePickerDialog
import com.example.ui.components.raisedTile3D

@Composable
fun LocalAccountScreen(
    accounts: List<LocalAccount>,
    rembugList: List<Rembug>,
    isBusy: Boolean,
    isSeeding: Boolean,
    onCreateAccount: (
        displayName: String,
        username: String,
        role: AccountRole,
        pin: String,
        rembugFilter: String,
        onError: (String) -> Unit
    ) -> Unit,
    onLoginAccount: (
        account: LocalAccount,
        pin: String,
        onError: (String) -> Unit
    ) -> Unit,
    onAdminLogin: (
        pin: String,
        onError: (String) -> Unit
    ) -> Unit
) {
    // Only display general (non-admin) accounts in the public list
    val generalAccounts = remember(accounts) {
        accounts.filter { it.role == AccountRole.UMUM }
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showAdminPinDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var pinPromptAccount by remember { mutableStateOf<LocalAccount?>(null) }
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { revealed = true }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn() + slideInVertically { -it / 5 }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Online Badge + Quick Theme Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(modifier = Modifier.width(48.dp))
                            Pill3D(
                                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                elevation = 4.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Online • Google Sheets Tim",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showThemeDialog = true },
                                modifier = Modifier.testTag("auth_theme_picker_button")
                            ) {
                                IconOrb3D(
                                    baseColor = MaterialTheme.colorScheme.secondaryContainer,
                                    size = 38.dp,
                                    elevation = 5.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = "Pilih Tema Warna",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        // Logo + Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconOrb3D(
                                baseColor = MaterialTheme.colorScheme.primary,
                                size = 48.dp,
                                shape = RoundedCornerShape(16.dp),
                                elevation = 8.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = "Ikon Aplikasi Kramat Inget",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.auth_title),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Card3D(
                            shape = RoundedCornerShape(24.dp),
                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            elevation = 12.dp,
                            lipDepth = 4.dp
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_auth_hero),
                                contentDescription = "Ilustrasi Aplikasi Kramat Inget Offline",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(155.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            )
                        }

                        Text(
                            text = stringResource(R.string.auth_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (isSeeding) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Menyiapkan data desa, rembug & anggota offline...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        // Existing Local General Accounts
                        if (generalAccounts.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Pilih Akun di HP Ini",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                generalAccounts.forEach { acc ->
                                    Card3D(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shape = RoundedCornerShape(20.dp),
                                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                        elevation = 8.dp,
                                        lipDepth = 3.dp,
                                        onClick = {
                                            if (acc.hasPin) pinPromptAccount = acc
                                            else onLoginAccount(acc, "") {}
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("local_account_${acc.username}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            InitialsAvatar(
                                                name = acc.displayName,
                                                accentColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = acc.displayName,
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                val scope = if (acc.rembugFilter.isNotBlank())
                                                    " • Rembug: ${com.example.data.model.formatRembugFilterLabel(acc.rembugFilter)}" else ""
                                                Text(
                                                    text = "Akun Petugas • Pengingat & Histori$scope",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (acc.hasPin) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = "Dilindungi PIN",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Primary Action: ONLY "Buat Akun" (no Create Admin button)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .raisedTile3D(
                                        shape = RoundedCornerShape(20.dp),
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        elevation = 12.dp,
                                        lipDepth = 4.dp
                                    )
                                    .clickable { showCreateDialog = true }
                                    .testTag("create_general_account_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonAdd,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Buat Akun",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Text(
                                            text = "Daftar akun lokal di memori HP untuk pengingat tagihan & kunjungan.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Subtle dedicated Admin PIN Login button
                            OutlinedButton(
                                onClick = { showAdminPinDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_pin_login_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Masuk Admin",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Masuk Admin (Khusus PIN)")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateLocalAccountDialog(
            rembugList = rembugList,
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, username, pin, rembugFilter, onError ->
                onCreateAccount(name, username, AccountRole.UMUM, pin, rembugFilter) { err ->
                    onError(err)
                }
            }
        )
    }

    if (showAdminPinDialog) {
        AdminPinDialog(
            isBusy = isBusy,
            onDismiss = { showAdminPinDialog = false },
            onSubmit = { pin, onError ->
                onAdminLogin(pin) { err -> onError(err) }
            }
        )
    }

    pinPromptAccount?.let { acc ->
        PinLoginDialog(
            account = acc,
            isBusy = isBusy,
            onDismiss = { pinPromptAccount = null },
            onSubmit = { pin, onError ->
                onLoginAccount(acc, pin) { err -> onError(err) }
            }
        )
    }

    if (showThemeDialog) {
        QuickThemePickerDialog(onDismiss = { showThemeDialog = false })
    }
}

@Composable
private fun CreateLocalAccountDialog(
    rembugList: List<Rembug>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, (String) -> Unit) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var rembugFilter by remember { mutableStateOf("") }
    var showRembugPicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Buat Akun Baru") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorMsg = null },
                    label = { Text("Nama Lengkap *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("account_name_input")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errorMsg = null },
                    label = { Text("Username (Opsional)") },
                    placeholder = { Text("cth: petugas_budi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(8); errorMsg = null },
                    label = { Text("PIN (Opsional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("account_pin_input")
                )
                if (rembugList.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showRembugPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Filter Rembug: ${com.example.data.model.formatRembugFilterLabel(rembugFilter)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!errorMsg.isNullOrBlank()) {
                    ErrorBanner(message = errorMsg!!)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (displayName.isBlank()) {
                        errorMsg = "Nama lengkap wajib diisi."
                    } else {
                        onSubmit(displayName, username, pin, rembugFilter) { err ->
                            errorMsg = err
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("confirm_create_account_button")
            ) { Text("Buat & Masuk") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )

    if (showRembugPicker) {
        MultiRembugPickerDialog(
            rembugList = rembugList,
            members = emptyList(),
            selectedRembugNames = com.example.data.model.parseRembugFilter(rembugFilter),
            onDismiss = { showRembugPicker = false },
            onConfirm = { pickedNames ->
                rembugFilter = com.example.data.model.encodeRembugFilter(pickedNames)
                showRembugPicker = false
            }
        )
    }
}

@Composable
private fun AdminPinDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, (String) -> Unit) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Masuk Khusus Admin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Masukkan PIN Admin untuk mengelola database desa, rembug, anggota, dan pengaturan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(8); errorMsg = null },
                    label = { Text("PIN Admin") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("admin_pin_input")
                )
                if (!errorMsg.isNullOrBlank()) {
                    ErrorBanner(message = errorMsg!!)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.isBlank()) errorMsg = "Masukkan PIN Admin."
                    else onSubmit(pin) { err -> errorMsg = err }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("confirm_admin_pin_button")
            ) { Text("Masuk Admin") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
private fun PinLoginDialog(
    account: LocalAccount,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, (String) -> Unit) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Masukkan PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Akun: ${account.displayName}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(8); errorMsg = null },
                    label = { Text("PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    ErrorBanner(message = errorMsg!!)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(pin) { err -> errorMsg = err } },
                enabled = !isBusy
            ) { Text("Masuk") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}
