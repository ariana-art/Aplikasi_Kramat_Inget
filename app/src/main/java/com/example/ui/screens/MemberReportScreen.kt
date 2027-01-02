package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import com.example.notifications.BackgroundSyncWorker
import com.example.notifications.PendingUploadSync
import com.example.data.spreadsheet.RemoteMemberReport
import com.example.ui.components.Card3D
import com.example.ui.components.RecapFilterChips
import com.example.ui.components.RecapPrintDialog
import com.example.ui.components.RecapSearchField
import com.example.ui.components.RecapSegmentedTabs
import com.example.ui.components.RecapStat
import com.example.ui.components.RecapSummaryCard
import com.example.ui.components.SyncStatusChip
import com.example.ui.components.SyncStatusKind
import com.example.ui.components.WatermarkSettingsContent
import com.example.ui.components.buildDateGroups
import com.example.ui.components.dateGroupedItems
import com.example.ui.components.rememberExpandedDays
import com.example.ui.pdf.MemberReportPdfExporter
import com.example.ui.pdf.RecapPdfRenderer
import com.example.ui.util.CompatibleAsyncImage
import com.example.ui.util.CompatibleLocalImage
import com.example.ui.util.DriveImageCompat
import com.example.ui.util.WatermarkRenderer
import com.example.ui.util.toWatermarkConfig
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/** Target dialog pemilihan data pada form report. */
private enum class ReportPicker { DESA, REMBUG, ANGGOTA }

