package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MemberReportStore
import com.example.data.location.LocationHelper
import com.example.data.model.LocalAccount
import com.example.data.model.Member
import com.example.data.model.MemberReport
import com.example.data.model.Rembug
import com.example.data.model.formatDateTime
import com.example.data.prefs.AppPrefsStore
import com.example.ui.components.Card3D
import com.example.ui.util.WatermarkRenderer
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Report Anggota: ambil foto, lalu aplikasi otomatis menyisipkan watermark
 * (logo, jam, koordinat, alamat, rembug, nama) dan menyimpan hasilnya.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MemberReportScreen(
    rembugList: List<Rembug>,
    members: List<Member>,
    activeAccount: LocalAccount,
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

    // Data form
    var rembugName by rememberSaveable { mutableStateOf("") }
    var village by rememberSaveable { mutableStateOf("") }
    var memberName by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    // Lokasi otomatis
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var address by remember { mutableStateOf("") }
    var isLoadingLocation by remember { mutableStateOf(false) }
    var showRembugPicker by remember { mutableStateOf(false) }
    var locationRequestTick by remember { mutableStateOf(0) }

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
        if (result.values.any { it }) {
            locationRequestTick += 1
        }
    }

    LaunchedEffect(locationRequestTick) {
        if (locationRequestTick > 0) refreshLocation()
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            pendingPhotoPath = pendingCameraFile?.absolutePath.orEmpty()
            if (pendingPhotoPath.isNotBlank()) {
                showForm = true
            }
        }
    }

    Surface(
        color = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tombol ambil foto
            Card3D(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(22.dp),
                elevation = 8.dp,
                lipDepth = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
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
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .testTag("report_take_photo"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ambil Foto Report",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Watermark otomatis: jam, koordinat, alamat, rembug & nama",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            if (reports.isEmpty()) {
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "Belum ada report",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Tap tombol di atas untuk mengambil foto anggota lengkap dengan watermark.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp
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
                        ReportRow(
                            report = report,
                            onClick = { previewReport = report }
                        )
                    }
                }
            }
        }
    }

    // --- Sheet form report ---
    if (showForm) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val filteredMembers = remember(members, rembugName) {
            if (rembugName.isBlank()) members
            else members.filter { it.rembugName.equals(rembugName, ignoreCase = true) }
        }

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
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Report Anggota",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Lokasi dan waktu terisi otomatis dari HP. Lengkapi rembug dan nama anggota.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Preview foto
                if (pendingPhotoPath.isNotBlank()) {
                    AsyncImage(
                        model = File(pendingPhotoPath),
                        contentDescription = "Foto report",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                // Rembug
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("1", "Rembug")
                    ReportField(
                        icon = Icons.Filled.Groups,
                        value = rembugName,
                        placeholder = "Pilih rembug",
                        onClick = { showRembugPicker = true },
                        modifier = Modifier.testTag("report_field_rembug")
                    )
                }

                // Nama anggota
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("2", "Nama Anggota")
                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it },
                        label = { Text("Nama anggota") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_field_member")
                    )
                    if (filteredMembers.isNotEmpty()) {
                        Text(
                            text = "Pilih cepat:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            filteredMembers.take(6).forEach { member ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { memberName = member.fullName }
                                ) {
                                    Text(
                                        text = "${member.fullName}  •  ${member.memberCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Lokasi otomatis
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("3", "Lokasi & Waktu (otomatis)")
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
                                text = address.ifBlank {
                                    "Alamat muncul otomatis bila GPS & internet aktif."
                                },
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

                // Catatan
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportStepLabel("4", "Catatan (opsional)")
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan kunjungan") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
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
                                isSaving = false
                                if (saved != null) {
                                    MemberReportStore.add(context, saved)
                                    showForm = false
                                    pendingPhotoPath = ""
                                    rembugName = ""
                                    village = ""
                                    memberName = ""
                                    note = ""
                                    latitude = null
                                    longitude = null
                                    address = ""
                                }
                            }
                        },
                        enabled = memberName.isNotBlank() && !isSaving,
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

        if (showRembugPicker) {
            AlertDialog(
                onDismissRequest = { showRembugPicker = false },
                title = { Text("Pilih Rembug") },
                confirmButton = {
                    TextButton(onClick = { showRembugPicker = false }) { Text("Tutup") }
                },
                text = {
                    LazyColumn(modifier = Modifier.height(320.dp)) {
                        items(rembugList, key = { it.id }) { rembug ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        rembugName = rembug.name
                                        village = rembug.village
                                        showRembugPicker = false
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(rembug.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Desa ${rembug.village}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            )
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
                    IconButton(onClick = {
                        shareReport(context, report)
                    }) {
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
                            .height(320.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    ReportDetailLine("Rembug", report.rembugName.ifBlank { "-" })
                    ReportDetailLine("Desa", report.village.ifBlank { "-" })
                    ReportDetailLine("Waktu", formatDateTime(report.capturedAtMillis))
                    ReportDetailLine("Koordinat", report.coordinateText())
                    if (report.address.isNotBlank()) {
                        ReportDetailLine("Alamat", report.address)
                    }
                    if (report.note.isNotBlank()) {
                        ReportDetailLine("Catatan", report.note)
                    }
                    ReportDetailLine("Petugas", report.createdBy.ifBlank { "-" })
                }
            }
        )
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
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ReportStepLabel(number: String, title: String) {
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
private fun ReportDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
            style = MaterialTheme.typography.bodySmall
        )
    }
}

private fun createReportCaptureFile(context: Context): File {
    val dir = File(context.cacheDir, "report_capture").apply { mkdirs() }
    return File(dir, "capture_${System.currentTimeMillis()}.jpg")
}

private fun shareReport(context: Context, report: MemberReport) {
    runCatching {
        val file = File(report.photoPath)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "Report ${report.memberName} • ${report.rembugName}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan report"))
    }
}
