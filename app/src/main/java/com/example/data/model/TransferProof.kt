package com.example.data.model

/**
 * Bukti transfer anggota untuk rekap pembayaran.
 *
 * Foto disimpan lokal (offline-first). Setelah dikirim ke spreadsheet, foto
 * diunggah ke Google Drive dan [photoUrl] berisi tautan gambar tersebut.
 */
data class TransferProof(
    val id: String,
    val village: String = "",
    val rembugName: String = "",
    val memberId: String = "",
    val memberCode: String = "",
    val memberName: String = "",
    val transactionDateMillis: Long = 0L,
    val transferDateMillis: Long = 0L,
    val amount: Long = 0L,
    val notes: String = "",
    val photoPath: String = "",
    val photoUrl: String = "",
    val createdBy: String = "",
    val syncPending: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val hasPhoto: Boolean
        get() = photoPath.isNotBlank() || photoUrl.isNotBlank()

    val isUploaded: Boolean
        get() = photoUrl.isNotBlank()
}