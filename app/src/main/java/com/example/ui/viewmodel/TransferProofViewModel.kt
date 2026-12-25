package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.model.TransferProof
import com.example.data.spreadsheet.GoogleSheetsOnlineSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * ViewModel khusus menu Rekap Bukti Transfer anggota.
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

    fun saveLocally(proof: TransferProof, onSaved: (TransferProof) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.saveTransferProof(proof) }
                .onSuccess { saved ->
                    emit("Bukti transfer disimpan di HP.")
                    onSaved(saved)
                }
                .onFailure { emit("Gagal menyimpan: ${it.message ?: "kesalahan tidak diketahui"}") }
        }
    }

    /** Kirim bukti transfer + foto ke Google Sheets/Drive, lalu simpan link-nya. */
    fun uploadToSheet(proof: TransferProof, appsScriptUrl: String) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                val base64 = withContext(Dispatchers.IO) { encodePhoto(proof.photoPath) }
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
                        emit(err.message ?: "Gagal mengirim bukti transfer.")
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

    private fun encodePhoto(path: String): String? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        val bytes = file.readBytes()

        // Perkecil agar unggahan cepat: maksimal 1280 px, JPEG 70%.
        val original = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            ?: return Base64.encodeToString(bytes, Base64.NO_WRAP)
        val maxSide = maxOf(original.width, original.height)
        val scaled = if (maxSide > 1280) {
            val ratio = 1280f / maxSide
            Bitmap.createScaledBitmap(
                original,
                (original.width * ratio).toInt().coerceAtLeast(1),
                (original.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            original
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
        if (scaled !== original) scaled.recycle()
        original.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun deletePhoto(path: String) {
        if (path.isBlank()) return
        runCatching { File(path).delete() }
    }
}