package com.example.monitoring.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.monitoring.data.KemampuanBayar
import com.example.monitoring.data.KesesuaianPembiayaan
import com.example.monitoring.data.KondisiUsaha
import com.example.monitoring.data.MonitoringForm
import com.example.monitoring.ui.DocPhotoSlot
import com.example.monitoring.ui.SignerRole
import com.example.monitoring.ui.components.BlueprintSectionCard
import com.example.monitoring.ui.components.MonCheckboxRow
import com.example.monitoring.ui.components.MonChoiceChipGroup
import com.example.monitoring.ui.components.MonCurrencyField
import com.example.monitoring.ui.components.MonDateField
import com.example.monitoring.ui.components.MonTextField
import com.example.monitoring.ui.components.MonTimeField
import com.example.monitoring.ui.components.QuickSuggestionChips
import com.example.monitoring.ui.components.SignaturePadDialog
import com.example.monitoring.ui.components.SignaturePreviewBox
import com.example.monitoring.ui.theme.AmberWarn
import com.example.monitoring.ui.theme.CrimsonAlert
import com.example.monitoring.ui.theme.EmeraldOk
import com.example.monitoring.ui.theme.EmeraldSoft
import com.example.monitoring.ui.theme.RoyalBlue
import com.example.monitoring.ui.theme.RoyalBlueDark
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun FormInputScreen(
    form: MonitoringForm,
    isDirty: Boolean,
    isBusy: Boolean,
    onUpdateForm: ((MonitoringForm) -> MonitoringForm) -> Unit,
    onSaveDraft: () -> Unit,
    onPreviewPdf: () -> Unit,
    onImportClick: () -> Unit,
    onResetClick: () -> Unit,
    onAttachPhoto: (DocPhotoSlot, android.net.Uri) -> Unit,
    onRemovePhoto: (DocPhotoSlot) -> Unit,
    onSaveSignature: (SignerRole, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var activePhotoSlot by remember { mutableStateOf<DocPhotoSlot?>(null) }
    var activeSignerRole by remember { mutableStateOf<SignerRole?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = activePhotoSlot
        activePhotoSlot = null
        if (uri != null && slot != null) {
            onAttachPhoto(slot, uri)
        }
    }

    val launchPhotoPicker: (DocPhotoSlot) -> Unit = { slot ->
        activePhotoSlot = slot
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Item 0: Official Blueprint Banner Header
            item(key = "header") {
                Column(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FormHeaderBanner(
                        form = form,
                        isDirty = isDirty,
                        onImportClick = onImportClick,
                        onResetClick = onResetClick
                    )
                    SectionJumpStrip(
                        form = form,
                        onJump = { index ->
                            scope.launch { listState.animateScrollToItem(index) }
                        }
                    )
                }
            }

            // Item 1: A. DATA ANGGOTA
            item(key = "section_a") {
                BlueprintSectionCard(
                    title = "A. DATA ANGGOTA",
                    isComplete = form.isSectionAComplete,
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    MonTextField(
                        value = form.namaAnggota,
                        onValueChange = { v -> onUpdateForm { it.copy(namaAnggota = v) } },
                        label = "Nama Anggota",
                        placeholder = "Nama lengkap sesuai KTP",
                        testTag = "nama_anggota_input"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MonTextField(
                            value = form.noAnggota,
                            onValueChange = { v -> onUpdateForm { it.copy(noAnggota = v) } },
                            label = "No. Anggota",
                            placeholder = "AGT-001",
                            useMonospace = true,
                            modifier = Modifier.weight(1f),
                            testTag = "no_anggota_input"
                        )
                        MonTextField(
                            value = form.noPembiayaan,
                            onValueChange = { v -> onUpdateForm { it.copy(noPembiayaan = v) } },
                            label = "No. Pembiayaan",
                            placeholder = "PMB-2026-001",
                            useMonospace = true,
                            modifier = Modifier.weight(1f),
                            testTag = "no_pembiayaan_input"
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonTextField(
                            value = form.jenisPembiayaan,
                            onValueChange = { v -> onUpdateForm { it.copy(jenisPembiayaan = v) } },
                            label = "Jenis Pembiayaan",
                            placeholder = "Cth. Murabahah / Musyarakah",
                            testTag = "jenis_pembiayaan_input"
                        )
                        QuickSuggestionChips(
                            suggestions = listOf("Murabahah", "Musyarakah", "Mudharabah", "Ijarah", "Qardh"),
                            selectedValue = form.jenisPembiayaan,
                            onPick = { picked -> onUpdateForm { it.copy(jenisPembiayaan = picked) } }
                        )
                    }
                    MonCurrencyField(
                        rawDigits = form.plafonPembiayaan,
                        onDigitsChange = { d -> onUpdateForm { it.copy(plafonPembiayaan = d) } },
                        label = "Plafon Pembiayaan",
                        testTag = "plafon_input"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MonDateField(
                            value = form.tanggalAkad,
                            onValueChange = { v -> onUpdateForm { it.copy(tanggalAkad = v) } },
                            label = "Tanggal Akad",
                            modifier = Modifier.weight(1.3f),
                            testTag = "tanggal_akad_input"
                        )
                        MonTextField(
                            value = form.tenorBulan,
                            onValueChange = { v ->
                                onUpdateForm { it.copy(tenorBulan = v.filter { ch -> ch.isDigit() }.take(3)) }
                            },
                            label = "Tenor",
                            placeholder = "12",
                            suffixText = "Bulan",
                            keyboardType = KeyboardType.Number,
                            useMonospace = true,
                            modifier = Modifier.weight(0.9f),
                            testTag = "tenor_input"
                        )
                    }
                    MonDateField(
                        value = form.tanggalPencairan,
                        onValueChange = { v -> onUpdateForm { it.copy(tanggalPencairan = v) } },
                        label = "Tanggal Pencairan",
                        testTag = "tanggal_pencairan_input"
                    )
                }
            }

            // Item 2: B. DATA KUNJUNGAN
            item(key = "section_b") {
                BlueprintSectionCard(
                    title = "B. DATA KUNJUNGAN",
                    isComplete = form.isSectionBComplete,
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MonDateField(
                            value = form.tanggalKunjungan,
                            onValueChange = { v -> onUpdateForm { it.copy(tanggalKunjungan = v) } },
                            label = "Tanggal Kunjungan",
                            modifier = Modifier.weight(1f),
                            testTag = "tanggal_kunjungan_input"
                        )
                        MonTimeField(
                            value = form.waktuKunjungan,
                            onValueChange = { v -> onUpdateForm { it.copy(waktuKunjungan = v) } },
                            label = "Waktu Kunjungan",
                            modifier = Modifier.weight(1f),
                            testTag = "waktu_kunjungan_input"
                        )
                    }
                    MonTextField(
                        value = form.petugasLapangan,
                        onValueChange = { v -> onUpdateForm { it.copy(petugasLapangan = v) } },
                        label = "Petugas Lapangan",
                        placeholder = "Nama petugas monitoring",
                        testTag = "petugas_lapangan_input"
                    )
                    Text(
                        text = "Metode Kunjungan",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonCheckboxRow(
                            label = "Rumah",
                            checked = form.metodeRumah,
                            onCheckedChange = { c -> onUpdateForm { it.copy(metodeRumah = c) } },
                            testTag = "metode_rumah_cb"
                        )
                        MonCheckboxRow(
                            label = "Tempat Usaha",
                            checked = form.metodeTempatUsaha,
                            onCheckedChange = { c -> onUpdateForm { it.copy(metodeTempatUsaha = c) } },
                            testTag = "metode_usaha_cb"
                        )
                        MonCheckboxRow(
                            label = "Lainnya",
                            checked = form.metodeLainnya,
                            onCheckedChange = { c -> onUpdateForm { it.copy(metodeLainnya = c) } },
                            testTag = "metode_lainnya_cb"
                        )
                        AnimatedVisibility(visible = form.metodeLainnya) {
                            MonTextField(
                                value = form.metodeLainnyaText,
                                onValueChange = { v -> onUpdateForm { it.copy(metodeLainnyaText = v) } },
                                label = "Keterangan Metode Lainnya",
                                placeholder = "Cth. Telepon / Video Call / Kantor Cabang"
                            )
                        }
                    }
                    MonTextField(
                        value = form.alamatKunjungan,
                        onValueChange = { v -> onUpdateForm { it.copy(alamatKunjungan = v) } },
                        label = "Alamat Kunjungan",
                        placeholder = "Alamat lengkap lokasi kunjungan",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3,
                        testTag = "alamat_kunjungan_input"
                    )
                    MonTextField(
                        value = form.namaYangDitemui,
                        onValueChange = { v -> onUpdateForm { it.copy(namaYangDitemui = v) } },
                        label = "Nama yang Ditemui",
                        placeholder = "Nama penerima kunjungan",
                        testTag = "nama_ditemui_input"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonTextField(
                            value = form.hubunganDenganAnggota,
                            onValueChange = { v -> onUpdateForm { it.copy(hubunganDenganAnggota = v) } },
                            label = "Hubungan dengan Anggota",
                            placeholder = "Cth. Anggota Sendiri / Suami / Istri",
                            testTag = "hubungan_anggota_input"
                        )
                        QuickSuggestionChips(
                            suggestions = listOf("Anggota Sendiri", "Suami", "Istri", "Orang Tua", "Anak", "Karyawan"),
                            selectedValue = form.hubunganDenganAnggota,
                            onPick = { picked -> onUpdateForm { it.copy(hubunganDenganAnggota = picked) } }
                        )
                    }
                }
            }

            // Item 3: C. HASIL MONITORING
            item(key = "section_c") {
                BlueprintSectionCard(
                    title = "C. HASIL MONITORING",
                    isComplete = form.isSectionCComplete,
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    // C1
                    Text(
                        text = "1. Kesesuaian penggunaan pembiayaan dengan tujuan",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MonChoiceChipGroup(
                        options = KesesuaianPembiayaan.entries.map { it to it.label },
                        selected = form.kesesuaian,
                        onSelect = { sel -> onUpdateForm { it.copy(kesesuaian = sel) } },
                        accentColorForOption = { opt ->
                            when (opt) {
                                KesesuaianPembiayaan.SESUAI -> EmeraldOk
                                KesesuaianPembiayaan.SEBAGIAN_SESUAI -> AmberWarn
                                KesesuaianPembiayaan.TIDAK_SESUAI -> CrimsonAlert
                            }
                        }
                    )
                    MonTextField(
                        value = form.kesesuaianUraian,
                        onValueChange = { v -> onUpdateForm { it.copy(kesesuaianUraian = v) } },
                        label = "Uraian Kesesuaian",
                        placeholder = "Jelaskan kesesuaian penggunaan dana…",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // C2
                    Text(
                        text = "2. Kondisi Usaha / Pekerjaan Anggota",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MonChoiceChipGroup(
                        options = KondisiUsaha.entries.map { it to it.label },
                        selected = form.kondisiUsaha,
                        onSelect = { sel -> onUpdateForm { it.copy(kondisiUsaha = sel) } },
                        accentColorForOption = { opt ->
                            when (opt) {
                                KondisiUsaha.BAIK -> EmeraldOk
                                KondisiUsaha.CUKUP -> RoyalBlue
                                KondisiUsaha.KURANG -> AmberWarn
                                KondisiUsaha.TIDAK_ADA_USAHA -> CrimsonAlert
                            }
                        }
                    )
                    MonTextField(
                        value = form.kondisiUsahaUraian,
                        onValueChange = { v -> onUpdateForm { it.copy(kondisiUsahaUraian = v) } },
                        label = "Uraian Kondisi Usaha",
                        placeholder = "Omzet, stok, operasional, atau kendala…",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // C3
                    Text(
                        text = "3. Kemampuan Anggota dalam membayar angsuran",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MonChoiceChipGroup(
                        options = KemampuanBayar.entries.map { it to it.label },
                        selected = form.kemampuanBayar,
                        onSelect = { sel -> onUpdateForm { it.copy(kemampuanBayar = sel) } },
                        accentColorForOption = { opt ->
                            when (opt) {
                                KemampuanBayar.LANCAR -> EmeraldOk
                                KemampuanBayar.TERDAPAT_KENDALA -> AmberWarn
                                KemampuanBayar.TIDAK_MAMPU -> CrimsonAlert
                            }
                        }
                    )
                    MonTextField(
                        value = form.kemampuanBayarUraian,
                        onValueChange = { v -> onUpdateForm { it.copy(kemampuanBayarUraian = v) } },
                        label = "Uraian Kemampuan Bayar",
                        placeholder = "Riwayat angsuran & arus kas…",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // C4
                    Text(
                        text = "4. Temuan / Catatan Lain",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MonTextField(
                        value = form.temuanLain,
                        onValueChange = { v -> onUpdateForm { it.copy(temuanLain = v) } },
                        label = "Temuan / Catatan Lain",
                        placeholder = "Catat temuan penting lainnya di lapangan…",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6
                    )
                }
            }

            // Item 4: D. DOKUMENTASI (Checklist)
            item(key = "section_d") {
                BlueprintSectionCard(
                    title = "D. DOKUMENTASI (Checklist)",
                    isComplete = form.isSectionDComplete,
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    Text(
                        text = "Centang bukti dokumentasi. Anda juga dapat melampirkan foto untuk dicetak rapi di Halaman 2 (Lampiran).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DocChecklistItem(
                        slot = DocPhotoSlot.RUMAH,
                        checked = form.docFotoRumah,
                        photoPath = form.docFotoRumahPath,
                        onCheckedChange = { c -> onUpdateForm { it.copy(docFotoRumah = c) } },
                        onPickPhoto = { launchPhotoPicker(DocPhotoSlot.RUMAH) },
                        onRemovePhoto = { onRemovePhoto(DocPhotoSlot.RUMAH) }
                    )
                    DocChecklistItem(
                        slot = DocPhotoSlot.USAHA,
                        checked = form.docFotoUsaha,
                        photoPath = form.docFotoUsahaPath,
                        onCheckedChange = { c -> onUpdateForm { it.copy(docFotoUsaha = c) } },
                        onPickPhoto = { launchPhotoPicker(DocPhotoSlot.USAHA) },
                        onRemovePhoto = { onRemovePhoto(DocPhotoSlot.USAHA) }
                    )
                    DocChecklistItem(
                        slot = DocPhotoSlot.ASET,
                        checked = form.docFotoAset,
                        photoPath = form.docFotoAsetPath,
                        onCheckedChange = { c -> onUpdateForm { it.copy(docFotoAset = c) } },
                        onPickPhoto = { launchPhotoPicker(DocPhotoSlot.ASET) },
                        onRemovePhoto = { onRemovePhoto(DocPhotoSlot.ASET) }
                    )
                    DocChecklistItem(
                        slot = DocPhotoSlot.LAIN,
                        checked = form.docPendukungLain,
                        photoPath = form.docPendukungLainPath,
                        onCheckedChange = { c -> onUpdateForm { it.copy(docPendukungLain = c) } },
                        onPickPhoto = { launchPhotoPicker(DocPhotoSlot.LAIN) },
                        onRemovePhoto = { onRemovePhoto(DocPhotoSlot.LAIN) }
                    )

                    MonTextField(
                        value = form.docCatatan,
                        onValueChange = { v -> onUpdateForm { it.copy(docCatatan = v) } },
                        label = "Catatan Dokumentasi",
                        placeholder = "Catatan tambahan mengenai foto atau dokumen…",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6
                    )
                }
            }

            // Item 5: E. TINDAK LANJUT
            item(key = "section_e") {
                BlueprintSectionCard(
                    title = "E. TINDAK LANJUT",
                    isComplete = form.isSectionEComplete,
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    Text(
                        text = "Rekomendasi Tindak Lanjut",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonCheckboxRow(
                            label = "Tidak Ada Tindak Lanjut",
                            checked = form.rekTidakAda,
                            onCheckedChange = { c -> onUpdateForm { it.copy(rekTidakAda = c) } },
                            testTag = "rek_tidak_ada_cb"
                        )
                        MonCheckboxRow(
                            label = "Peningkatan / Edukasi",
                            checked = form.rekEdukasi,
                            onCheckedChange = { c -> onUpdateForm { it.copy(rekEdukasi = c) } }
                        )
                        MonCheckboxRow(
                            label = "Pendampingan Usaha",
                            checked = form.rekPendampingan,
                            onCheckedChange = { c -> onUpdateForm { it.copy(rekPendampingan = c) } }
                        )
                        MonCheckboxRow(
                            label = "Restrukturisasi (Usulan)",
                            checked = form.rekRestrukturisasi,
                            onCheckedChange = { c -> onUpdateForm { it.copy(rekRestrukturisasi = c) } }
                        )
                        MonCheckboxRow(
                            label = "Lainnya",
                            checked = form.rekLainnya,
                            onCheckedChange = { c -> onUpdateForm { it.copy(rekLainnya = c) } }
                        )
                        AnimatedVisibility(visible = form.rekLainnya) {
                            MonTextField(
                                value = form.rekLainnyaText,
                                onValueChange = { v -> onUpdateForm { it.copy(rekLainnyaText = v) } },
                                label = "Sebutkan Rekomendasi Lainnya",
                                placeholder = "Isi rekomendasi lainnya…"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MonTextField(
                            value = form.targetTindakLanjut,
                            onValueChange = { v -> onUpdateForm { it.copy(targetTindakLanjut = v) } },
                            label = "Target Tindak Lanjut",
                            placeholder = "Cth. Kunjungan ulang",
                            modifier = Modifier.weight(1f)
                        )
                        MonDateField(
                            value = form.tanggalTindakLanjut,
                            onValueChange = { v -> onUpdateForm { it.copy(tanggalTindakLanjut = v) } },
                            label = "Tanggal Tindak Lanjut",
                            modifier = Modifier.weight(1f),
                            testTag = "tanggal_tindak_lanjut_input"
                        )
                    }

                    MonTextField(
                        value = form.uraianTindakLanjut,
                        onValueChange = { v -> onUpdateForm { it.copy(uraianTindakLanjut = v) } },
                        label = "Uraian Tindak Lanjut",
                        placeholder = "Langkah konkret, PIC, dan jadwal evaluasi…",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6
                    )
                }
            }

            // Item 6: Tanda Tangan
            item(key = "section_sig") {
                BlueprintSectionCard(
                    title = "TANDA TANGAN PENGESAHAN",
                    isComplete = form.ttdPetugasData.isNotBlank(),
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    SignaturePreviewBox(
                        title = "Petugas Lapangan",
                        signatureData = form.ttdPetugasData,
                        signerName = form.ttdPetugasNama.ifBlank { form.petugasLapangan },
                        dateText = form.ttdPetugasTanggal,
                        onEditSignature = { activeSignerRole = SignerRole.PETUGAS },
                        onDateChange = { v -> onUpdateForm { it.copy(ttdPetugasTanggal = v) } },
                        testTag = "sig_petugas_btn"
                    )
                    SignaturePreviewBox(
                        title = "Manajer Cabang",
                        signatureData = form.ttdCabangData,
                        signerName = form.ttdCabangNama,
                        dateText = form.ttdCabangTanggal,
                        onEditSignature = { activeSignerRole = SignerRole.CABANG },
                        onDateChange = { v -> onUpdateForm { it.copy(ttdCabangTanggal = v) } },
                        testTag = "sig_cabang_btn"
                    )
                    SignaturePreviewBox(
                        title = "Manajer Regional",
                        subtitle = "(Jika Diperlukan)",
                        signatureData = form.ttdRegionalData,
                        signerName = form.ttdRegionalNama,
                        dateText = form.ttdRegionalTanggal,
                        onEditSignature = { activeSignerRole = SignerRole.REGIONAL },
                        onDateChange = { v -> onUpdateForm { it.copy(ttdRegionalTanggal = v) } },
                        testTag = "sig_regional_btn"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        // Sticky bottom action strip for instant Save / Preview PDF
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onSaveDraft,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_draft_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (form.id > 0L) "Simpan Ulang" else "Simpan Arsip")
                    }
                    Button(
                        onClick = onPreviewPdf,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("preview_pdf_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF & Cetak", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    activeSignerRole?.let { role ->
        val (sigData, sigName) = when (role) {
            SignerRole.PETUGAS -> form.ttdPetugasData to form.ttdPetugasNama.ifBlank { form.petugasLapangan }
            SignerRole.CABANG -> form.ttdCabangData to form.ttdCabangNama
            SignerRole.REGIONAL -> form.ttdRegionalData to form.ttdRegionalNama
        }
        SignaturePadDialog(
            roleTitle = role.title,
            initialSignatureData = sigData,
            initialSignerName = sigName,
            onDismiss = { activeSignerRole = null },
            onSave = { strokeData, name ->
                onSaveSignature(role, strokeData, name)
                activeSignerRole = null
            }
        )
    }
}

@Composable
private fun FormHeaderBanner(
    form: MonitoringForm,
    isDirty: Boolean,
    onImportClick: () -> Unit,
    onResetClick: () -> Unit
) {
    val progress = form.completedSectionsCount / 5f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = RoyalBlue,
        shadowElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(RoyalBlueDark, RoyalBlue, Color(0xFF1A72CC))
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "FORM MONITORING PEMBIAYAAN",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = when {
                                    form.id > 0L && isDirty -> "Edit arsip • Ada perubahan belum disimpan"
                                    form.id > 0L -> "Tersimpan di arsip (#${form.id})"
                                    isDirty -> "Draft baru • Belum disimpan"
                                    else -> "Isi sesuai template PDF untuk cetak persis"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = onImportClick,
                            modifier = Modifier.testTag("header_import_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileUpload,
                                contentDescription = "Import PDF atau JSON",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = onResetClick,
                            modifier = Modifier.testTag("header_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = "Kosongkan formulir",
                                tint = Color.White
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Kelengkapan Bagian: ${form.completedSectionsCount}/5",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        Text(
                            text = if (form.isReadyToPrint) "Siap Cetak" else "Lengkapi A, B, C",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (form.isReadyToPrint) EmeraldSoft else Color.White.copy(alpha = 0.85f)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (form.isReadyToPrint) EmeraldSoft else Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionJumpStrip(
    form: MonitoringForm,
    onJump: (Int) -> Unit
) {
    val items = listOf(
        Triple("A. Anggota", 1, form.isSectionAComplete),
        Triple("B. Kunjungan", 2, form.isSectionBComplete),
        Triple("C. Hasil", 3, form.isSectionCComplete),
        Triple("D. Dokumen", 4, form.isSectionDComplete),
        Triple("E. Tindak Lanjut", 5, form.isSectionEComplete),
        Triple("TTD", 6, form.ttdPetugasData.isNotBlank()),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (label, idx, done) ->
            Surface(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onJump(idx) },
                shape = RoundedCornerShape(10.dp),
                color = if (done) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (done) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (done) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DocChecklistItem(
    slot: DocPhotoSlot,
    checked: Boolean,
    photoPath: String,
    onCheckedChange: (Boolean) -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    val thumb = remember(photoPath) {
        if (photoPath.isBlank() || !File(photoPath).exists()) null
        else runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeFile(photoPath, opts)
        }.getOrNull()
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MonCheckboxRow(
            label = slot.label,
            checked = checked,
            onCheckedChange = onCheckedChange,
            testTag = "doc_cb_${slot.key}",
            trailingContent = {
                TextButton(
                    onClick = onPickPhoto,
                    modifier = Modifier.testTag("attach_photo_${slot.key}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = "Lampirkan foto ${slot.label}",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (thumb != null) "Ganti" else "Foto", style = MaterialTheme.typography.labelMedium)
                }
            }
        )

        if (thumb != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = "Pratinjau ${slot.label}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Foto terlampir",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldOk
                    )
                    Text(
                        text = "Akan ditampilkan di Halaman 2 jika diaktifkan saat cetak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRemovePhoto,
                    modifier = Modifier.testTag("remove_photo_${slot.key}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus foto ${slot.label}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
