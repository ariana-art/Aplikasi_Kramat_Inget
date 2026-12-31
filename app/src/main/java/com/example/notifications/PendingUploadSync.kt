package com.example.notifications

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.local.MemberReportStore
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.model.MemberReport
import com.example.data.model.TransferProof
import com.example.data.spreadsheet.GoogleSheetsOnlineSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

/**
 * Antrean unggahan semi-online untuk data berfoto (bukti transfer & report anggota).
 *
 * Prinsipnya offline-first:
 * - Data selalu tersimpan dulu di HP dengan status menunggu ([TransferProof.syncPending]
 *   / [MemberReport.syncPending]) bila petugas memilih mengirim ke spreadsheet.
 * - Fungsi ini dipanggil [BackgroundSyncWorker] (WorkManager, terkendala jaringan),
 *   jadi unggahan berjalan sendiri begitu sinyal kembali — tanpa tombol manual,
 *   dan tetap berjalan walau aplikasi ditutup.
 * - Status menunggu hanya dihapus setelah server mengonfirmasi dan mengembalikan
 *   link foto. Kegagalan jaringan membiarkan data tetap di antrean untuk dicoba lagi.
 * - ID data tidak berubah antar percobaan dan Apps Script melakukan upsert
 *   berdasarkan ID, sehingga percobaan ulang tidak membuat baris dobel.
 */
object PendingUploadSync {

    data class UploadOutcome(
        val uploadedProofs: Int = 0,
        val uploadedReports: Int = 0,
        /** Gagal karena jaringan/server — layak dicoba lagi otomatis. */
        val retryableFailures: Int = 0,
        /** Gagal permanen di HP (mis. file foto hilang) — tidak perlu retry terus-menerus. */
        val blockedItems: Int = 0,
        val remainingPending: Int = 0
    ) {
        val uploadedTotal: Int get() = uploadedProofs + uploadedReports
        val shouldRetry: Boolean get() = retryableFailures > 0
    }

    // Mencegah dua proses latar mengunggah antrean yang sama bersamaan.
    private val uploadMutex = Mutex()

    fun isPendingProof(proof: TransferProof): Boolean =
        proof.syncPending && proof.photoUrl.isBlank()

    fun isPendingReport(report: MemberReport): Boolean =
        report.syncPending && report.photoUrl.isBlank()

    suspend fun uploadPending(
        context: Context,
        repository: OfflineTagihKuRepository
    ): UploadOutcome = uploadMutex.withLock {
        val appCtx = context.applicationContext
        val appsScriptUrl = repository.getSyncConfigOnceDomain().appsScriptUrl
            .trim()
            .ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }

        var uploadedProofs = 0
        var uploadedReports = 0
        var retryableFailures = 0
        var blockedItems = 0

        // --- Bukti transfer yang menunggu sinyal (urut yang paling lama dulu) ---
        val pendingProofs = repository.getTransferProofsOnce()
            .filter { isPendingProof(it) }
            .sortedBy { it.createdAtMillis }
        for (proof in pendingProofs) {
            val base64 = encodePhotoBase64(proof.photoPath)
            if (base64.isNullOrBlank()) {
                blockedItems++
                continue
            }
            GoogleSheetsOnlineSync.uploadTransferProof(
                appsScriptUrl = appsScriptUrl,
                proof = proof,
                photoBase64 = base64
            ).fold(
                onSuccess = { url ->
                    repository.markTransferProofUploaded(proof.id, url)
                    uploadedProofs++
                },
                onFailure = { retryableFailures++ }
            )
        }

        // --- Report anggota yang menunggu sinyal ---
        val pendingReports = MemberReportStore.ensureLoaded(appCtx)
            .filter { isPendingReport(it) }
            .sortedBy { it.capturedAtMillis }
        for (report in pendingReports) {
            val base64 = encodePhotoBase64(report.photoPath)
            if (base64.isNullOrBlank()) {
                blockedItems++
                continue
            }
            GoogleSheetsOnlineSync.uploadMemberReport(
                appsScriptUrl = appsScriptUrl,
                report = report,
                photoBase64 = base64
            ).fold(
                onSuccess = { url ->
                    MemberReportStore.markUploaded(
                        appCtx,
                        report.id,
                        url,
                        System.currentTimeMillis()
                    )
                    uploadedReports++
                },
                onFailure = { retryableFailures++ }
            )
        }

        val remaining = repository.getTransferProofsOnce().count { isPendingProof(it) } +
            MemberReportStore.ensureLoaded(appCtx).count { isPendingReport(it) }

        UploadOutcome(
            uploadedProofs = uploadedProofs,
            uploadedReports = uploadedReports,
            retryableFailures = retryableFailures,
            blockedItems = blockedItems,
            remainingPending = remaining
        )
    }

    /**
     * Kompresi foto sebelum unggah agar hemat kuota dan cepat di sinyal lemah:
     * sisi terpanjang maksimal 1280 px, JPEG kualitas 70%.
     * Decode memakai inSampleSize agar foto besar tidak membuat HP RAM kecil crash.
     */
    suspend fun encodePhotoBase64(
        path: String,
        maxSide: Int = 1280,
        quality: Int = 70
    ): String? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return@withContext null

        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                // Bukan gambar yang bisa di-decode — kirim apa adanya.
                return@runCatching Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            }

            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= maxSide) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = BitmapFactory.decodeFile(path, options)
                ?: return@runCatching Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)

            val longest = max(decoded.width, decoded.height)
            val scaled = if (longest > maxSide) {
                val ratio = maxSide.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }
}