/** Status filter tanggal pada layar Report Anggota: Semua atau Dari tanggal. */
private enum class ReportDateMode { SEMUA, DARI_TANGGAL }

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
    var previewRemoteReport by remember { mutableStateOf<RemoteMemberReport?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pickerTarget by remember { mutableStateOf<ReportPicker?>(null) }
    // Kamera dalam aplikasi: watermark langsung aktif di layar kamera.
    var showLiveCamera by remember { mutableStateOf(false) }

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
    var promiseHour by rememberSaveable { mutableStateOf(8) }
    var promiseMinute by rememberSaveable { mutableStateOf(0) }
    var showPromiseDatePicker by remember { mutableStateOf(false) }
    var showPromiseTimePicker by remember { mutableStateOf(false) }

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

    // ---- Filter tanggal & cetak PDF ----
    var filterFromDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showWatermarkSettings by remember { mutableStateOf(false) }
    var showPhotoPreview by remember { mutableStateOf(false) }
    var showPrintDialog by remember { mutableStateOf(false) }
    var printFromDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var includeOtherPetugasInPrint by rememberSaveable { mutableStateOf(true) }
    // Redesign rekap: tab Saya/Tim/Semua, pencarian, filter status & desa.
    var recapTab by rememberSaveable { mutableStateOf(0) } // 0=Saya, 1=Tim, 2=Semua
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var statusFilter by rememberSaveable { mutableStateOf("Semua status") }
    var villageFilter by rememberSaveable { mutableStateOf("Semua desa") }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var pdfOptions by remember { mutableStateOf(MemberReportPdfExporter.Options()) }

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

    // Daftar lengkap petugas lain untuk cetak & layar kosong
    // (tidak terpengaruh pencarian/filter layar).
    val allOtherPetugasReports = remember(remoteReports, reports) {
        remoteReports.filterNot { remote -> reports.any { it.id == remote.id } }
    }
    val otherPetugasReports = remember(
        remoteReports, reports, searchQuery, villageFilter, statusFilter
    ) {
        val query = searchQuery.trim().lowercase()
        remoteReports
            .filterNot { remote -> reports.any { it.id == remote.id } }
            .filter { remote ->
                // Report spreadsheet selalu sudah terkirim.
                statusFilter != "Menunggu sinyal" && statusFilter != "Lokal saja" &&
                    (villageFilter == "Semua desa" ||
                        remote.desa.equals(villageFilter, ignoreCase = true)) &&
                    (query.isBlank() || listOf(
                        remote.anggota, remote.rembug, remote.desa, remote.petugas
                    ).any { it.lowercase().contains(query) })
            }
    }

    val villageOptions = remember(reports, remoteReports) {
        listOf("Semua desa") + (reports.map { it.village } + remoteReports.map { it.desa })
            .map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredReports = remember(
        reports, filterFromDate, searchQuery, statusFilter, villageFilter
    ) {
        val query = searchQuery.trim().lowercase()
        MemberReportPdfExporter.filterReports(reports, filterFromDate).filter { report ->
            (villageFilter == "Semua desa" ||
                report.village.equals(villageFilter, ignoreCase = true)) &&
                (query.isBlank() || listOf(
                    report.memberName, report.rembugName, report.village,
                    report.createdBy, report.memberCode
                ).any { it.lowercase().contains(query) }) &&
                when (statusFilter) {
                    "Terkirim" -> report.photoUrl.isNotBlank()
                    "Menunggu sinyal" -> report.photoUrl.isBlank() && report.syncPending
                    "Lokal saja" -> report.photoUrl.isBlank() && !report.syncPending
                    else -> true
                }
        }
    }

    // Ringkasan rekap anggota: capaian hari ini & 7 hari, total, antrean.
    val recapStats = remember(reports) {
        val today = startOfDayMillis(System.currentTimeMillis())
        val weekStart = today - 6L * 24L * 60L * 60L * 1000L
        listOf(
            RecapStat(
                "Report hari ini",
                reports.count { startOfDayMillis(it.capturedAtMillis) == today }.toString()
            ),
            RecapStat(
                "7 hari terakhir",
                reports.count { startOfDayMillis(it.capturedAtMillis) >= weekStart }.toString()
            ),
            RecapStat("Total report", reports.size.toString()),
            RecapStat(
                "Menunggu sinyal",
                reports.count { it.photoUrl.isBlank() && it.syncPending }.toString()
            )
        )
    }

    // Semua daftar dikelompokkan per tanggal lebih dulu, jadi nama anggota
    // baru terlihat setelah tanggalnya dibuka.
    val localGroups = remember(filteredReports) {
        buildDateGroups(
            filteredReports,
            subtitleSelector = { rows ->
                val waiting = rows.count { it.photoUrl.isBlank() && it.syncPending }
                if (waiting > 0) "$waiting menunggu sinyal" else "Semua terkirim"
            }
        ) { it.capturedAtMillis }
    }
    val remoteGroups = remember(otherPetugasReports) {
        buildDateGroups(otherPetugasReports) { remoteDayMillis(it.waktu) }
    }
    val expandedLocals = rememberExpandedDays()
    val expandedRemotes = rememberExpandedDays()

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

    /**
     * Siapkan foto mentah dari kamera/galeri sebagai bahan report.
     * Watermark baru ditempel saat menyimpan, supaya nama anggota, rembug,
     * dan setelan watermark terbaru tetap terpakai.
     */
    fun prepareCapturedPhoto(rawPath: String) {
        if (rawPath.isBlank() || !File(rawPath).exists()) {
            onMessage("Foto tidak ditemukan. Coba ambil ulang.")
            return
        }
        pendingPhotoPath = rawPath
        showForm = true
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            val raw = pendingCameraFile?.absolutePath.orEmpty()
            if (raw.isNotBlank()) prepareCapturedPhoto(raw)
        }
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val copied = copyIntoCapture(context, uri)
            if (copied != null) {
                prepareCapturedPhoto(copied.absolutePath)
            }
        }
    }

    fun launchCamera() {
        // Pilih lokasi dulu supaya watermark sudah lengkap di layar kamera.
        if (!LocationHelper.hasPermission(context)) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
        // Kamera dalam aplikasi: watermark (logo, waktu, koordinat, ukuran)
        // sudah aktif di layar kamera dan bisa diubah sebelum memotret.
        showLiveCamera = true
    }

    // Fallback: kamera sistem (dipakai bila kamera dalam aplikasi bermasalah).
    fun launchSystemCamera() {
        if (!LocationHelper.hasPermission(context)) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
        runCatching {
            val file = createReportCaptureFile(context)
            pendingCameraFile = file
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            takePicture.launch(uri)
        }.onFailure { error ->
            onMessage("Tidak bisa membuka kamera bawaan: ${error.message ?: "periksa izin kamera"}")
        }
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
        if (reports.isEmpty() && allOtherPetugasReports.isEmpty() && remoteError == null) {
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
                    RecapSummaryCard(
                        title = "Ringkasan Report Anggota",
                        stats = recapStats
                    )
                }
                item {
                    RecapSegmentedTabs(
                        options = listOf("Saya", "Tim", "Semua"),
                        selectedIndex = recapTab,
                        onSelect = { recapTab = it }
                    )
                }
                item {
                    RecapSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Cari anggota, rembug, desa, petugas..."
                    )
                }
                item {
                    TextButton(onClick = { showFilters = !showFilters }) {
                        Text(if (showFilters) "Sembunyikan Filter ▴" else "Tampilkan Filter ▾")
                    }
                }
                if (showFilters) {
                item {
                    RecapFilterChips(
                        options = listOf(
                            "Semua status", "Terkirim", "Menunggu sinyal", "Lokal saja"
                        ),
                        selected = statusFilter,
                        onSelect = { statusFilter = it }
                    )
                }
                if (villageOptions.size > 2) {
                    item {
                        RecapFilterChips(
                            options = villageOptions,
                            selected = villageFilter,
                            onSelect = { villageFilter = it }
                        )
                    }
                }
                }

                // ---- Toolbar: setelan watermark, filter tanggal, cetak PDF ----
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showWatermarkSettings = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("report_watermark_settings")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BrandingWatermark,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Watermark")
                            }
                            OutlinedButton(
                                onClick = {
                                    // Preview cetak mulai dari filter layar, atau hari ini.
                                    printFromDate = filterFromDate
                                        ?: startOfDayMillis(System.currentTimeMillis())
                                    showPrintDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_print_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Print,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Cetak")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showFilterDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_filter_date")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    if (filterFromDate == null) "Semua tanggal"
                                    else "Dari ${formatShortDate(filterFromDate!!)}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (filterFromDate == null) {
                                    "${filteredReports.size} report"
                                } else {
                                    "${filteredReports.size} / ${reports.size} report"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (recapTab != 1 && filteredReports.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "Tidak ada report pada rentang tanggal ini",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Ubah filter tanggal atau tap \"Semua tanggal\" untuk melihat semua report.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (recapTab != 1) {
                dateGroupedItems(
                    groups = localGroups,
                    expandedDays = expandedLocals,
                    onToggle = { day ->
                        expandedLocals[day] = expandedLocals[day] != true
                    },
                    keyPrefix = "local_report_date_",
                    itemKey = { report -> report.id }
                ) { report ->
                    ReportRow(report = report, onClick = { previewReport = report })
                }
                }

                // ---- Report dari spreadsheet (semua petugas) ----
                if (recapTab != 0) {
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

                dateGroupedItems(
                    groups = remoteGroups,
                    expandedDays = expandedRemotes,
                    onToggle = { day ->
                        expandedRemotes[day] = expandedRemotes[day] != true
                    },
                    keyPrefix = "remote_report_date_",
                    itemKey = { remote -> "remote_" + remote.id }
                ) { remote ->
                    RemoteReportRow(
                        remote = remote,
                        onOpenPhoto = { previewRemoteReport = remote }
                    )
                }
                }
            }
        }

        // Tombol bubble: cetak laporan & ambil foto
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExtendedFloatingActionButton(
                onClick = { launchCamera() },
                icon = { Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null) },
                text = { Text("Ambil Foto") },
                shape = RoundedCornerShape(22.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("report_take_photo")
            )
        }
    }

    // --- Kamera dalam aplikasi dengan watermark live ---
    if (showLiveCamera) {
        Dialog(
            onDismissRequest = { showLiveCamera = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            LiveCameraScreen(
                latitude = latitude,
                longitude = longitude,
                address = address,
                onPhotoCaptured = { file ->
                    showLiveCamera = false
                    prepareCapturedPhoto(file.absolutePath)
                },
                onCancel = { showLiveCamera = false },
                onMessage = onMessage
            )
        }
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

                // Indikator langkah persis mockup: Desa-Rembug-Anggota-Hasil-Janji-Lokasi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Desa", "Rembug", "Anggota", "Hasil", "Janji", "Lokasi").forEachIndexed { idx, label ->
                        val done = when (idx) {
                            0 -> village.isNotBlank()
                            1 -> rembugName.isNotBlank()
                            2 -> memberName.isNotBlank()
                            else -> false
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (done) Color(0xFF22C55E) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (done) "" else "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (done) Color(0xFF052E16) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Foto: pratinjau sudah ber-watermark sesuai setelan (posisi, ukuran, logo)
                if (pendingPhotoPath.isNotBlank()) {
                    WatermarkedPhotoPreview(
                        photoPath = pendingPhotoPath,
                        memberName = memberName.ifBlank { "Anggota" },
                        rembugName = rembugName,
                        village = village,
                        address = address,
                        latitude = latitude,
                        longitude = longitude,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .testTag("report_photo_preview")
                    )
                    Text(
                        text = "Pratinjau hasil akhir • ukuran watermark ${(prefs.wmScale * 100).toInt()}% • " +
                            "foto ${prefs.photoSizePreset.label.lowercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showPhotoPreview = true },
                            modifier = Modifier.weight(1f).testTag("report_photo_preview_button")
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Preview")
                        }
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
                    TextButton(
                        onClick = { launchSystemCamera() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pakai kamera bawaan HP")
                    }
                    OutlinedButton(
                        onClick = { showWatermarkSettings = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_photo_watermark_settings")
                    ) {
                        Icon(
                            Icons.Filled.BrandingWatermark,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Atur Watermark & Ukuran Foto")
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
                    ReportStepLabel("4", "Hasil Kunjungan")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Janji bayar", "Sudah bayar", "Tidak di rumah", "Titip keluarga").forEach { hasil ->
                            val selected = note.startsWith(hasil)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .clickable {
                                        val rest = note.substringAfter(",", "").trim()
                                        note = if (rest.isBlank() || rest == note) hasil else "$hasil, $rest"
                                    }
                                    .testTag("report_hasil_${hasil.lowercase().replace(' ', '_')}")
                            ) {
                                Text(
                                    text = hasil,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color(0xFFBBF7D0) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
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

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { showPromiseDatePicker = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .testTag("report_promise_date")
                                    ) {
                                        Icon(
                                            Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                            "Tanggal: ${formatShortDate(promiseDateMillis)}",
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showPromiseTimePicker = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(0.75f)
                                            .testTag("report_promise_time")
                                    ) {
                                        Icon(
                                            Icons.Filled.Schedule,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                            com.example.data.model.formatTimeHM(
                                                promiseHour, promiseMinute
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = "Jadwal tagih dibuat pada " +
                                        "${formatShortDate(promiseDateMillis)} pukul " +
                                        com.example.data.model.formatTimeHM(
                                            promiseHour, promiseMinute
                                        ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                            text = "Kirim foto ke Google Drive (otomatis saat sinyal tersedia)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Tersimpan dulu di HP bila sinyal sulit, lalu terkirim sendiri",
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
                            val promiseDate = if (promiseEnabled) {
                                // Gabungkan tanggal + jam janji yang dipilih petugas.
                                startOfDayMillis(promiseDateMillis) +
                                    (promiseHour * 60L + promiseMinute) * 60L * 1000L
                            } else 0L
                            val promisePurpose = runCatching {
                                BillPurpose.valueOf(promisePurposeName)
                            }.getOrDefault(BillPurpose.TAGIHAN)
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    try {
                                        val source = WatermarkRenderer.loadBitmap(
                                            photoPath,
                                            maxSide = prefs.photoSizePreset.maxSide
                                        )
                                        if (source == null) {
                                            null
                                        } else {
                                            val cfg = prefs.toWatermarkConfig()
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
                                            val file = WatermarkRenderer.save(
                                                context = context,
                                                bitmap = watermarked,
                                                id = id,
                                                quality = prefs.photoSizePreset.jpegQuality
                                            )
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
                                                createdBy = activeAccount.displayName,
                                                // Semi-online: masuk antrean unggah otomatis
                                                // bila opsi kirim aktif; lokal saja bila tidak.
                                                syncPending = uploadNow
                                            )
                                        }
                                    } catch (_: Throwable) {
                                        null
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
                                    // Antrean unggah otomatis: WorkManager menunggu
                                    // jaringan, jadi report terkirim sendiri saat
                                    // sinyal membaik, walau aplikasi ditutup.
                                    BackgroundSyncWorker.enqueueImmediateSync(context)
                                    BackgroundSyncWorker.schedulePeriodicSync(context)
                                    onMessage(
                                        "Report tersimpan di HP dan masuk antrean kirim. " +
                                            "Foto akan terkirim otomatis saat sinyal tersedia."
                                    )
                                } else {
                                    onMessage("Report tersimpan di HP (lokal saja).")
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

        if (showPromiseTimePicker) {
            val timeState = rememberTimePickerState(
                initialHour = promiseHour,
                initialMinute = promiseMinute,
                is24Hour = true
            )
            AlertDialog(
                onDismissRequest = { showPromiseTimePicker = false },
                title = { Text("Pilih Jam Janji") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimePicker(state = timeState)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        promiseHour = timeState.hour
                        promiseMinute = timeState.minute
                        showPromiseTimePicker = false
                    }) { Text("Pilih") }
                },
                dismissButton = {
                    TextButton(onClick = { showPromiseTimePicker = false }) {
                        Text("Batal")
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompatibleLocalImage(
                        filePath = report.photoPath,
                        contentDescription = "Report ${report.memberName}",
                        contentScale = ContentScale.Fit,
                        targetSizePx = 1280,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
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
                                DriveImageCompat.openExternalUrl(context, mapsUrl, onMessage)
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
                                text = when {
                                    report.photoUrl.isNotBlank() -> "Tersimpan di Google Drive"
                                    report.syncPending ->
                                        "Menunggu sinyal, akan terkirim otomatis"
                                    else -> "Tersimpan lokal saja"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (report.photoUrl.isNotBlank()) {
                                TextButton(onClick = {
                                    DriveImageCompat.openExternalUrl(context, report.photoUrl, onMessage)
                                }) { Text("Buka") }
                            } else {
                                TextButton(onClick = {
                                    scope.launch {
                                        val base64 =
                                            PendingUploadSync.encodePhotoBase64(report.photoPath)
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
                                                    uploadedAtMillis = System.currentTimeMillis(),
                                                    syncPending = false
                                                )
                                                onMessage("Foto terkirim ke Google Drive.")
                                            }
                                            .onFailure {
                                                // Gagal manual: masukkan ke antrean otomatis.
                                                MemberReportStore.markPending(context, report.id)
                                                BackgroundSyncWorker.enqueueImmediateSync(context)
                                                BackgroundSyncWorker.schedulePeriodicSync(context)
                                                onMessage(
                                                    "Belum terkirim (${it.message ?: "sinyal belum tersedia"}). " +
                                                        "Report masuk antrean dan akan terkirim otomatis saat sinyal membaik."
                                                )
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

    // --- Preview report petugas lain (dari spreadsheet/Drive) ---
    previewRemoteReport?.let { remote ->
        val remoteMapsUrl = remember(remote.koordinat, remote.alamat) {
            remoteReportMapsUrl(remote)
        }
        AlertDialog(
            onDismissRequest = { previewRemoteReport = null },
            title = { Text(remote.anggota.ifBlank { "Report Anggota" }) },
            confirmButton = {
                TextButton(onClick = { previewRemoteReport = null }) { Text("Tutup") }
            },
            dismissButton = {
                Row {
                    IconButton(onClick = { shareRemoteReport(context, remote) }) {
                        Icon(Icons.Filled.Share, contentDescription = "Bagikan")
                    }
                    if (remote.fotoUrl.isNotBlank()) {
                        TextButton(onClick = {
                            DriveImageCompat.openExternalUrl(context, remote.fotoUrl, onMessage)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Buka")
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompatibleAsyncImage(
                        rawUrl = remote.fotoUrl,
                        contentDescription = "Report ${remote.anggota}",
                        contentScale = ContentScale.Fit,
                        targetSizePx = 1280,
                        driveWidth = 1600,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    ReportDetailLine("Rembug", remote.rembug.ifBlank { "-" })
                    ReportDetailLine("Desa", remote.desa.ifBlank { "-" })
                    ReportDetailLine("Waktu", remote.waktu.ifBlank { "-" })
                    ReportDetailLine(
                        label = "Koordinat",
                        value = remote.koordinat.ifBlank { "-" },
                        linkUrl = remoteMapsUrl
                    )
                    if (remote.alamat.isNotBlank()) {
                        ReportDetailLine(
                            label = "Alamat",
                            value = remote.alamat,
                            linkUrl = remoteMapsUrl
                        )
                    }
                    if (remoteMapsUrl != null) {
                        TextButton(
                            onClick = {
                                DriveImageCompat.openExternalUrl(context, remoteMapsUrl, onMessage)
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
                    if (remote.keterangan.isNotBlank()) {
                        ReportDetailLine("Keterangan", remote.keterangan)
                    }
                    ReportDetailLine("Petugas", remote.petugas.ifBlank { "-" })
                    if (remote.fotoUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                DriveImageCompat.openExternalUrl(context, remote.fotoUrl, onMessage)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buka Foto di Browser / Drive")
                        }
                    }
                }
            }
        )
    }

    // --- Sheet setelan watermark ---
    if (showPhotoPreview && pendingPhotoPath.isNotBlank()) {
        Dialog(
            onDismissRequest = { showPhotoPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Preview Hasil Foto",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                WatermarkedPhotoPreview(
                    photoPath = pendingPhotoPath,
                    memberName = memberName.ifBlank { "Anggota" },
                    rembugName = rembugName,
                    village = village,
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .testTag("report_photo_preview_full")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showPhotoPreview = false },
                        modifier = Modifier.weight(1f)
                    ) { Text("Tutup", color = Color.White) }
                    Button(
                        onClick = {
                            showPhotoPreview = false
                            launchCamera()
                        },
                        modifier = Modifier.weight(1f).testTag("report_photo_preview_retake")
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Foto Ulang")
                    }
                }
            }
        }
    }

    if (showWatermarkSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWatermarkSettings = false },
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BrandingWatermark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Setelan Watermark",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Berlaku untuk foto report berikutnya",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                WatermarkSettingsContent(
                    noteText = "Atur posisi, logo, dan keterangan yang tampil pada foto report. Foto lama tetap memakai watermark saat diambil."
                )
                Button(
                    onClick = { showWatermarkSettings = false },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("report_watermark_done")
                ) { Text("Selesai") }
            }
        }
    }

    // --- Dialog filter tanggal (Semua / Dari tanggal) ---
    if (showFilterDialog) {
        ReportDateFilterDialog(
            initialFromDate = filterFromDate,
            onDismiss = { showFilterDialog = false },
            onSelectSemua = {
                filterFromDate = null
                showFilterDialog = false
            },
            onSelectDari = { day ->
                filterFromDate = day
                showFilterDialog = false
            }
        )
    }

    // --- Dialog cetak laporan ---
    if (showPrintDialog) {
        LaunchedEffect(showPrintDialog) {
            loadRemoteReports()
        }
        // Cetak hanya satu tanggal report pilihan petugas.
        val selectedPrintDay = printFromDate ?: filterFromDate
            ?: startOfDayMillis(System.currentTimeMillis())
        val filteredLocalReports = remember(reports, selectedPrintDay) {
            MemberReportPdfExporter.filterReportsOnDay(reports, selectedPrintDay)
        }
        val remoteAsLocal = remember(allOtherPetugasReports) {
            allOtherPetugasReports.map(::remoteReportToMemberReport)
        }
        val filteredRemoteReports = remember(remoteAsLocal, selectedPrintDay) {
            MemberReportPdfExporter.filterReportsOnDay(remoteAsLocal, selectedPrintDay)
        }
        val printList = remember(filteredLocalReports, filteredRemoteReports, includeOtherPetugasInPrint) {
            if (includeOtherPetugasInPrint) {
                (filteredLocalReports + filteredRemoteReports)
                    .sortedByDescending { it.capturedAtMillis }
            } else {
                filteredLocalReports
            }
        }
        val filterLabel = MemberReportPdfExporter.singleDayLabelFor(selectedPrintDay)
        val printDocument = remember(
            printList, selectedPrintDay, pdfOptions, prefs.printHeaderName
        ) {
            MemberReportPdfExporter.documentFor(
                printList,
                "Tanggal report ${formatShortDate(selectedPrintDay)}",
                pdfOptions.copy(headerSubtitle = prefs.printHeaderName)
            )
        }
        fun generatePdf(
            opts: MemberReportPdfExporter.Options,
            onReady: (File) -> Unit
        ) {
            if (isGeneratingPdf) return
            val printOpts = opts.copy(headerSubtitle = prefs.printHeaderName)
            pdfOptions = printOpts
            isGeneratingPdf = true
            scope.launch {
                val file = withContext(Dispatchers.IO) {
                    runCatching {
                        MemberReportPdfExporter.buildPdf(
                            context, printList, filterLabel, printOpts
                        )
                    }.getOrNull()
                }
                isGeneratingPdf = false
                if (file == null) {
                    onMessage("Gagal membuat PDF laporan.")
                } else {
                    onReady(file)
                }
            }
        }
        RecapPrintDialog(
            title = "Preview Cetak Foto Anggota",
            document = printDocument,
            theme = pdfOptions.theme,
            onThemeChange = { theme -> pdfOptions = pdfOptions.copy(theme = theme) },
            selectedDayMillis = selectedPrintDay,
            onSelectDay = { day -> printFromDate = day },
            breakdownText = if (includeOtherPetugasInPrint) {
                "${printList.size} report (${filteredLocalReports.size} lokal + " +
                    "${filteredRemoteReports.size} petugas lain)"
            } else {
                "${printList.size} report (lokal saja)"
            },
            emptyText = "Belum ada report foto anggota pada " +
                "${formatShortDate(selectedPrintDay)}. Pilih tanggal lain untuk mencetak.",
            includeOtherPetugas = includeOtherPetugasInPrint,
            onToggleIncludeOtherPetugas = { includeOtherPetugasInPrint = it },
            includePhotos = pdfOptions.includePhotos,
            onIncludePhotosChange = { pdfOptions = pdfOptions.copy(includePhotos = it) },
            remoteLoading = remoteLoading,
            isGeneratingPdf = isGeneratingPdf,
            onDismiss = { if (!isGeneratingPdf) showPrintDialog = false },
            onPrint = {
                val opts = pdfOptions
                generatePdf(opts) { file ->
                    MemberReportPdfExporter.printPdf(
                        context,
                        file,
                        "Rekap Foto Anggota",
                        landscape = RecapPdfRenderer.isLandscape(opts.theme)
                    )
                }
            },
            onOpenPdf = {
                generatePdf(pdfOptions) { file ->
                    MemberReportPdfExporter.openPdf(context, file)
                }
            },
            onSharePdf = {
                generatePdf(pdfOptions) { file ->
                    MemberReportPdfExporter.sharePdf(context, file, "Rekap Foto Anggota")
                }
            },
            extraSettings = {
                ReportToggleRow("Tampilkan keterangan", pdfOptions.showNote) {
                    pdfOptions = pdfOptions.copy(showNote = it)
                }
                ReportToggleRow("Tampilkan alamat", pdfOptions.showAddress) {
                    pdfOptions = pdfOptions.copy(showAddress = it)
                }
                ReportToggleRow("Tampilkan link Google Maps", pdfOptions.showMapsLink) {
                    pdfOptions = pdfOptions.copy(showMapsLink = it)
                }
            }
        )
    }
}

@Composable
private fun ReportDateFilterDialog(
    initialFromDate: Long?,
    onDismiss: () -> Unit,
    onSelectSemua: () -> Unit,
    onSelectDari: (Long) -> Unit
) {
    val today = remember { startOfDayMillis(System.currentTimeMillis()) }
    val initialMode = remember(initialFromDate) {
        if (initialFromDate == null) ReportDateMode.SEMUA else ReportDateMode.DARI_TANGGAL
    }
    var mode by remember(initialFromDate) { mutableStateOf(initialMode) }
    var pickedDate by remember(initialFromDate) {
        mutableStateOf(initialFromDate ?: today)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter Tanggal Report") },
        confirmButton = {
            TextButton(onClick = {
                if (mode == ReportDateMode.SEMUA) onSelectSemua() else onSelectDari(pickedDate)
            }) { Text("Terapkan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih rentang report yang ditampilkan dan dicetak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ReportOptionChip(
                    label = "Semua tanggal",
                    selected = mode == ReportDateMode.SEMUA,
                    onClick = { mode = ReportDateMode.SEMUA },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_filter_mode_semua")
                )
                ReportOptionChip(
                    label = "Dari tanggal: ${formatShortDate(pickedDate)}",
                    selected = mode == ReportDateMode.DARI_TANGGAL,
                    onClick = {
                        mode = ReportDateMode.DARI_TANGGAL
                        showDatePicker = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_filter_mode_dari")
                )
                if (mode == ReportDateMode.DARI_TANGGAL) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Ubah tanggal: ${formatShortDate(pickedDate)}")
                    }
                }
            }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = pickedDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { picked ->
                        pickedDate = utcPickerToLocalDay(picked)
                        mode = ReportDateMode.DARI_TANGGAL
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
private fun ReportPrintDialog(
    options: MemberReportPdfExporter.Options,
    dataCount: Int,
    localCount: Int,
    remoteCount: Int,
    includeOtherPetugas: Boolean,
    remoteLoading: Boolean,
    isGeneratingPdf: Boolean,
    onToggleIncludeOtherPetugas: (Boolean) -> Unit,
    filterLabel: String,
    dateMode: ReportDateMode,
    fromDate: Long?,
    onSelectDateMode: (ReportDateMode) -> Unit,
    onPickPrintDate: (Long) -> Unit,
    onDismiss: () -> Unit,
    onPrint: (MemberReportPdfExporter.Options) -> Unit,
    onOpenPdf: (MemberReportPdfExporter.Options) -> Unit,
    onSharePdf: (MemberReportPdfExporter.Options) -> Unit
) {
    var title by rememberSaveable { mutableStateOf(options.headerTitle) }
    var subtitle by rememberSaveable { mutableStateOf(options.headerSubtitle) }
    var footer by rememberSaveable { mutableStateOf(options.footerNote) }
    var includePhotos by rememberSaveable { mutableStateOf(options.includePhotos) }
    var landscape by rememberSaveable { mutableStateOf(options.landscape) }
    var showAddress by rememberSaveable { mutableStateOf(options.showAddress) }
    var showMapsLink by rememberSaveable { mutableStateOf(options.showMapsLink) }
    var showNote by rememberSaveable { mutableStateOf(options.showNote) }
    var showDatePicker by remember { mutableStateOf(false) }

    fun current(): MemberReportPdfExporter.Options = MemberReportPdfExporter.Options(
        headerTitle = title.ifBlank { "REKAP REPORT ANGGOTA" },
        headerSubtitle = subtitle,
        footerNote = footer,
        includePhotos = includePhotos,
        landscape = landscape,
        showAddress = showAddress,
        showMapsLink = showMapsLink,
        showNote = showNote
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cetak Laporan") },
        confirmButton = {
            TextButton(
                onClick = { onOpenPdf(current()) },
                enabled = !isGeneratingPdf
            ) { Text(if (isGeneratingPdf) "Menyiapkan..." else "Buka PDF") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isGeneratingPdf
            ) { Text("Batal") }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val breakdown = if (includeOtherPetugas) {
                            "$dataCount report ($localCount lokal + $remoteCount petugas lain)"
                        } else {
                            "$dataCount report (lokal saja)"
                        }
                        Text(
                            text = "$breakdown • $filterLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (remoteLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Menyinkronkan data petugas lain...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (isGeneratingPdf) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Menyiapkan PDF & memuat foto...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    item {
                        ReportToggleRow(
                            label = "Sertakan inputan semua petugas",
                            checked = includeOtherPetugas,
                            onCheckedChange = onToggleIncludeOtherPetugas
                        )
                    }
                    item {
                        Text(
                            text = "Tanggal yang dicetak",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReportOptionChip(
                                label = "Semua tanggal",
                                selected = dateMode == ReportDateMode.SEMUA,
                                onClick = { onSelectDateMode(ReportDateMode.SEMUA) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_print_mode_semua")
                            )
                            ReportOptionChip(
                                label = if (fromDate != null && dateMode == ReportDateMode.DARI_TANGGAL) {
                                    "Dari ${formatShortDate(fromDate)}"
                                } else {
                                    "Dari tanggal"
                                },
                                selected = dateMode == ReportDateMode.DARI_TANGGAL,
                                onClick = {
                                    onSelectDateMode(ReportDateMode.DARI_TANGGAL)
                                    showDatePicker = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_print_mode_dari")
                            )
                        }
                    }
                    if (dateMode == ReportDateMode.DARI_TANGGAL) {
                        item {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("report_print_pick_date")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    fromDate?.let { "Mulai dari: ${formatShortDate(it)}" }
                                        ?: "Pilih tanggal mulai..."
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Judul header") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = footer,
                            onValueChange = { footer = it },
                            label = { Text("Catatan kaki") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        ReportToggleRow("Sertakan foto ber-watermark", includePhotos) { includePhotos = it }
                    }
                    item {
                        ReportToggleRow("Orientasi landscape", landscape) { landscape = it }
                    }
                    item {
                        ReportToggleRow("Tampilkan alamat", showAddress) { showAddress = it }
                    }
                    item {
                        ReportToggleRow("Tampilkan link Google Maps", showMapsLink) { showMapsLink = it }
                    }
                    item {
                        ReportToggleRow("Tampilkan keterangan", showNote) { showNote = it }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPrint(current()) },
                                enabled = !isGeneratingPdf,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Cetak")
                            }
                            OutlinedButton(
                                onClick = { onSharePdf(current()) },
                                enabled = !isGeneratingPdf,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Bagikan") }
                        }
                    }
                }
            }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = fromDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { picked ->
                        onPickPrintDate(utcPickerToLocalDay(picked))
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
private fun ReportOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReportToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
            CompatibleAsyncImage(
                rawUrl = remote.fotoUrl,
                contentDescription = "Report ${remote.anggota}",
                contentScale = ContentScale.Crop,
                targetSizePx = 192,
                driveWidth = 400,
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
            Column(horizontalAlignment = Alignment.End) {
                SyncStatusChip(kind = SyncStatusKind.TERKIRIM)
                Spacer(modifier = Modifier.height(4.dp))
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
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
            CompatibleLocalImage(
                filePath = report.photoPath,
                contentDescription = "Report ${report.memberName}",
                contentScale = ContentScale.Crop,
                targetSizePx = 192,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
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
                Text(
                    text = listOfNotNull(
                        formatDateTime(report.capturedAtMillis),
                        report.createdBy.takeIf { it.isNotBlank() }
                            ?.let { "Petugas: $it" }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (report.note.isNotBlank()) {
                    Text(
                        text = report.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                SyncStatusChip(
                    kind = when {
                        report.photoUrl.isNotBlank() -> SyncStatusKind.TERKIRIM
                        report.syncPending -> SyncStatusKind.MENUNGGU_SINYAL
                        else -> SyncStatusKind.LOKAL_SAJA
                    }
                )
            }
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
                        DriveImageCompat.openExternalUrl(context, linkUrl)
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

/**
 * Ubah teks waktu dari spreadsheet ("yyyy-MM-dd HH:mm") menjadi milidetik,
 * supaya report petugas lain juga bisa dikelompokkan per tanggal.
 */
private fun remoteDayMillis(raw: String): Long {
    val text = raw.trim()
    if (text.isBlank()) return 0L
    val patterns = listOf(
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd",
        "dd/MM/yyyy HH:mm:ss",
        "dd/MM/yyyy HH:mm",
        "dd/MM/yyyy",
        "dd-MM-yyyy HH:mm",
        "dd-MM-yyyy"
    )
    patterns.forEach { pattern ->
        val normalized = if (pattern.startsWith("yyyy-MM-dd")) text.replace('/', '-') else text
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).parse(normalized)?.time ?: 0L
        }.getOrDefault(0L)
        if (parsed > 0L) return parsed
    }
    return 0L
}

private fun remoteReportToMemberReport(remote: RemoteMemberReport): MemberReport {
    val coords = remote.koordinat.trim()
    val parts = if (coords.isNotBlank() && coords != "-") coords.split(',').map { it.trim() } else emptyList()
    val lat = parts.getOrNull(0)?.toDoubleOrNull()
    val lng = parts.getOrNull(1)?.toDoubleOrNull()
    val timestamp = remoteDayMillis(remote.waktu)
    return MemberReport(
        id = remote.id,
        memberName = remote.anggota,
        memberCode = "",
        rembugName = remote.rembug,
        village = remote.desa,
        photoPath = "",
        latitude = lat,
        longitude = lng,
        address = remote.alamat,
        capturedAtMillis = timestamp,
        note = remote.keterangan,
        createdBy = remote.petugas,
        photoUrl = remote.fotoUrl,
        uploadedAtMillis = timestamp
    )
}

private fun remoteReportMapsUrl(remote: RemoteMemberReport): String? {
    val coords = remote.koordinat.trim()
    if (coords.isNotBlank() && coords != "-") {
        val parts = coords.split(',').map { it.trim() }
        val lat = parts.getOrNull(0)?.toDoubleOrNull()
        val lng = parts.getOrNull(1)?.toDoubleOrNull()
        if (lat != null && lng != null) {
            return String.format(
                Locale.US,
                "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f",
                lat,
                lng
            )
        }
    }
    if (remote.alamat.isNotBlank()) {
        val query = runCatching {
            java.net.URLEncoder.encode(remote.alamat, "UTF-8")
        }.getOrDefault(remote.alamat.replace("", "+"))
        return "https://www.google.com/maps/search/?api=1&query=$query"
    }
    return null
}

private fun shareRemoteReport(context: Context, remote: RemoteMemberReport) {
    val mapsUrl = remoteReportMapsUrl(remote)
    val text = buildString {
        appendLine("Report Anggota - Kramat Inget")
        appendLine("Nama: ${remote.anggota.ifBlank { "-" }}")
        appendLine("Rembug: ${remote.rembug.ifBlank { "-" }}")
        appendLine("Desa: ${remote.desa.ifBlank { "-" }}")
        if (remote.waktu.isNotBlank()) appendLine("Waktu: ${remote.waktu}")
        if (remote.koordinat.isNotBlank()) appendLine("Koordinat: ${remote.koordinat}")
        mapsUrl?.let { appendLine("Maps: $it") }
        if (remote.alamat.isNotBlank()) appendLine("Alamat: ${remote.alamat}")
        if (remote.keterangan.isNotBlank()) appendLine("Keterangan: ${remote.keterangan}")
        appendLine("Petugas: ${remote.petugas.ifBlank { "-" }}")
        if (remote.fotoUrl.isNotBlank()) append("Foto: ${DriveImageCompat.externalViewUrl(remote.fotoUrl)}")
    }.trim()
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        putExtra(Intent.EXTRA_SUBJECT, "Report ${remote.anggota.ifBlank { "Anggota" }}")
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Bagikan report"))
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
    } ?: return null
    if (!target.exists() || target.length() <= 0L) null else target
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
