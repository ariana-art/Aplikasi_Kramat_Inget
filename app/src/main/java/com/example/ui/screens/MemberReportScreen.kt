package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.example.ui.theme.glassSheetContainerColor
import com.example.ui.theme.glassSheetScrimColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.MemberReportStore
import com.example.data.location.LocationHelper
import com.example.data.model.BillPurpose
import com.example.data.model.LocalAccount
import com.example.data.model.Member
import com.example.data.model.MemberReport
import com.example.data.model.Rembug
import com.example.data.model.formatDateTime
import com.example.data.model.formatShortDate
import com.example.data.model.startOfDayMillis
import com.example.data.prefs.AppPrefsStore
import com.example.data.spreadsheet.GoogleSheetsOnlineSync
import com.example.data.spreadsheet.RemoteMemberReport
import com.example.ui.components.Card3D
import com.example.ui.util.WatermarkRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.UUID

/** Target dialog pemilihan data pada form report. */
private enum class ReportPicker { DESA, REMBUG, ANGGOTA }

/**
 * Report Anggota: foto + watermark otomatis, data desa/rembug/anggota,
 * keterangan, dan opsional janji yang langsung menjadi jadwal tagihan.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MemberReportScreen(
    rembugList: List<Rembug>,
    members: List<Member>,
    activeAccount: LocalAccount,
    appsScriptUrl: String,
    onSaveBill: (
        memberId: String,
        memberCode: String,
        memberName: String,
        memberPhone: String,
        village: String,
        rembugName: String,
        dueDateMillis: Long,
        notes: String,
        purpose: BillPurpose
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { MemberReportStore.ensureLoaded(context) }
    val reports by MemberReportStore.items.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val prefs by AppPrefsStore.state.collectAsStateWithLifecycle()

    var pendingPhotoPath by rememberSaveable { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var previewReport by remember { mutableStateOf<MemberReport?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pickerTarget by remember { mutableStateOf<ReportPicker?>(null) }

    // Data form
    var village by rememberSaveable { mutableStateOf("") }
    var rembugName by rememberSaveable { mutableStateOf("") }
    var rembugId by rememberSaveable { mutableStateOf("") }
    var memberName by rememberSaveable { mutableStateOf("") }
    var memberCode by rememberSaveable { mutableStateOf("") }
    var memberPhone by rememberSaveable { mutableStateOf("") }
    var memberId by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var uploadNow by rememberSaveable { mutableStateOf(true) }

    // Janji → jadwal tagihan
    var promiseEnabled by rememberSaveable { mutableStateOf(false) }
    var promisePurposeName by rememberSaveable { mutableStateOf(BillPurpose.TAGIHAN.name) }
    var promiseDateMillis by rememberSaveable {
        mutableStateOf(startOfDayMillis(System.currentTimeMillis()) + 24 * 60 * 60 * 1000L)
    }
    var showPromiseDatePicker by remember { mutableStateOf(false) }

    // Lokasi otomatis
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var address by remember { mutableStateOf("") }
    var isLoadingLocation by remember { mutableStateOf(false) }
    var locationRequestTick by remember { mutableStateOf(0) }

    // ---- Report dari spreadsheet (semua petugas) ----
    var remoteReports by remember { mutableStateOf<List<RemoteMemberReport>>(emptyList()) }
    var remoteLoading by remember { mutableStateOf(false) }
    var remoteError by remember { mutableStateOf<String?>(null) }
    var remoteLoadedOnce by remember { mutableStateOf(false) }

    val loadRemoteReports: () -> Unit = {
        if (!remoteLoading) {
            remoteLoading = true
            remoteError = null
            scope.launch {
                GoogleSheetsOnlineSync.pullMemberReports(appsScriptUrl)
                    .onSuccess { remoteReports = it }
                    .onFailure { remoteError = it.message ?: "Gagal memuat report petugas lain." }
                remoteLoading = false
                remoteLoadedOnce = true
            }
        }
    }

    LaunchedEffect(Unit) { loadRemoteReports() }

    val otherPetugasReports = remember(remoteReports, reports) {
        remoteReports.filterNot { remote -> reports.any { it.id == remote.id } }
    }

    suspend fun refreshLocation() {
        if (!LocationHelper.hasPermission(context)) return
        isLoadingLocation = true
        val location = LocationHelper.currentLocation(context)
        if (location != null) {
            latitude = location.latitude
            longitude = location.longitude
            address = LocationHelper.reverseGeocode(context, location.latitude, location.longitude)
        }
        isLoadingLocation = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) locationRequestTick += 1
    }

    LaunchedEffect(locationRequestTick) {
        if (locationRequestTick > 0) refreshLocation()
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            pendingPhotoPath = pendingCameraFile?.absolutePath.orEmpty()
            if (pendingPhotoPath.isNotBlank()) showForm = true
        }
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val copied = copyIntoCapture(context, uri)
            if (copied != null) {
                pendingPhotoPath = copied.absolutePath
                showForm = true
            }
        }
    }

    fun launchCamera() {
        if (!LocationHelper.hasPermission(context)) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
        val file = createReportCaptureFile(context)
        pendingCameraFile = file
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        takePicture.launch(uri)
    }

    val villages = remember(rembugList) {
        rembugList.map { it.village.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val rembugOptions = remember(rembugList, village) {
        if (village.isBlank()) rembugList
        else rembugList.filter { it.village.trim().equals(village, true) }
    }
    val memberOptions = remember(members, rembugId, rembugName) {
        members.filter { member ->
            (rembugId.isNotBlank() && member.rembugId == rembugId) ||
                (rembugId.isBlank() && rembugName.isNotBlank() &&
                    member.rembugName.equals(rembugName, ignoreCase = true))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (reports.isEmpty() && otherPetugasReports.isEmpty() && remoteError == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "Belum ada report",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Tap tombol kamera di kanan bawah untuk memotret anggota. " +
                            "Watermark lokasi & waktu terisi otomatis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "${reports.size} report tersimpan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(reports, key = { it.id }) { report ->
                    ReportRow(report = report, onClick = { previewReport = report })
                }

                // ---- Report dari spreadsheet (semua petugas) ----
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Report petugas lain",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = when {
                                    remoteLoading -> "Memuat dari spreadsheet..."
                                    remoteError != null -> remoteError!!
                                    remoteLoadedOnce && otherPetugasReports.isEmpty() ->
                                        "Belum ada report dari petugas lain."
                                    else -> "${otherPetugasReports.size} data dari spreadsheet"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (remoteError != null) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (remoteLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            TextButton(onClick = loadRemoteReports) { Text("Muat ulang") }
                        }
                    }
                }

                items(otherPetugasReports, key = { "remote_" + it.id }) { remote ->
                    RemoteReportRow(
                        remote = remote,
                        onOpenPhoto = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(remote.fotoUrl))
                                )
                            }
                        }
                    )
                }
            }
        }

        // Tombol bubble: ambil foto
        ExtendedFloatingActionButton(
            onClick = { launchCamera() },
            icon = { Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null) },
            text = { Text("Ambil Foto") },
            shape = RoundedCornerShape(22.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("report_take_photo")
        )
    }

    // --- Sheet form report ---
    if (showForm) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val filteredMembers = remember(memberOptions, rembugName) { memberOptions }

        LaunchedEffect(showForm) {
            if (!LocationHelper.hasPermission(context)) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } else {
                refreshLocation()
            }
        }

        ModalBottomSheet(
            onDismissRequest = {
                showForm = false
                pendingPhotoPath = ""
            },
            sheetState = sheetState,
            containerColor = glassSheetContainerColor(),
            scrimColor = glassSheetScrimColor()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Report Anggota",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Lokasi & waktu terisi otomatis dari HP. Kolom bertanda * wajib diisi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Foto
                if (pendingPhotoPath.isNotBlank()) {
                    AsyncImage(
                        model = File(pendingPhotoPath),
                        contentDescription = "Foto report",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { launchCamera() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Ambil Ulang")
                        }
                        OutlinedButton(
                            onClick = { pickImage.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Galeri")
                        }
                    }
                }

                // 1. Desa
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("1", "Desa", required = true)
                    ReportField(
                        icon = Icons.Filled.Place,
                        value = village,
                        placeholder = "Pilih desa",
                        onClick = { pickerTarget = ReportPicker.DESA },
                        modifier = Modifier.testTag("report_field_desa")
                    )
                }

                // 2. Rembug
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("2", "Rembug", required = true)
                    ReportField(
                        icon = Icons.Filled.Groups,
                        value = rembugName,
                        placeholder = if (village.isBlank()) {
                            "Pilih desa dulu (atau pilih langsung)"
                        } else {
                            "Pilih rembug (${rembugOptions.size} di Desa $village)"
                        },
                        onClick = { pickerTarget = ReportPicker.REMBUG },
                        modifier = Modifier.testTag("report_field_rembug")
                    )
                }

                // 3. Anggota
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("3", "Anggota", required = true)
                    ReportField(
                        icon = Icons.Filled.Person,
                        value = if (memberName.isBlank()) "" else {
                            if (memberCode.isBlank()) memberName else "$memberName • $memberCode"
                        },
                        placeholder = if (rembugName.isBlank()) {
                            "Pilih rembug terlebih dahulu"
                        } else {
                            "Pilih anggota (${filteredMembers.size} tersedia)"
                        },
                        onClick = {
                            if (rembugName.isNotBlank()) pickerTarget = ReportPicker.ANGGOTA
                        },
                        modifier = Modifier.testTag("report_field_anggota")
                    )
                }

                // 4. Keterangan
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("4", "Keterangan")
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Keterangan kunjungan (opsional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 5. Janji → jadwal tagihan
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportStepLabel("5", "Janji (opsional)")
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ada janji dengan anggota",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Text(
                                        text = "Janji otomatis dibuat sebagai jadwal tagihan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = promiseEnabled,
                                    onCheckedChange = { promiseEnabled = it },
                                    modifier = Modifier.testTag("report_promise_switch")
                                )
                            }

                            if (promiseEnabled) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(BillPurpose.TAGIHAN, BillPurpose.KUNJUNGAN).forEach { purpose ->
                                        val selected = promisePurposeName == purpose.name
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { promisePurposeName = purpose.name }
                                        ) {
                                            Text(
                                                text = if (purpose == BillPurpose.TAGIHAN) "Tagihan" else "Kunjungan",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showPromiseDatePicker = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("report_promise_date")
                                ) {
                                    Icon(
                                        Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Tanggal janji: ${formatShortDate(promiseDateMillis)}")
                                }
                            }
                        }
                    }
                }

                // 6. Lokasi otomatis
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("6", "Lokasi & Waktu (otomatis)")
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        isLoadingLocation -> "Mendeteksi lokasi..."
                                        latitude != null && longitude != null ->
                                            String.format(java.util.Locale.US, "%.6f, %.6f", latitude, longitude)
                                        else -> "Lokasi belum tersedia"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.weight(1f)
                                )
                                if (isLoadingLocation) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    TextButton(onClick = {
                                        if (LocationHelper.hasPermission(context)) {
                                            scope.launch { refreshLocation() }
                                        } else {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    }) { Text("Perbarui") }
                                }
                            }
                            Text(
                                text = address.ifBlank { "Alamat muncul otomatis bila GPS & internet aktif." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Waktu: ${formatDateTime(System.currentTimeMillis())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Kirim ke Drive
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kirim foto ke Google Drive",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Masuk folder yang sama dengan Bukti Transfer",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uploadNow,
                        onCheckedChange = { uploadNow = it },
                        modifier = Modifier.testTag("report_upload_switch")
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showForm = false
                            pendingPhotoPath = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Batal") }
                    Button(
                        onClick = {
                            if (isSaving) return@Button
                            isSaving = true
                            val photoPath = pendingPhotoPath
                            val promiseDate = if (promiseEnabled) promiseDateMillis else 0L
                            val promisePurpose = runCatching {
                                BillPurpose.valueOf(promisePurposeName)
                            }.getOrDefault(BillPurpose.TAGIHAN)
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    val source = WatermarkRenderer.loadBitmap(photoPath)
                                    if (source == null) {
                                        null
                                    } else {
                                        val cfg = WatermarkRenderer.Config(
                                            showLogo = prefs.wmShowLogo,
                                            logoPath = prefs.wmLogoPath,
                                            showClock = prefs.wmShowClock,
                                            clockFormat = prefs.wmClockFormat,
                                            showCoordinates = prefs.wmShowCoordinates,
                                            showAddress = prefs.wmShowAddress,
                                            showRembug = prefs.wmShowRembug,
                                            showFooter = prefs.wmShowFooter,
                                            footerText = prefs.wmFooterText
                                        )
                                        val info = WatermarkRenderer.Info(
                                            memberName = memberName,
                                            rembugName = rembugName,
                                            village = village,
                                            address = address,
                                            latitude = latitude,
                                            longitude = longitude,
                                            capturedAtMillis = System.currentTimeMillis()
                                        )
                                        val id = "rp_" + UUID.randomUUID().toString().take(10)
                                        val watermarked = WatermarkRenderer.render(source, cfg, info)
                                        val file = WatermarkRenderer.save(context, watermarked, id)
                                        MemberReport(
                                            id = id,
                                            memberName = memberName.trim(),
                                            memberCode = memberCode.trim(),
                                            rembugName = rembugName.trim(),
                                            village = village.trim(),
                                            photoPath = file.absolutePath,
                                            latitude = latitude,
                                            longitude = longitude,
                                            address = address,
                                            capturedAtMillis = System.currentTimeMillis(),
                                            note = note.trim(),
                                            createdBy = activeAccount.displayName
                                        )
                                    }
                                }

                                if (saved == null) {
                                    isSaving = false
                                    onMessage("Gagal memproses foto. Coba ambil ulang.")
                                    return@launch
                                }

                                MemberReportStore.add(context, saved)

                                if (promiseDate > 0L) {
                                    onSaveBill(
                                        memberId,
                                        memberCode.trim(),
                                        memberName.trim(),
                                        memberPhone,
                                        village.trim(),
                                        rembugName.trim(),
                                        promiseDate,
                                        note.trim(),
                                        promisePurpose
                                    )
                                }

                                if (uploadNow) {
                                    val base64 = withContext(Dispatchers.IO) {
                                        encodeFileBase64(File(saved.photoPath))
                                    }
                                    if (base64.isNullOrBlank()) {
                                        onMessage("Report tersimpan di HP. Foto gagal dibaca untuk upload.")
                                    } else {
                                        GoogleSheetsOnlineSync
                                            .uploadMemberReport(appsScriptUrl, saved, base64)
                                            .onSuccess { url ->
                                                MemberReportStore.markUploaded(
                                                    context,
                                                    saved.id,
                                                    url,
                                                    System.currentTimeMillis()
                                                )
                                                onMessage("Report tersimpan & foto terkirim ke Google Drive.")
                                            }
                                            .onFailure { error ->
                                                onMessage(
                                                    "Report tersimpan di HP, upload gagal: " +
                                                        (error.message ?: "tidak diketahui")
                                                )
                                            }
                                    }
                                } else {
                                    onMessage("Report tersimpan di HP.")
                                }

                                isSaving = false
                                showForm = false
                                pendingPhotoPath = ""
                                village = ""
                                rembugName = ""
                                rembugId = ""
                                memberName = ""
                                memberCode = ""
                                memberPhone = ""
                                memberId = ""
                                note = ""
                                promiseEnabled = false
                                latitude = null
                                longitude = null
                                address = ""
                            }
                        },
                        enabled = village.isNotBlank() &&
                            rembugName.isNotBlank() &&
                            memberName.isNotBlank() &&
                            pendingPhotoPath.isNotBlank() &&
                            !isSaving,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("report_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Simpan Report")
                        }
                    }
                }
            }
        }

        // Picker desa / rembug / anggota
        pickerTarget?.let { target ->
            val (title, options) = when (target) {
                ReportPicker.DESA -> "Pilih Desa" to villages
                ReportPicker.REMBUG -> "Pilih Rembug" to rembugOptions.map { it.name }
                ReportPicker.ANGGOTA -> "Pilih Anggota" to filteredMembers.map { it.fullName }
            }
            AlertDialog(
                onDismissRequest = { pickerTarget = null },
                title = { Text(title) },
                confirmButton = {
                    TextButton(onClick = { pickerTarget = null }) { Text("Tutup") }
                },
                text = {
                    if (options.isEmpty()) {
                        Text(
                            text = "Belum ada pilihan. Pilih desa/rembug lain atau tambahkan data dulu.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(320.dp)) {
                            items(options) { option ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            when (target) {
                                                ReportPicker.DESA -> {
                                                    village = option
                                                    rembugName = ""
                                                    rembugId = ""
                                                    memberName = ""
                                                    memberCode = ""
                                                    memberPhone = ""
                                                    memberId = ""
                                                }
                                                ReportPicker.REMBUG -> {
                                                    val rembug = rembugOptions.firstOrNull { it.name == option }
                                                    rembugName = option
                                                    rembugId = rembug?.id.orEmpty()
                                                    if (village.isBlank()) village = rembug?.village.orEmpty()
                                                    memberName = ""
                                                    memberCode = ""
                                                    memberPhone = ""
                                                    memberId = ""
                                                }
                                                ReportPicker.ANGGOTA -> {
                                                    val member = filteredMembers.firstOrNull { it.fullName == option }
                                                    memberName = option
                                                    memberId = member?.id.orEmpty()
                                                    memberCode = member?.memberCode.orEmpty()
                                                    memberPhone = member?.phone.orEmpty()
                                                    if (rembugName.isBlank()) rembugName = member?.rembugName.orEmpty()
                                                    if (village.isBlank()) village = member?.village.orEmpty()
                                                }
                                            }
                                            pickerTarget = null
                                        }
                                        .padding(vertical = 10.dp)
                                ) {
                                    Text(option.ifBlank { "-" }, style = MaterialTheme.typography.bodyMedium)
                                    if (target == ReportPicker.REMBUG) {
                                        val rembug = rembugOptions.firstOrNull { it.name == option }
                                        if (rembug != null) {
                                            Text(
                                                text = "Desa ${rembug.village}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }

        if (showPromiseDatePicker) {
            val state = rememberDatePickerState(initialSelectedDateMillis = promiseDateMillis)
            DatePickerDialog(
                onDismissRequest = { showPromiseDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { promiseDateMillis = utcPickerToLocalDay(it) }
                        showPromiseDatePicker = false
                    }) { Text("Pilih") }
                }
            ) { DatePicker(state = state) }
        }
    }

    // --- Preview report ---
    previewReport?.let { report ->
        AlertDialog(
            onDismissRequest = { previewReport = null },
            title = { Text(report.memberName.ifBlank { "Report Anggota" }) },
            confirmButton = {
                TextButton(onClick = { previewReport = null }) { Text("Tutup") }
            },
            dismissButton = {
                Row {
                    IconButton(onClick = { shareReport(context, report) }) {
                        Icon(Icons.Filled.Share, contentDescription = "Bagikan")
                    }
                    IconButton(onClick = {
                        runCatching { File(report.photoPath).delete() }
                        MemberReportStore.delete(context, report.id)
                        previewReport = null
                    }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Hapus",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsyncImage(
                        model = File(report.photoPath),
                        contentDescription = "Report ${report.memberName}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    ReportDetailLine("Rembug", report.rembugName.ifBlank { "-" })
                    ReportDetailLine("Desa", report.village.ifBlank { "-" })
                    ReportDetailLine("Kode", report.memberCode.ifBlank { "-" })
                    ReportDetailLine("Waktu", formatDateTime(report.capturedAtMillis))
                    val mapsUrl = report.mapsUrl()
                    ReportDetailLine(
                        label = "Koordinat",
                        value = report.coordinateText(),
                        linkUrl = mapsUrl
                    )
                    if (report.address.isNotBlank()) {
                        ReportDetailLine(
                            label = "Alamat",
                            value = report.address,
                            linkUrl = mapsUrl
                        )
                    }
                    if (mapsUrl != null) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(mapsUrl)))
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buka di Google Maps")
                        }
                    }
                    if (report.note.isNotBlank()) ReportDetailLine("Keterangan", report.note)
                    ReportDetailLine("Petugas", report.createdBy.ifBlank { "-" })
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (report.photoUrl.isNotBlank()) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (report.photoUrl.isNotBlank()) Icons.Filled.CloudDone
                                else Icons.Filled.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (report.photoUrl.isNotBlank()) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = if (report.photoUrl.isNotBlank()) {
                                    "Tersimpan di Google Drive"
                                } else {
                                    "Belum terkirim ke Google Drive"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (report.photoUrl.isNotBlank()) {
                                TextButton(onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(report.photoUrl))
                                        )
                                    }
                                }) { Text("Buka") }
                            } else {
                                TextButton(onClick = {
                                    scope.launch {
                                        val base64 = withContext(Dispatchers.IO) {
                                            encodeFileBase64(File(report.photoPath))
                                        }
                                        if (base64.isNullOrBlank()) {
                                            onMessage("Foto tidak bisa dibaca.")
                                            return@launch
                                        }
                                        GoogleSheetsOnlineSync
                                            .uploadMemberReport(appsScriptUrl, report, base64)
                                            .onSuccess { url ->
                                                MemberReportStore.markUploaded(
                                                    context,
                                                    report.id,
                                                    url,
                                                    System.currentTimeMillis()
                                                )
                                                previewReport = report.copy(
                                                    photoUrl = url,
                                                    uploadedAtMillis = System.currentTimeMillis()
                                                )
                                                onMessage("Foto terkirim ke Google Drive.")
                                            }
                                            .onFailure {
                                                onMessage("Upload gagal: ${it.message ?: "tidak diketahui"}")
                                            }
                                    }
                                }) { Text("Unggah") }
                            }
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun RemoteReportRow(
    remote: RemoteMemberReport,
    onOpenPhoto: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenPhoto() }
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AsyncImage(
                model = remote.fotoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = remote.anggota.ifBlank { "Tanpa nama" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        remote.rembug.takeIf { it.isNotBlank() },
                        remote.desa.takeIf { it.isNotBlank() }?.let { "Desa $it" }
                    ).joinToString(" • ").ifBlank { "-" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        remote.waktu.takeIf { it.isNotBlank() },
                        "Petugas: " + remote.petugas.ifBlank { "-" }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (remote.keterangan.isNotBlank()) {
                    Text(
                        text = remote.keterangan,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ReportRow(report: MemberReport, onClick: () -> Unit) {
    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        elevation = 6.dp,
        lipDepth = 2.5.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = File(report.photoPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.memberName.ifBlank { "Tanpa nama" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        report.rembugName.takeIf { it.isNotBlank() },
                        report.village.takeIf { it.isNotBlank() }?.let { "Desa $it" }
                    ).joinToString(" • ").ifBlank { "-" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatDateTime(report.capturedAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (report.photoUrl.isNotBlank()) Icons.Filled.CloudDone
                else Icons.Filled.LocationOn,
                contentDescription = null,
                tint = if (report.photoUrl.isNotBlank()) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                },
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ReportStepLabel(number: String, title: String, required: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.size(22.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
        if (required) {
            Text(
                text = "*",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun ReportField(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filled = value.isNotBlank()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (filled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (filled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = value.ifBlank { placeholder },
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (filled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ReportDetailLine(label: String, value: String, linkUrl: String? = null) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (linkUrl != null) {
                    Modifier.clickable {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, android.net.Uri.parse(linkUrl))
                            )
                        }
                    }
                } else {
                    Modifier
                }
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = if (linkUrl != null) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (linkUrl != null) TextDecoration.Underline else null,
            modifier = Modifier.weight(1f)
        )
        if (linkUrl != null) {
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = "Buka di Google Maps",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private fun createReportCaptureFile(context: Context): File {
    val dir = File(context.cacheDir, "report_capture").apply { mkdirs() }
    return File(dir, "capture_${System.currentTimeMillis()}.jpg")
}

private fun copyIntoCapture(context: Context, uri: android.net.Uri): File? = runCatching {
    val target = createReportCaptureFile(context)
    context.contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    }
    target
}.getOrNull()

private fun encodeFileBase64(file: File): String? = runCatching {
    if (!file.exists()) return null
    Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
}.getOrNull()

private fun utcPickerToLocalDay(utcMillis: Long): Long {
    val calendar = Calendar.getInstance()
    calendar.timeInMillis = utcMillis
    // DatePicker mengembalikan tengah malam UTC; geser ke zona waktu lokal.
    val offset = calendar.get(Calendar.ZONE_OFFSET) + calendar.get(Calendar.DST_OFFSET)
    return startOfDayMillis(utcMillis + offset)
}

private fun shareReport(context: Context, report: MemberReport) {
    runCatching {
        val text = report.shareText()
        val subject = "Report ${report.memberName.ifBlank { "Anggota" }}"
        // Foto di photoPath adalah hasil render watermark, jadi ikut terkirim
        // bersama teks lengkap + link Google Maps.
        val file = File(report.photoPath)
        val intent = if (file.exists() && file.length() > 0L) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                clipData = android.content.ClipData.newRawUri("report", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            // Foto hilang: tetap bagikan teks + link supaya info tidak kosong.
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan report"))
    }
}
