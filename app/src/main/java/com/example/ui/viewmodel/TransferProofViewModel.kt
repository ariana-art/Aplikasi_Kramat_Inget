package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.model.TransferProof
import com.example.data.spreadsheet.GoogleSheetsOnlineSync
import com.example.notifications.BackgroundSyncWorker
import com.example.notifications.PendingUploadSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ViewModel khusus menu Rekap Bukti Transfer anggota.
 *
 * Semi-online: bukti selalu tersimpan dulu di HP. Bila petugas memilih kirim
 * ke spreadsheet, bukti masuk antrean unggah otomatis ([BackgroundSyncWorker])
 * sehingga terkirim sendiri begitu sinyal tersedia — tidak perlu menekan
 * tombol kirim lagi. Tombol kirim manual tetap ada sebagai cadangan.
 */
class TransferProofViewModel(
    private val repository: OfflineTagihKuRepository
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val proofs: StateFlow<List<TransferProof>> = repository
        .observeTransferProofs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun emit(text: String) {
        _message.value = text
    }

    fun clearMessage() {
        _message.value = null
    }

    fun saveLocally(
        context: Context,
        proof: TransferProof,
        onSaved: (TransferProof) -> Unit = {}
    ) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            runCatching { repository.saveTransferProof(proof) }
                .onSuccess { saved ->
                    if (saved.syncPending) {
                        // Antrean unggah otomatis: WorkManager menunggu jaringan,
                        // jadi bukti terkirim sendiri saat sinyal membaik.
                        BackgroundSyncWorker.enqueueImmediateSync(appCtx)
                        BackgroundSyncWorker.schedulePeriodicSync(appCtx)
                        emit(
                            "Bukti transfer disimpan di HP dan masuk antrean kirim. " +
                                "Akan terkirim otomatis saat sinyal tersedia."
                        )
                    } else {
                        emit("Bukti transfer disimpan di HP (lokal saja).")
                    }
                    onSaved(saved)
                }
                .onFailure { emit("Gagal menyimpan: ${it.message ?: "kesalahan tidak diketahui"}") }
        }
    }

    /** Kirim manual (cadangan) bukti transfer + foto ke Google Sheets/Drive. */
    fun uploadToSheet(context: Context, proof: TransferProof, appsScriptUrl: String) {
        if (_busy.value) return
        _busy.value = true
        val appCtx = context.applicationContext
        viewModelScope.launch {
            try {
                val base64 = PendingUploadSync.encodePhotoBase64(proof.photoPath)
                if (base64.isNullOrBlank()) {
                    emit("Foto bukti transfer tidak ditemukan. Ambil ulang fotonya.")
                    return@launch
                }
                val result = GoogleSheetsOnlineSync.uploadTransferProof(
                    appsScriptUrl = appsScriptUrl,
                    proof = proof,
                    photoBase64 = base64
                )
                result.fold(
                    onSuccess = { url ->
                        repository.markTransferProofUploaded(proof.id, url)
                        emit("Bukti transfer terkirim. Link foto tersimpan di spreadsheet.")
                    },
                    onFailure = { err ->
                        // Gagal manual bukan akhir: masukkan ke antrean otomatis.
                        if (!proof.syncPending) {
                            repository.saveTransferProof(proof.copy(syncPending = true))
                        }
                        BackgroundSyncWorker.enqueueImmediateSync(appCtx)
                        BackgroundSyncWorker.schedulePeriodicSync(appCtx)
                        emit(
                            "Belum terkirim (${err.message ?: "sinyal belum tersedia"}). " +
                                "Data masuk antrean dan akan terkirim otomatis saat sinyal membaik."
                        )
                    }
                )
            } finally {
                _busy.value = false
            }
        }
    }

    fun deleteProof(proof: TransferProof) {
        viewModelScope.launch {
            runCatching {
                repository.deleteTransferProof(proof.id)
                withContext(Dispatchers.IO) { deletePhoto(proof.photoPath) }
            }.onSuccess { emit("Bukti transfer dihapus.") }
        }
    }

    private fun deletePhoto(path: String) {
        if (path.isBlank()) return
        runCatching { File(path).delete() }
    }
}
