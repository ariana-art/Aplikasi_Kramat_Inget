package com.example.monitoring.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoring.data.MonitoringDatabase
import com.example.monitoring.data.MonitoringForm
import com.example.monitoring.data.MonitoringRepository
import com.example.monitoring.pdf.ImportResult
import com.example.monitoring.pdf.PdfPrintAndIoManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    FORMULIR,
    PREVIEW,
    ARSIP
}

enum class ArchiveFilter(val label: String) {
    SEMUA("Semua"),
    SIAP_CETAK("Siap Cetak"),
    DRAFT("Draft"),
    PERLU_PERHATIAN("Perlu Perhatian")
}

enum class DocPhotoSlot(val key: String, val label: String) {
    RUMAH("rumah", "Foto Rumah / Tempat Usaha"),
    USAHA("usaha", "Foto Usaha / Kegiatan"),
    ASET("aset", "Foto Barang / Aset (Jika Ada)"),
    LAIN("lain", "Dokumen Pendukung Lainnya")
}

enum class SignerRole(val title: String) {
    PETUGAS("Petugas Lapangan"),
    CABANG("Manajer Cabang"),
    REGIONAL("Manajer Regional (Jika Diperlukan)")
}

data class MonitoringUiState(
    val activeTab: AppTab = AppTab.FORMULIR,
    val currentForm: MonitoringForm = MonitoringForm(
        tanggalKunjungan = MonitoringForm.todayFormatted(),
        waktuKunjungan = MonitoringForm.nowTimeFormatted()
    ),
    val isDirty: Boolean = false,
    val includePhotoPage: Boolean = true,
    val previewPages: List<Bitmap> = emptyList(),
    val isRenderingPreview: Boolean = false,
    val isBusy: Boolean = false,
    val searchQuery: String = "",
    val archiveFilter: ArchiveFilter = ArchiveFilter.SEMUA,
    val savedForms: List<MonitoringForm> = emptyList(),
    val showExternalPdfDialog: Boolean = false,
    val formResetToken: Int = 0
)

class MonitoringViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MonitoringRepository(
        dao = MonitoringDatabase.getInstance(application).monitoringFormDao(),
        appContext = application
    )

    private val _state = MutableStateFlow(MonitoringUiState())
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<MonitoringUiState> = combine(
        _state,
        repo.allForms
    ) { state, forms ->
        state.copy(savedForms = forms)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _state.value
    )

    fun selectTab(tab: AppTab) {
        _state.update { it.copy(activeTab = tab) }
        if (tab == AppTab.PREVIEW) {
            refreshPreview()
        }
    }

    fun updateForm(transform: (MonitoringForm) -> MonitoringForm) {
        _state.update {
            it.copy(
                currentForm = transform(it.currentForm),
                isDirty = true
            )
        }
    }

    fun setIncludePhotoPage(include: Boolean) {
        _state.update { it.copy(includePhotoPage = include) }
        if (_state.value.activeTab == AppTab.PREVIEW) {
            refreshPreview()
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setArchiveFilter(filter: ArchiveFilter) {
        _state.update { it.copy(archiveFilter = filter) }
    }

    fun dismissExternalPdfDialog() {
        _state.update { it.copy(showExternalPdfDialog = false) }
    }

    fun saveCurrentForm(onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val form = _state.value.currentForm
            val newId = repo.saveForm(form)
            _state.update {
                it.copy(
                    currentForm = it.currentForm.copy(id = newId, updatedAt = System.currentTimeMillis()),
                    isDirty = false,
                    isBusy = false
                )
            }
            _events.tryEmit("Formulir berhasil disimpan ke arsip")
            onSaved?.invoke(newId)
        }
    }

    fun openFormForEdit(form: MonitoringForm) {
        _state.update {
            it.copy(
                currentForm = form,
                isDirty = false,
                activeTab = AppTab.FORMULIR,
                formResetToken = it.formResetToken + 1
            )
        }
    }

    fun openFormForPreview(form: MonitoringForm) {
        _state.update {
            it.copy(
                currentForm = form,
                isDirty = false,
                activeTab = AppTab.PREVIEW
            )
        }
        refreshPreview(form)
    }

    fun startNewBlankForm(withTodayDefaults: Boolean = true) {
        _state.update {
            it.copy(
                currentForm = MonitoringForm(
                    tanggalKunjungan = if (withTodayDefaults) MonitoringForm.todayFormatted() else "",
                    waktuKunjungan = if (withTodayDefaults) MonitoringForm.nowTimeFormatted() else ""
                ),
                isDirty = false,
                activeTab = AppTab.FORMULIR,
                formResetToken = it.formResetToken + 1
            )
        }
    }

    fun openBlankTemplatePreview() {
        val blank = MonitoringForm()
        _state.update {
            it.copy(
                currentForm = blank,
                isDirty = false,
                activeTab = AppTab.PREVIEW
            )
        }
        refreshPreview(blank)
    }

    fun duplicateForm(form: MonitoringForm) {
        viewModelScope.launch {
            val copy = form.copy(
                id = 0L,
                namaAnggota = if (form.namaAnggota.isNotBlank()) "${form.namaAnggota} (Salinan)" else "Salinan",
                updatedAt = System.currentTimeMillis()
            )
            repo.saveForm(copy)
            _events.tryEmit("Formulir berhasil diduplikat")
        }
    }

    fun deleteForm(form: MonitoringForm) {
        viewModelScope.launch {
            repo.deleteForm(form.id)
            if (_state.value.currentForm.id == form.id) {
                _state.update { it.copy(currentForm = it.currentForm.copy(id = 0L), isDirty = true) }
            }
            _events.tryEmit("Formulir dihapus dari arsip")
        }
    }

    fun attachPhoto(slot: DocPhotoSlot, uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val path = repo.copyPickedPhotoToInternal(uri, slot.key)
            if (path != null) {
                _state.update { st ->
                    val old = st.currentForm
                    val updated = when (slot) {
                        DocPhotoSlot.RUMAH -> {
                            repo.deletePhotoFileIfInternal(old.docFotoRumahPath)
                            old.copy(docFotoRumah = true, docFotoRumahPath = path)
                        }
                        DocPhotoSlot.USAHA -> {
                            repo.deletePhotoFileIfInternal(old.docFotoUsahaPath)
                            old.copy(docFotoUsaha = true, docFotoUsahaPath = path)
                        }
                        DocPhotoSlot.ASET -> {
                            repo.deletePhotoFileIfInternal(old.docFotoAsetPath)
                            old.copy(docFotoAset = true, docFotoAsetPath = path)
                        }
                        DocPhotoSlot.LAIN -> {
                            repo.deletePhotoFileIfInternal(old.docPendukungLainPath)
                            old.copy(docPendukungLain = true, docPendukungLainPath = path)
                        }
                    }
                    st.copy(currentForm = updated, isDirty = true, isBusy = false)
                }
                _events.tryEmit("Foto ditambahkan ke ${slot.label}")
            } else {
                _state.update { it.copy(isBusy = false) }
                _events.tryEmit("Gagal memuat foto yang dipilih")
            }
        }
    }

    fun removePhoto(slot: DocPhotoSlot) {
        _state.update { st ->
            val old = st.currentForm
            val updated = when (slot) {
                DocPhotoSlot.RUMAH -> {
                    repo.deletePhotoFileIfInternal(old.docFotoRumahPath)
                    old.copy(docFotoRumahPath = "")
                }
                DocPhotoSlot.USAHA -> {
                    repo.deletePhotoFileIfInternal(old.docFotoUsahaPath)
                    old.copy(docFotoUsahaPath = "")
                }
                DocPhotoSlot.ASET -> {
                    repo.deletePhotoFileIfInternal(old.docFotoAsetPath)
                    old.copy(docFotoAsetPath = "")
                }
                DocPhotoSlot.LAIN -> {
                    repo.deletePhotoFileIfInternal(old.docPendukungLainPath)
                    old.copy(docPendukungLainPath = "")
                }
            }
            st.copy(currentForm = updated, isDirty = true)
        }
    }

    fun saveSignature(role: SignerRole, strokeData: String, signerName: String) {
        val today = MonitoringForm.todayFormatted()
        updateForm { form ->
            when (role) {
                SignerRole.PETUGAS -> form.copy(
                    ttdPetugasData = strokeData,
                    ttdPetugasNama = signerName.trim(),
                    ttdPetugasTanggal = form.ttdPetugasTanggal.ifBlank { today }
                )
                SignerRole.CABANG -> form.copy(
                    ttdCabangData = strokeData,
                    ttdCabangNama = signerName.trim(),
                    ttdCabangTanggal = form.ttdCabangTanggal.ifBlank { today }
                )
                SignerRole.REGIONAL -> form.copy(
                    ttdRegionalData = strokeData,
                    ttdRegionalNama = signerName.trim(),
                    ttdRegionalTanggal = form.ttdRegionalTanggal.ifBlank { today }
                )
            }
        }
    }

    fun refreshPreview(overrideForm: MonitoringForm? = null) {
        val targetForm = overrideForm ?: _state.value.currentForm
        val includePhotos = _state.value.includePhotoPage
        viewModelScope.launch {
            _state.update { it.copy(isRenderingPreview = true) }
            val pages = PdfPrintAndIoManager.renderPreviewPages(
                context = getApplication(),
                form = targetForm,
                includePhotoPage = includePhotos
            )
            _state.update { old ->
                old.copy(
                    previewPages = pages,
                    isRenderingPreview = false
                )
            }
        }
    }

    fun exportPdfToUri(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val ok = PdfPrintAndIoManager.writePdfToUri(
                context = getApplication(),
                uri = uri,
                form = _state.value.currentForm,
                includePhotoPage = _state.value.includePhotoPage
            )
            _state.update { it.copy(isBusy = false) }
            _events.tryEmit(if (ok) "PDF berhasil disimpan" else "Gagal menyimpan file PDF")
        }
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val ok = PdfPrintAndIoManager.writeJsonToUri(
                context = getApplication(),
                uri = uri,
                form = _state.value.currentForm
            )
            _state.update { it.copy(isBusy = false) }
            _events.tryEmit(if (ok) "Backup JSON berhasil disimpan" else "Gagal menyimpan backup JSON")
        }
    }

    fun importFileFromUri(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            when (val res = PdfPrintAndIoManager.importFromUri(getApplication(), uri)) {
                is ImportResult.Success -> {
                    val savedId = repo.saveForm(res.form)
                    val loaded = res.form.copy(id = savedId, updatedAt = System.currentTimeMillis())
                    _state.update {
                        it.copy(
                            currentForm = loaded,
                            isDirty = false,
                            isBusy = false,
                            activeTab = AppTab.FORMULIR,
                            formResetToken = it.formResetToken + 1
                        )
                    }
                    _events.tryEmit("Berhasil import dari ${res.sourceType}")
                }
                is ImportResult.ExternalPdfNoData -> {
                    _state.update { it.copy(isBusy = false, showExternalPdfDialog = true) }
                }
                is ImportResult.Error -> {
                    _state.update { it.copy(isBusy = false) }
                    _events.tryEmit(res.message)
                }
            }
        }
    }

    fun shareCurrentPdf() {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val ok = PdfPrintAndIoManager.sharePdf(
                context = getApplication(),
                form = _state.value.currentForm,
                includePhotoPage = _state.value.includePhotoPage
            )
            _state.update { it.copy(isBusy = false) }
            if (!ok) _events.tryEmit("Gagal membagikan file PDF")
        }
    }

    fun printCurrentForm() {
        val ok = PdfPrintAndIoManager.printForm(
            context = getApplication(),
            form = _state.value.currentForm,
            includePhotoPage = _state.value.includePhotoPage
        )
        if (!ok) {
            _events.tryEmit("Tidak dapat membuka layanan cetak pada perangkat ini")
        }
    }
}
