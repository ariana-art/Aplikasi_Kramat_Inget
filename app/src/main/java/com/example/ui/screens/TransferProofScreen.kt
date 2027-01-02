package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.example.ui.components.RecapFilterChips
import com.example.ui.components.RecapPrintDialog
import com.example.ui.components.RecapSearchField
import com.example.ui.components.RecapSegmentedTabs
import com.example.ui.components.RecapStat
import com.example.ui.components.RecapSummaryCard
import com.example.ui.components.SyncStatusChip
import com.example.ui.components.SyncStatusKind
import com.example.ui.components.buildDateGroups
import com.example.ui.components.dateGroupedItems
import com.example.ui.components.rememberExpandedDays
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.LocalAccount
import com.example.data.prefs.AppPrefsStore
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.TransferProof
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.data.model.startOfDayMillis
import com.example.data.spreadsheet.GoogleSheetsOnlineSync
import com.example.data.spreadsheet.RemoteBuktiTransfer
import com.example.ui.pdf.RecapPdfRenderer
import com.example.ui.pdf.TransferProofPdfExporter
import com.example.ui.util.CompatibleAsyncImage
import com.example.ui.util.DriveImageCompat
import com.example.ui.viewmodel.TransferProofViewModel
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Rekap Bukti Transfer anggota.
 *
 * Form: Desa → Rembug → Anggota, Tanggal Transaksi, Tanggal Transfer, dan Foto bukti.
 * Daftar rekap bisa difilter per tanggal transaksi; foto diunggah ke Drive lalu
 * link-nya tersimpan di spreadsheet.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TransferProofScreen(
    rembugList: List<Rembug>,
    members: List<Member>,
    activeAccount: LocalAccount,
    appsScriptUrl: String,
    viewModel: TransferProofViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()
    val proofs by viewModel.proofs.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var showForm by rememberSaveable { mutableStateOf(false) }
    var filterDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var showFilterDialog by rememberSaveable { mutableStateOf(false) }
    var showPdfDialog by rememberSaveable { mutableStateOf(false) }
    var printDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var includeOtherPetugasInPdf by rememberSaveable { mutableStateOf(true) }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var selectedProofId by rememberSaveable { mutableStateOf<String?>(null) }
    // Redesign rekap: tab Saya/Tim/Semua, pencarian, dan filter status kirim.
    var recapTab by rememberSaveable { mutableStateOf(0) } // 0=Saya, 1=Tim, 2=Semua
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var statusFilter by rememberSaveable { mutableStateOf("Semua status") }
    var pdfOptions by remember {
        mutableStateOf(TransferProofPdfExporter.Options())
    }

    LaunchedEffect(message) {
        message?.let { viewModel.clearMessage() }
    }

    val filteredProofs = remember(proofs, filterDate, searchQuery, statusFilter) {
        val day = filterDate
        val query = searchQuery.trim().lowercase()
        proofs.filter { proof ->
            (day == null ||
                startOfDayMillis(proof.transactionDateMillis) == startOfDayMillis(day)) &&
                (query.isBlank() || listOf(
                    proof.memberName, proof.rembugName, proof.village,
                    proof.createdBy, proof.memberCode
                ).any { it.lowercase().contains(query) }) &&
                when (statusFilter) {
                    "Terkirim" -> proof.isUploaded
                    "Menunggu sinyal" -> !proof.isUploaded && proof.syncPending
                    "Lokal saja" -> !proof.isUploaded && !proof.syncPending
                    else -> true
                }
        }
    }

    val pageSize = 20
    var visibleCount by rememberSaveable(filterDate, searchQuery, statusFilter) {
        mutableStateOf(pageSize)
    }
    val pagedProofs = remember(filteredProofs, visibleCount) {
        filteredProofs.take(visibleCount)
    }
    val selectedProof = remember(proofs, selectedProofId) {
        selectedProofId?.let { id -> proofs.firstOrNull { it.id == id } }
    }

    // ---- Rekap dari spreadsheet (semua petugas) ----
    val scope = rememberCoroutineScope()
    var remoteProofs by remember { mutableStateOf<List<RemoteBuktiTransfer>>(emptyList()) }
    var remoteLoading by remember { mutableStateOf(false) }
    var remoteError by remember { mutableStateOf<String?>(null) }
    var remoteLoadedOnce by remember { mutableStateOf(false) }

    val loadRemote: () -> Unit = {
        if (!remoteLoading) {
            remoteLoading = true
            remoteError = null
            scope.launch {
                GoogleSheetsOnlineSync.pullBuktiTransfers(appsScriptUrl)
                    .onSuccess { remoteProofs = it }
                    .onFailure { remoteError = it.message ?: "Gagal memuat rekap petugas lain." }
                remoteLoading = false
                remoteLoadedOnce = true
            }
        }
    }

    LaunchedEffect(Unit) { loadRemote() }

    // Daftar lengkap petugas lain untuk PDF (tidak terpengaruh pencarian layar).
    val allOtherPetugasProofs = remember(remoteProofs, proofs) {
        remoteProofs.filterNot { remote -> proofs.any { it.id == remote.id } }
    }
    val otherPetugasProofs = remember(remoteProofs, proofs, searchQuery, filterDate) {
        val query = searchQuery.trim().lowercase()
        val day = filterDate
        remoteProofs
            .filterNot { remote -> proofs.any { it.id == remote.id } }
            .filter { remote ->
                (query.isBlank() || listOf(
                    remote.anggota, remote.rembug, remote.desa,
                    remote.petugas, remote.kodeAnggota
                ).any { it.lowercase().contains(query) }) &&
                    (day == null ||
                        startOfDayMillis(proofDayMillis(remote.tanggalTransaksi)) ==
                        startOfDayMillis(day))
            }
    }

    // Ringkasan rekap: nominal hari ini & 7 hari terakhir, jumlah bukti,
    // dan antrean yang masih menunggu sinyal.
    val recapStats = remember(proofs) {
        val today = startOfDayMillis(System.currentTimeMillis())
        val weekStart = today - 6L * 24L * 60L * 60L * 1000L
        val todayTotal = proofs
            .filter { startOfDayMillis(it.transactionDateMillis) == today }
            .sumOf { it.amount }
        val weekTotal = proofs
            .filter { startOfDayMillis(it.transactionDateMillis) >= weekStart }
            .sumOf { it.amount }
        val waiting = proofs.count { !it.isUploaded && it.syncPending }
        listOf(
            RecapStat("Nominal hari ini", formatRupiah(todayTotal)),
            RecapStat("7 hari terakhir", formatRupiah(weekTotal)),
            RecapStat("Total bukti", proofs.size.toString()),
            RecapStat("Menunggu sinyal", waiting.toString())
        )
    }

    // Daftar bukti transfer dikelompokkan per tanggal transaksi lebih dulu,
    // jadi nama anggota tidak langsung terlihat saat layar dibuka.
    val proofGroups = remember(pagedProofs) {
        buildDateGroups(
            pagedProofs,
            subtitleSelector = { rows -> formatRupiah(rows.sumOf { it.amount }) }
        ) { it.transactionDateMillis }
    }
    val remoteProofGroups = remember(otherPetugasProofs) {
        buildDateGroups(
            otherPetugasProofs,
            subtitleSelector = { rows -> formatRupiah(rows.sumOf { it.nominal }) }
        ) { proofDayMillis(it.tanggalTransaksi) }
    }
    val expandedLocalDays = rememberExpandedDays()
    val expandedRemoteDays = rememberExpandedDays()

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RecapSummaryCard(
                title = "Ringkasan Bukti Transfer",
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
                options = listOf("Semua status", "Terkirim", "Menunggu sinyal", "Lokal saja"),
                selected = statusFilter,
                onSelect = { statusFilter = it }
            )
        }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showFilterDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("transfer_proof_filter_button")
                ) {
                    Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        if (filterDate == null) "Semua tanggal" else formatShortDate(filterDate!!),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = {
                        // Preview cetak mulai dari tanggal filter layar, atau hari ini.
                        printDay = filterDate ?: startOfDayMillis(System.currentTimeMillis())
                        showPdfDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("transfer_proof_pdf_button")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("PDF / Cetak")
                }
            }
        }

        if (busy) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        if (recapTab != 1 && filteredProofs.isEmpty()) {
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
                            Icons.Filled.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "Belum ada bukti transfer",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = when {
                                searchQuery.isNotBlank() || statusFilter != "Semua status" ->
                                    "Tidak ada bukti yang cocok dengan pencarian/filter."
                                filterDate == null ->
                                    "Ketuk “Tambah Bukti” untuk mencatat transfer anggota."
                                else -> "Tidak ada bukti transfer pada tanggal ini."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (recapTab != 1) {
        dateGroupedItems(
            groups = proofGroups,
            expandedDays = expandedLocalDays,
            onToggle = { day -> expandedLocalDays[day] = expandedLocalDays[day] != true },
            keyPrefix = "local_proof_date_",
            itemKey = { it.id }
        ) { proof ->
            TransferProofRow(
                proof = proof,
                onOpenDetail = { selectedProofId = proof.id },
                onOpenPhoto = { openProofPhoto(context, proof) },
                onUpload = { viewModel.uploadToSheet(context, proof, appsScriptUrl) },
                onDelete = { viewModel.deleteProof(proof) }
            )
        }
        }

        if (recapTab != 1 && filteredProofs.size > visibleCount) {
            item {
                OutlinedButton(
                    onClick = { visibleCount += pageSize },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("transfer_proof_load_more")
                ) {
                    Text("Muat lebih banyak (${filteredProofs.size - visibleCount} lagi)")
                }
            }
        }

        // ---- Rekap semua petugas (dari spreadsheet) ----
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
                        text = "Upload petugas lain",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = when {
                            remoteLoading -> "Memuat dari spreadsheet..."
                            remoteError != null -> remoteError!!
                            remoteLoadedOnce && otherPetugasProofs.isEmpty() ->
                                "Belum ada upload dari petugas lain."
                            else -> "${otherPetugasProofs.size} data dari spreadsheet"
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
                    TextButton(onClick = loadRemote) { Text("Muat ulang") }
                }
            }
        }

        dateGroupedItems(
            groups = remoteProofGroups,
            expandedDays = expandedRemoteDays,
            onToggle = { day -> expandedRemoteDays[day] = expandedRemoteDays[day] != true },
            keyPrefix = "remote_proof_date_",
            itemKey = { "remote_" + it.id }
        ) { remote ->
            RemoteProofRow(
                remote = remote,
                onOpenPhoto = {
                    DriveImageCompat.openExternalUrl(context, remote.fotoUrl)
                }
            )
        }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

        // Tombol bubble: tambah bukti transfer
        ExtendedFloatingActionButton(
            onClick = { showForm = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Tambah Bukti") },
            shape = RoundedCornerShape(22.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("transfer_proof_add_button")
        )
    }

    selectedProof?.let { proof ->
        TransferProofDetailDialog(
            proof = proof,
            onDismiss = { selectedProofId = null },
            onOpenExternalPhoto = { openProofPhoto(context, proof) },
            onUpload = { viewModel.uploadToSheet(context, proof, appsScriptUrl) }
        )
    }

    if (showForm) {
        TransferProofFormDialog(
            rembugList = rembugList,
            members = members,
            activeAccount = activeAccount,
            onDismiss = { showForm = false },
            onSave = { proof, uploadNow ->
                // Semi-online: simpan lokal + antrean unggah otomatis.
                // uploadNow=false berarti lokal saja (tidak diantrekan).
                viewModel.saveLocally(context, proof.copy(syncPending = uploadNow)) {
                    showForm = false
                }
            }
        )
    }

    if (showFilterDialog) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = filterDate)
        DatePickerDialog(
            onDismissRequest = { showFilterDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    filterDate = dateState.selectedDateMillis?.let(::utcPickerToLocalDay)
                    showFilterDialog = false
                }) { Text("Terapkan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    filterDate = null
                    showFilterDialog = false
                }) { Text("Hapus Filter") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showPdfDialog) {
        LaunchedEffect(showPdfDialog) {
            loadRemote()
        }
        val remoteAsLocal = remember(allOtherPetugasProofs) {
            allOtherPetugasProofs.map(::remoteProofToTransferProof)
        }
        // Cetak hanya satu tanggal transaksi pilihan petugas.
        val selectedPrintDay = printDay ?: filterDate
            ?: startOfDayMillis(System.currentTimeMillis())
        val localPrintProofs = remember(proofs, selectedPrintDay) {
            proofs.filter {
                it.transactionDateMillis > 0L &&
                    startOfDayMillis(it.transactionDateMillis) ==
                    startOfDayMillis(selectedPrintDay)
            }
        }
        val filteredRemoteProofs = remember(remoteAsLocal, selectedPrintDay) {
            remoteAsLocal.filter {
                it.transactionDateMillis > 0L &&
                    startOfDayMillis(it.transactionDateMillis) ==
                    startOfDayMillis(selectedPrintDay)
            }
        }
        val printProofs = remember(localPrintProofs, filteredRemoteProofs, includeOtherPetugasInPdf) {
            if (includeOtherPetugasInPdf) {
                (localPrintProofs + filteredRemoteProofs)
                    .sortedByDescending { it.transactionDateMillis }
            } else {
                localPrintProofs
            }
        }
        val filterLabel = TransferProofPdfExporter.filterLabelFor(selectedPrintDay)
        val printDocument = remember(
            printProofs, selectedPrintDay, pdfOptions, appPrefs.printHeaderName
        ) {
            TransferProofPdfExporter.documentFor(
                printProofs,
                "Tanggal transaksi ${formatShortDate(selectedPrintDay)}",
                pdfOptions.copy(headerSubtitle = appPrefs.printHeaderName)
            )
        }
        fun generatePdf(
            opts: TransferProofPdfExporter.Options,
            onReady: (File) -> Unit
        ) {
            if (isGeneratingPdf) return
            val printOpts = opts.copy(headerSubtitle = appPrefs.printHeaderName)
            pdfOptions = printOpts
            isGeneratingPdf = true
            scope.launch {
                val file = withContext(Dispatchers.IO) {
                    runCatching {
                        TransferProofPdfExporter.buildPdf(
                            context, printProofs, filterLabel, printOpts
                        )
                    }.getOrNull()
                }
                isGeneratingPdf = false
                if (file == null) {
                    Toast.makeText(context, "Gagal membuat PDF bukti transfer.", Toast.LENGTH_SHORT).show()
                } else {
                    onReady(file)
                }
            }
        }
        RecapPrintDialog(
            title = "Preview Cetak Transfer",
            document = printDocument,
            theme = pdfOptions.theme,
            onThemeChange = { theme -> pdfOptions = pdfOptions.copy(theme = theme) },
            selectedDayMillis = selectedPrintDay,
            onSelectDay = { day -> printDay = day },
            breakdownText = if (includeOtherPetugasInPdf) {
                "${printProofs.size} data (${localPrintProofs.size} lokal + " +
                    "${filteredRemoteProofs.size} petugas lain) · " +
                    "Total ${formatRupiah(printProofs.sumOf { it.amount.coerceAtLeast(0L) })}"
            } else {
                "${printProofs.size} data (lokal saja) · " +
                    "Total ${formatRupiah(printProofs.sumOf { it.amount.coerceAtLeast(0L) })}"
            },
            emptyText = "Belum ada bukti transfer bertanggal transaksi " +
                "${formatShortDate(selectedPrintDay)}. Pilih tanggal lain untuk mencetak.",
            includeOtherPetugas = includeOtherPetugasInPdf,
            onToggleIncludeOtherPetugas = { includeOtherPetugasInPdf = it },
            includePhotos = pdfOptions.includePhotos,
            onIncludePhotosChange = { pdfOptions = pdfOptions.copy(includePhotos = it) },
            remoteLoading = remoteLoading,
            isGeneratingPdf = isGeneratingPdf,
            onDismiss = { if (!isGeneratingPdf) showPdfDialog = false },
            onPrint = {
                val opts = pdfOptions
                generatePdf(opts) { file ->
                    TransferProofPdfExporter.printPdf(
                        context = context,
                        file = file,
                        jobName = "Rekap Bukti Transfer",
                        landscape = RecapPdfRenderer.isLandscape(opts.theme)
                    )
                }
            },
            onOpenPdf = {
                generatePdf(pdfOptions) { file ->
                    TransferProofPdfExporter.openPdf(context, file)
                }
            },
            onSharePdf = {
                generatePdf(pdfOptions) { file ->
                    TransferProofPdfExporter.sharePdf(context, file, "Rekap Bukti Transfer")
                }
            },
            extraSettings = {
                ToggleRow("Tampilkan desa", pdfOptions.showVillage) {
                    pdfOptions = pdfOptions.copy(showVillage = it)
                }
                ToggleRow("Tampilkan rembug", pdfOptions.showRembug) {
                    pdfOptions = pdfOptions.copy(showRembug = it)
                }
            }
        )
    }
}

@Composable
private fun TransferProofPdfDialog(
    options: TransferProofPdfExporter.Options,
    dataCount: Int,
    localCount: Int,
    remoteCount: Int,
    includeOtherPetugas: Boolean,
    remoteLoading: Boolean,
    isGeneratingPdf: Boolean,
    onToggleIncludeOtherPetugas: (Boolean) -> Unit,
    filterLabel: String,
    onDismiss: () -> Unit,
    onPrint: (TransferProofPdfExporter.Options) -> Unit,
    onOpenPdf: (TransferProofPdfExporter.Options) -> Unit,
    onSharePdf: (TransferProofPdfExporter.Options) -> Unit
) {
    var title by rememberSaveable { mutableStateOf(options.headerTitle) }
    var subtitle by rememberSaveable { mutableStateOf(options.headerSubtitle) }
    var footer by rememberSaveable { mutableStateOf(options.footerNote) }
    var includePhotos by rememberSaveable { mutableStateOf(options.includePhotos) }
    var landscape by rememberSaveable { mutableStateOf(options.landscape) }
    var showVillage by rememberSaveable { mutableStateOf(options.showVillage) }
    var showRembug by rememberSaveable { mutableStateOf(options.showRembug) }

    fun current(): TransferProofPdfExporter.Options = TransferProofPdfExporter.Options(
        headerTitle = title.ifBlank { "REKAP BUKTI TRANSFER" },
        headerSubtitle = subtitle,
        footerNote = footer,
        includePhotos = includePhotos,
        landscape = landscape,
        showVillage = showVillage,
        showRembug = showRembug
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Format PDF & Cetak") },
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
                    .height(430.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val breakdown = if (includeOtherPetugas) {
                            "$dataCount data ($localCount lokal + $remoteCount petugas lain)"
                        } else {
                            "$dataCount data (lokal saja)"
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
                        ToggleRow(
                            label = "Sertakan inputan semua petugas",
                            checked = includeOtherPetugas,
                            onCheckedChange = onToggleIncludeOtherPetugas
                        )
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
                            value = subtitle,
                            onValueChange = { subtitle = it },
                            label = { Text("Subjudul header") },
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
                        ToggleRow("Sertakan foto bukti", includePhotos) { includePhotos = it }
                    }
                    item {
                        ToggleRow("Orientasi landscape", landscape) { landscape = it }
                    }
                    item {
                        ToggleRow("Tampilkan kolom Desa", showVillage) { showVillage = it }
                    }
                    item {
                        ToggleRow("Tampilkan kolom Rembug", showRembug) { showRembug = it }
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
                            ) {
                                Text("Bagikan")
                            }
                        }
                    }
                    item {
                        Text(
                            text = "Kolom tabel: Desa, Rembug, Nama Anggota (beserta Petugas), Nominal, dan Foto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun ToggleRow(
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
private fun TransferProofRow(
    proof: TransferProof,
    onOpenDetail: () -> Unit,
    onOpenPhoto: () -> Unit,
    onUpload: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val imageModel = remember(proof.photoPath, proof.photoUrl) { proofImageModel(proof) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (imageModel != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageModel)
                            .crossfade(true)
                            .size(160)
                            .build(),
                        contentDescription = "Thumbnail bukti transfer ${proof.memberName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = proof.memberName.ifBlank { "Tanpa nama" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            proof.rembugName.takeIf { it.isNotBlank() },
                            proof.village.takeIf { it.isNotBlank() }?.let { "Desa $it" },
                            proof.createdBy.takeIf { it.isNotBlank() }?.let { "Petugas: $it" }
                        ).joinToString(" • ").ifBlank { "-" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (proof.amount > 0L) {
                    Text(
                        text = formatRupiah(proof.amount),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Transaksi: ${formatShortDate(proof.transactionDateMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Transfer: ${formatShortDate(proof.transferDateMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SyncStatusChip(
                    kind = when {
                        proof.isUploaded -> SyncStatusKind.TERKIRIM
                        proof.syncPending -> SyncStatusKind.MENUNGGU_SINYAL
                        else -> SyncStatusKind.LOKAL_SAJA
                    }
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenDetail) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Detail")
                }
                if (!proof.isUploaded) {
                    TextButton(onClick = onUpload) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Kirim")
                    }
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TransferProofDetailDialog(
    proof: TransferProof,
    onDismiss: () -> Unit,
    onOpenExternalPhoto: () -> Unit,
    onUpload: () -> Unit
) {
    val context = LocalContext.current
    val imageModel = remember(proof.photoPath, proof.photoUrl) { proofImageModel(proof) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = proof.memberName.ifBlank { "Detail Bukti Transfer" },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (proof.memberCode.isNotBlank()) {
                    Text(
                        text = "Kode: ${proof.memberCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (proof.hasPhoto) {
                    TextButton(onClick = onOpenExternalPhoto) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Buka Foto")
                    }
                }
                if (!proof.isUploaded) {
                    TextButton(onClick = onUpload) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Kirim")
                    }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    if (imageModel != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imageModel)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Foto bukti transfer ${proof.memberName}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(onClick = onOpenExternalPhoto)
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Filled.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "Tidak ada foto bukti",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item { HorizontalDivider() }

                item { DetailFieldRow("Nama Anggota", proof.memberName.ifBlank { "-" }) }
                if (proof.memberCode.isNotBlank()) {
                    item { DetailFieldRow("Kode Anggota", proof.memberCode) }
                }
                item { DetailFieldRow("Desa", proof.village.ifBlank { "-" }) }
                item { DetailFieldRow("Rembug", proof.rembugName.ifBlank { "-" }) }
                item { DetailFieldRow("Tanggal Transaksi", formatShortDate(proof.transactionDateMillis)) }
                item { DetailFieldRow("Tanggal Transfer", formatShortDate(proof.transferDateMillis)) }
                item {
                    DetailFieldRow(
                        "Nominal Transfer",
                        if (proof.amount > 0L) formatRupiah(proof.amount) else "-"
                    )
                }
                if (proof.notes.isNotBlank()) {
                    item { DetailFieldRow("Catatan", proof.notes) }
                }
                if (proof.createdBy.isNotBlank()) {
                    item { DetailFieldRow("Diinput oleh", proof.createdBy) }
                }
                item {
                    DetailFieldRow(
                        "Status Kirim",
                        when {
                            proof.isUploaded -> "Terkirim ke spreadsheet"
                            proof.syncPending -> "Menunggu sinyal, akan terkirim otomatis"
                            else -> "Tersimpan lokal saja"
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun DetailFieldRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TransferProofFormDialog(
    rembugList: List<Rembug>,
    members: List<Member>,
    activeAccount: LocalAccount,
    onDismiss: () -> Unit,
    onSave: (TransferProof, Boolean) -> Unit
) {
    val context = LocalContext.current

    var village by rememberSaveable { mutableStateOf("") }
    var rembugId by rememberSaveable { mutableStateOf("") }
    var rembugName by rememberSaveable { mutableStateOf("") }
    var memberId by rememberSaveable { mutableStateOf("") }
    var memberName by rememberSaveable { mutableStateOf("") }
    var memberCode by rememberSaveable { mutableStateOf("") }

    var transactionDate by rememberSaveable { mutableStateOf(startOfDayMillis(System.currentTimeMillis())) }
    var transferDate by rememberSaveable { mutableStateOf(startOfDayMillis(System.currentTimeMillis())) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var photoPath by rememberSaveable { mutableStateOf("") }
    var uploadNow by rememberSaveable { mutableStateOf(true) }

    var picker by remember { mutableStateOf<ProofPicker?>(null) }
    var showTransactionPicker by remember { mutableStateOf(false) }
    var showTransferPicker by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val villages = remember(rembugList) {
        rembugList.map { it.village.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val rembugOptions = remember(rembugList, village) {
        if (village.isBlank()) rembugList else rembugList.filter { it.village.trim().equals(village, true) }
    }
    val memberOptions = remember(members, rembugId, rembugName) {
        members.filter { member ->
            (rembugId.isNotBlank() && member.rembugId == rembugId) ||
                (rembugId.isBlank() && rembugName.isNotBlank() &&
                    member.rembugName.equals(rembugName, ignoreCase = true))
        }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photoPath = pendingCameraFile?.absolutePath.orEmpty()
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            copyUriToProofFile(context, uri)?.let { photoPath = it.absolutePath }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val amountDigits = amountText.filter(Char::isDigit)
    val amountValue = amountDigits.toLongOrNull() ?: 0L
    val nominalMissing = amountValue <= 0L
    val photoMissing = photoPath.isBlank()
    var showRequiredErrors by remember { mutableStateOf(false) }

    val saveProof: () -> Unit = save@{
        if (nominalMissing || photoMissing) {
            showRequiredErrors = true
            return@save
        }
        val id = "tp_" + UUID.randomUUID().toString().take(12)
        val proof = TransferProof(
            id = id,
            village = village,
            rembugName = rembugName,
            memberId = memberId,
            memberCode = memberCode,
            memberName = memberName,
            transactionDateMillis = transactionDate,
            transferDateMillis = transferDate,
            amount = amountValue,
            notes = notes.trim(),
            photoPath = photoPath,
            createdBy = activeAccount.displayName
        )
        onSave(proof, uploadNow)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Bukti Transfer Baru",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Lengkapi data bukti transfer. Kolom bertanda * wajib diisi, geser untuk melihat semua kolom.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // STEP 1, DESA
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProofStepLabel(number = "1", title = "Desa")
                ProofFormField(
                    icon = Icons.Filled.LocationOn,
                    value = village,
                    placeholder = "Pilih desa",
                    onClick = { picker = ProofPicker.VILLAGE },
                    modifier = Modifier.testTag("proof_field_village")
                )
            }

            // STEP 2, REMBUG
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProofStepLabel(number = "2", title = "Rembug")
                ProofFormField(
                    icon = Icons.Filled.Groups,
                    value = rembugName,
                    placeholder = "Pilih rembug (${rembugOptions.size} tersedia)",
                    onClick = { picker = ProofPicker.REMBUG },
                    modifier = Modifier.testTag("proof_field_rembug")
                )
            }

            // STEP 3, ANGGOTA
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProofStepLabel(number = "3", title = "Anggota")
                ProofFormField(
                    icon = Icons.Filled.Person,
                    value = memberName,
                    placeholder = if (rembugName.isBlank()) {
                        "Pilih rembug terlebih dahulu"
                    } else {
                        "Pilih anggota (${memberOptions.size} tersedia)"
                    },
                    onClick = { if (rembugName.isNotBlank()) picker = ProofPicker.MEMBER },
                    modifier = Modifier.testTag("proof_field_member")
                )
            }

            // STEP 4, TANGGAL TRANSAKSI
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProofStepLabel(number = "4", title = "Tanggal Transaksi")
                ProofFormField(
                    icon = Icons.Filled.CalendarMonth,
                    value = formatShortDate(transactionDate),
                    placeholder = "Pilih tanggal",
                    onClick = { showTransactionPicker = true }
                )
            }

            // STEP 5, TANGGAL TRANSFER
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProofStepLabel(number = "5", title = "Tanggal Transfer")
                ProofFormField(
                    icon = Icons.Filled.CalendarMonth,
                    value = formatShortDate(transferDate),
                    placeholder = "Pilih tanggal",
                    onClick = { showTransferPicker = true }
                )
            }

            // STEP 6, NOMINAL (WAJIB)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProofStepLabel(number = "6", title = "Nominal Transfer", required = true)
                OutlinedTextField(
                    value = if (amountDigits.isBlank()) "" else formatThousandsInput(amountDigits),
                    onValueChange = {
                        amountText = it.filter(Char::isDigit)
                        if (showRequiredErrors) showRequiredErrors = false
                    },
                    label = { Text("Nominal transfer") },
                    prefix = { Text("Rp") },
                    isError = showRequiredErrors && nominalMissing,
                    supportingText = if (showRequiredErrors && nominalMissing) {
                        { Text("Nominal transfer wajib diisi") }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("proof_field_amount")
                )
            }

            // CATATAN (OPSIONAL)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProofStepLabel(number = "7", title = "Catatan (opsional)")
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan tambahan") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // STEP 8, FOTO (WAJIB)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProofStepLabel(number = "8", title = "Bukti Transfer (foto)", required = true)

                photoPath.takeIf { it.isNotBlank() }?.let { path ->
                    val bitmap = remember(path) {
                        runCatching { BitmapFactory.decodeFile(path) }.getOrNull()?.asImageBitmap()
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Bukti transfer",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val file = createProofFile(context)
                            pendingCameraFile = file
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )
                            takePicture.launch(uri)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("proof_photo_camera")
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Kamera")
                    }
                    OutlinedButton(
                        onClick = { pickImage.launch("image/*") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("proof_photo_gallery")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Galeri")
                    }
                }

                if (showRequiredErrors && photoMissing) {
                    Text(
                        text = "Foto bukti transfer wajib dilampirkan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = "Foto akan diunggah ke Google Drive dan link-nya dicatat di sheet DATA BUKTI TRANSFER.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Kirim ke spreadsheet (otomatis saat sinyal tersedia)",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = uploadNow, onCheckedChange = { uploadNow = it })
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) { Text("Batal") }
                Button(
                    onClick = saveProof,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("proof_save_button")
                ) { Text("Simpan") }
            }
        }
    }

    // Picker dialogs
    picker?.let { current ->
        val (title, options) = when (current) {
            ProofPicker.VILLAGE -> "Pilih Desa" to villages
            ProofPicker.REMBUG -> "Pilih Rembug" to rembugOptions.map { it.name }
            ProofPicker.MEMBER -> "Pilih Anggota" to memberOptions.map { it.fullName }
        }
        AlertDialog(
            onDismissRequest = { picker = null },
            title = { Text(title) },
            confirmButton = { TextButton(onClick = { picker = null }) { Text("Tutup") } },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(options) { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when (current) {
                                        ProofPicker.VILLAGE -> {
                                            village = option
                                            rembugId = ""
                                            rembugName = ""
                                            memberId = ""
                                            memberName = ""
                                            memberCode = ""
                                        }
                                        ProofPicker.REMBUG -> {
                                            val rembug = rembugOptions.firstOrNull { it.name == option }
                                            rembugName = option
                                            rembugId = rembug?.id.orEmpty()
                                            if (village.isBlank()) village = rembug?.village.orEmpty()
                                            memberId = ""
                                            memberName = ""
                                            memberCode = ""
                                        }
                                        ProofPicker.MEMBER -> {
                                            val member = memberOptions.firstOrNull { it.fullName == option }
                                            memberName = option
                                            memberId = member?.id.orEmpty()
                                            memberCode = member?.memberCode.orEmpty()
                                            if (rembugName.isBlank()) rembugName = member?.rembugName.orEmpty()
                                            if (village.isBlank()) village = member?.village.orEmpty()
                                        }
                                    }
                                    picker = null
                                }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(option.ifBlank { "-" }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        )
    }

    if (showTransactionPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = transactionDate)
        DatePickerDialog(
            onDismissRequest = { showTransactionPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    transactionDate = state.selectedDateMillis?.let(::utcPickerToLocalDay) ?: transactionDate
                    showTransactionPicker = false
                }) { Text("Pilih") }
            }
        ) { DatePicker(state = state) }
    }

    if (showTransferPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = transferDate)
        DatePickerDialog(
            onDismissRequest = { showTransferPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    transferDate = state.selectedDateMillis?.let(::utcPickerToLocalDay) ?: transferDate
                    showTransferPicker = false
                }) { Text("Pilih") }
            }
        ) { DatePicker(state = state) }
    }
}

private enum class ProofPicker { VILLAGE, REMBUG, MEMBER }

@Composable
private fun RemoteProofRow(
    remote: RemoteBuktiTransfer,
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
                contentDescription = "Bukti transfer ${remote.anggota}",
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
                        remote.tanggalTransaksi.takeIf { it.isNotBlank() },
                        "Petugas: " + remote.petugas.ifBlank { "-" }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRupiah(remote.nominal),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                SyncStatusChip(kind = SyncStatusKind.TERKIRIM)
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ProofStepLabel(
    number: String,
    title: String,
    required: Boolean = false
) {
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
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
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
private fun ProofFormField(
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
            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// --- Helper foto & tanggal ---

private fun createProofFile(context: Context): File {
    val dir = File(context.filesDir, "transfer_proofs")
    if (!dir.exists()) dir.mkdirs()
    return File(dir, "proof_${System.currentTimeMillis()}.jpg")
}

private fun copyUriToProofFile(context: Context, uri: Uri): File? = runCatching {
    val target = createProofFile(context)
    context.contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    target
}.getOrNull()

private fun proofImageModel(proof: TransferProof): Any? {
    if (proof.photoPath.isNotBlank()) {
        val file = File(proof.photoPath)
        if (file.exists()) return file
    }
    val url = proof.photoUrl.trim()
    if (url.isBlank()) return null
    // Convert Google Drive share links to direct image URL for Coil preview
    val driveIdRegex = Regex("""/file/d/([a-zA-Z0-9_-]+)""")
    val match = driveIdRegex.find(url)
    if (match != null) {
        return "https://drive.google.com/uc?export=view&id=${match.groupValues[1]}"
    }
    val idParamRegex = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")
    val idMatch = idParamRegex.find(url)
    if (idMatch != null && url.contains("drive.google.com")) {
        return "https://drive.google.com/uc?export=view&id=${idMatch.groupValues[1]}"
    }
    return url
}

private fun openProofPhoto(context: Context, proof: TransferProof) {
    runCatching {
        if (proof.photoUrl.isNotBlank()) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(proof.photoUrl))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } else if (proof.photoPath.isNotBlank()) {
            val file = File(proof.photoPath)
            if (!file.exists()) return
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            context.startActivity(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "image/jpeg")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            )
        }
    }
}

private fun utcPickerToLocalDay(utcMillis: Long): Long {
    val utc = Calendar.getInstance(Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
        timeInMillis = utcMillis
    }
    val local = Calendar.getInstance().apply {
        clear()
        set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
    }
    return local.timeInMillis
}

private fun formatThousandsInput(digits: String): String {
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

/**
 * Ubah tanggal transaksi dari spreadsheet (mis. "2026-12-27" atau
 * "27/12/2026") menjadi milidetik supaya upload petugas lain juga bisa
 * dikelompokkan per tanggal.
 */
private fun proofDayMillis(raw: String): Long {
    val text = raw.trim()
    if (text.isBlank()) return 0L
    val patterns = listOf(
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd",
        "dd/MM/yyyy HH:mm",
        "dd/MM/yyyy",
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

private fun remoteProofToTransferProof(remote: RemoteBuktiTransfer): TransferProof {
    return TransferProof(
        id = remote.id,
        village = remote.desa,
        rembugName = remote.rembug,
        memberId = "",
        memberCode = remote.kodeAnggota,
        memberName = remote.anggota,
        transactionDateMillis = proofDayMillis(remote.tanggalTransaksi),
        transferDateMillis = proofDayMillis(remote.tanggalTransfer),
        amount = remote.nominal,
        notes = remote.catatan,
        photoPath = "",
        photoUrl = remote.fotoUrl,
        createdBy = remote.petugas,
        syncPending = false,
        createdAtMillis = proofDayMillis(remote.tanggalInput),
        updatedAtMillis = 0L
    )
}