package com.example.data.spreadsheet

import com.example.data.model.AccountRole
import com.example.data.model.Bill
import com.example.data.model.BillPurpose
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.SpreadsheetParseResult
import com.example.data.model.TeamChatMessage
import com.example.data.model.sanitizeDocId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class OnlineScheduleRow(
    val id: String,
    val purpose: BillPurpose,
    val memberName: String,
    val memberCode: String,
    val memberPhone: String,
    val village: String,
    val rembugName: String,
    val title: String,
    val amount: Long,
    val dueDateMillis: Long,
    val status: BillStatus,
    val notes: String,
    val createdBy: String,
    val updatedAtMillis: Long,
    val reminderEnabled: Boolean
)

data class OnlinePullResult(
    val rembugResult: SpreadsheetParseResult?,
    val jadwalRows: List<OnlineScheduleRow>,
    val rembugError: String?,
    val jadwalError: String?
)

/** Satu baris rekap bukti transfer yang diunggah petugas mana pun. */
data class RemoteBuktiTransfer(
    val id: String,
    val tanggalInput: String,
    val tanggalTransaksi: String,
    val tanggalTransfer: String,
    val desa: String,
    val rembug: String,
    val kodeAnggota: String,
    val anggota: String,
    val nominal: Long,
    val catatan: String,
    val petugas: String,
    val fotoUrl: String
)

/** Satu baris report anggota yang diunggah petugas mana pun. */
data class RemoteMemberReport(
    val id: String,
    val waktu: String,
    val desa: String,
    val rembug: String,
    val anggota: String,
    val keterangan: String,
    val koordinat: String,
    val alamat: String,
    val petugas: String,
    val fotoUrl: String
)

object GoogleSheetsOnlineSync {
    const val DEFAULT_SPREADSHEET_ID = "149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U"
    const val DEFAULT_APPS_SCRIPT_URL =
        "https://script.google.com/macros/s/AKfycbxntkvxIiPSAsAFzuux9e-LlNEQY_XU3EmLveWelZ_eLSEuGKCI2ClYAZb7wRtdWXUo/exec"
    const val SHEET_DATA_REMBUG = "DATA REMBUG"
    const val SHEET_DATA_JADWAL = "DATA JADWAL"
    const val SHEET_DATA_CHAT = "DATA CHAT"
    const val SHEET_DATA_BUKTI_TRANSFER = "DATA BUKTI TRANSFER"

    private val uploadClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /**
     * Mengirim bukti transfer ke Google Sheets + mengunggah foto ke Google Drive.
     * Mengembalikan URL foto (link) yang disimpan di kolom spreadsheet.
     */
    suspend fun uploadTransferProof(
        appsScriptUrl: String,
        proof: com.example.data.model.TransferProof,
        photoBase64: String,
        photoMime: String = "image/jpeg"
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUrl = appsScriptUrl.trim().ifBlank { DEFAULT_APPS_SCRIPT_URL }
        if (photoBase64.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Foto bukti transfer belum ada."))
        }

        val payload = JSONObject().apply {
            put("action", "upload_bukti_transfer")
            put("id", proof.id)
            put("desa", proof.village)
            put("rembug", proof.rembugName)
            put("anggota", proof.memberName)
            put("kodeAnggota", proof.memberCode)
            put("tanggalTransaksi", formatSheetDate(proof.transactionDateMillis))
            put("tanggalTransfer", formatSheetDate(proof.transferDateMillis))
            put("nominal", proof.amount)
            put("catatan", proof.notes)
            put("petugas", proof.createdBy)
            put("fotoBase64", photoBase64)
            put("fotoMime", photoMime)
        }

        runCatching {
            val request = Request.Builder()
                .url(cleanUrl)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json,text/plain,*/*")
                .build()
            uploadClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Gagal kirim bukti transfer (HTTP ${response.code}).")
                }
                if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                    body.trimStart().startsWith("<html", ignoreCase = true)
                ) {
                    throw IllegalStateException("URL Apps Script perlu akses 'Anyone' (Siapa saja).")
                }
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(
                        json.optString("error", "Apps Script menolak unggahan bukti transfer.")
                    )
                }
                json.optString("fotoUrl", "").ifBlank {
                    throw IllegalStateException(
                        "Apps Script belum mengembalikan link foto. Perbarui & deploy ulang skrip."
                    )
                }
            }
        }
    }

    /**
     * Kirim foto report anggota ke Apps Script. Foto disimpan pada folder Drive
     * yang sama dengan bukti transfer (lihat docs/apps-script-bukti-transfer.js).
     */
    suspend fun uploadMemberReport(
        appsScriptUrl: String,
        report: com.example.data.model.MemberReport,
        photoBase64: String,
        photoMime: String = "image/jpeg"
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUrl = appsScriptUrl.trim().ifBlank { DEFAULT_APPS_SCRIPT_URL }
        if (photoBase64.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Foto report belum ada."))
        }

        val payload = JSONObject().apply {
            put("action", "upload_report_anggota")
            put("id", report.id)
            put("desa", report.village)
            put("rembug", report.rembugName)
            put("anggota", report.memberName)
            put(
                "keterangan",
                listOfNotNull(
                    report.note.takeIf { it.isNotBlank() },
                    report.memberCode.takeIf { it.isNotBlank() }?.let { "Kode $it" }
                ).joinToString(" • ")
            )
            put("waktu", formatSheetDateTime(report.capturedAtMillis))
            put("koordinat", report.coordinateText())
            put("alamat", report.address)
            put("petugas", report.createdBy)
            put("fotoBase64", photoBase64)
            put("fotoMime", photoMime)
        }

        runCatching {
            val request = Request.Builder()
                .url(cleanUrl)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json,text/plain,*/*")
                .build()
            uploadClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Gagal kirim report anggota (HTTP ${response.code}).")
                }
                if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                    body.trimStart().startsWith("<html", ignoreCase = true)
                ) {
                    throw IllegalStateException("URL Apps Script perlu akses 'Anyone' (Siapa saja).")
                }
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(
                        json.optString("error", "Apps Script menolak unggahan report anggota.")
                    )
                }
                json.optString("fotoUrl", "").ifBlank {
                    throw IllegalStateException(
                        "Apps Script belum mengembalikan link foto. Perbarui & deploy ulang skrip."
                    )
                }
            }
        }
    }

    /** Ambil rekap bukti transfer milik SEMUA petugas dari spreadsheet. */
    suspend fun pullBuktiTransfers(
        appsScriptUrl: String = DEFAULT_APPS_SCRIPT_URL
    ): Result<List<RemoteBuktiTransfer>> = getActionJson(appsScriptUrl, "get_bukti").mapCatching { json ->
        val array = json.optJSONArray("items") ?: JSONArray()
        buildList {
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                add(
                    RemoteBuktiTransfer(
                        id = o.optString("id"),
                        tanggalInput = o.optString("tanggalInput"),
                        tanggalTransaksi = o.optString("tanggalTransaksi"),
                        tanggalTransfer = o.optString("tanggalTransfer"),
                        desa = o.optString("desa"),
                        rembug = o.optString("rembug"),
                        kodeAnggota = o.optString("kodeAnggota"),
                        anggota = o.optString("anggota"),
                        nominal = o.optLong("nominal"),
                        catatan = o.optString("catatan"),
                        petugas = o.optString("petugas"),
                        fotoUrl = o.optString("fotoUrl")
                    )
                )
            }
        }
    }

    /** Ambil report anggota milik SEMUA petugas dari spreadsheet. */
    suspend fun pullMemberReports(
        appsScriptUrl: String = DEFAULT_APPS_SCRIPT_URL
    ): Result<List<RemoteMemberReport>> = getActionJson(appsScriptUrl, "get_report").mapCatching { json ->
        val array = json.optJSONArray("items") ?: JSONArray()
        buildList {
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                add(
                    RemoteMemberReport(
                        id = o.optString("id"),
                        waktu = o.optString("waktu"),
                        desa = o.optString("desa"),
                        rembug = o.optString("rembug"),
                        anggota = o.optString("anggota"),
                        keterangan = o.optString("keterangan"),
                        koordinat = o.optString("koordinat"),
                        alamat = o.optString("alamat"),
                        petugas = o.optString("petugas"),
                        fotoUrl = o.optString("fotoUrl")
                    )
                )
            }
        }
    }

    /** GET ke Apps Script dengan parameter action, lalu parse JSON. */
    private suspend fun getActionJson(
        appsScriptUrl: String,
        action: String
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val cleanUrl = appsScriptUrl.trim().ifBlank { DEFAULT_APPS_SCRIPT_URL }
        runCatching {
            val separator = if (cleanUrl.contains("?")) "&" else "?"
            val url = cleanUrl + separator + "action=" + URLEncoder.encode(action, "UTF-8")
            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json,text/plain,*/*")
                .build()
            uploadClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Gagal memuat data (HTTP ${response.code}).")
                }
                if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                    body.trimStart().startsWith("<html", ignoreCase = true)
                ) {
                    throw IllegalStateException("URL Apps Script perlu akses 'Anyone' (Siapa saja).")
                }
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(
                        json.optString("error", "Apps Script menolak permintaan data.")
                    )
                }
                json
            }
        }
    }

    private fun formatSheetDateTime(millis: Long): String {
        if (millis <= 0L) return ""
        return java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
            .format(java.util.Date(millis))
    }

    private fun formatSheetDate(millis: Long): String {
        if (millis <= 0L) return ""
        return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date(millis))
    }

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun extractSpreadsheetId(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return DEFAULT_SPREADSHEET_ID
        val regex = Regex("https://docs\\.google\\.com/spreadsheets/d/([a-zA-Z0-9\\-_]+)")
        val match = regex.find(trimmed)
        return match?.groupValues?.getOrNull(1) ?: trimmed.replace(Regex("[^a-zA-Z0-9\\-_]"), "")
            .ifBlank { DEFAULT_SPREADSHEET_ID }
    }

    fun sheetCsvUrl(spreadsheetId: String, sheetName: String): String {
        val id = extractSpreadsheetId(spreadsheetId)
        val encodedSheet = URLEncoder.encode(sheetName, "UTF-8")
        return "https://docs.google.com/spreadsheets/d/$id/gviz/tq?tqx=out:csv&sheet=$encodedSheet"
    }

    fun spreadsheetViewUrl(spreadsheetId: String): String {
        val id = extractSpreadsheetId(spreadsheetId)
        return "https://docs.google.com/spreadsheets/d/$id/edit"
    }

    suspend fun pullAll(
        spreadsheetIdRaw: String,
        appsScriptUrl: String = DEFAULT_APPS_SCRIPT_URL
    ): OnlinePullResult = withContext(Dispatchers.IO) {
        val id = extractSpreadsheetId(spreadsheetIdRaw)

        val rembugFetch = SpreadsheetParser.fetchCsvFromUrl(sheetCsvUrl(id, SHEET_DATA_REMBUG))
        val rembugResult = rembugFetch.getOrNull()?.let { csv ->
            runCatching { SpreadsheetParser.parseCsv(csv) }.getOrNull()
        }
        val rembugError = rembugFetch.exceptionOrNull()?.let { formatSheetReadError(SHEET_DATA_REMBUG, it) }

        val jadwalPull = pullJadwal(id, appsScriptUrl)
        val jadwalRows = jadwalPull.getOrNull().orEmpty()
        val jadwalError = jadwalPull.exceptionOrNull()?.message

        OnlinePullResult(
            rembugResult = rembugResult,
            jadwalRows = jadwalRows,
            rembugError = rembugError,
            jadwalError = jadwalError
        )
    }

    suspend fun pullJadwal(
        spreadsheetIdRaw: String,
        appsScriptUrl: String = DEFAULT_APPS_SCRIPT_URL
    ): Result<List<OnlineScheduleRow>> = withContext(Dispatchers.IO) {
        val cleanScriptUrl = appsScriptUrl.trim().ifBlank { DEFAULT_APPS_SCRIPT_URL }
        var scriptError: Throwable? = null

        // 1. Try Apps Script doGet?action=get_jadwal first (real-time live read, no gviz cache delay)
        if (cleanScriptUrl.startsWith("https://", ignoreCase = true) ||
            cleanScriptUrl.startsWith("http://", ignoreCase = true)
        ) {
            val sep = if (cleanScriptUrl.contains("?")) "&" else "?"
            val url = "${cleanScriptUrl}${sep}action=get_jadwal"
            val scriptResult = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/json,text/plain,*/*")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                        body.trimStart().startsWith("<html", ignoreCase = true)
                    ) {
                        throw IllegalStateException("Apps Script perlu akses 'Anyone'.")
                    }
                    val json = JSONObject(body)
                    if (!json.optBoolean("ok", true)) {
                        throw IllegalStateException(json.optString("error", "Gagal membaca DATA JADWAL."))
                    }
                    if (!json.has("items")) {
                        throw IllegalStateException("Apps Script belum mendukung get_jadwal.")
                    }
                    parseJadwalJsonArray(json.optJSONArray("items") ?: JSONArray())
                }
            }
            if (scriptResult.isSuccess) return@withContext scriptResult
            scriptError = scriptResult.exceptionOrNull()
        }

        // 2. Fallback to gviz CSV read of DATA JADWAL
        val id = extractSpreadsheetId(spreadsheetIdRaw)
        val jadwalFetch = SpreadsheetParser.fetchCsvFromUrl(sheetCsvUrl(id, SHEET_DATA_JADWAL))
        jadwalFetch.fold(
            onSuccess = { csv -> Result.success(parseJadwalCsv(csv)) },
            onFailure = { csvErr ->
                val msg = scriptError?.message ?: formatSheetReadError(SHEET_DATA_JADWAL, csvErr)
                Result.failure(IllegalStateException(msg))
            }
        )
    }

    fun parseJadwalJsonArray(array: JSONArray): List<OnlineScheduleRow> {
        val rows = mutableListOf<OnlineScheduleRow>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val rawId = obj.optString("id").trim()
            val memberName = obj.optString("nama").trim()
            val rembugName = obj.optString("rembug").trim()
            if (memberName.isBlank() && rembugName.isBlank()) continue

            val village = obj.optString("desa").trim()
            val purposeRaw = obj.optString("keperluan").trim()
            val purpose = if (purposeRaw.contains("kunjung", ignoreCase = true)) {
                BillPurpose.KUNJUNGAN
            } else {
                BillPurpose.TAGIHAN
            }
            val rawDate = obj.optString("tanggal").trim()
            val rawTime = obj.optString("jam").trim()
            val amount = obj.optLong("nominal", 0L).coerceIn(0L, 1_000_000_000_000L)
            val status = parseJadwalStatus(obj.optString("status"))
            val phone = obj.optString("telepon").trim()
            val notes = obj.optString("catatan").trim()
            val createdBy = obj.optString("petugas").trim()
            val rawTitle = obj.optString("judul").trim()

            val hasInputData = rawId.isNotBlank() ||
                rawDate.isNotBlank() ||
                rawTitle.isNotBlank() ||
                amount > 0L ||
                createdBy.isNotBlank()
            if (!hasInputData) continue

            val dueMillis = parseDateAndTimeMillis(rawDate, rawTime)
            val title = rawTitle.ifBlank { "${purpose.label} • ${memberName.ifBlank { rembugName }}" }
            val resolvedId = if (rawId.isNotBlank()) rawId.take(100) else {
                sanitizeDocId("gs_${rembugName}_${memberName}_${dueMillis / 60_000L}", "gs")
            }
            val updatedMillis = parseTimestampMillis(obj.optString("diperbarui"))
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            val reminderFlagRaw = obj.optString("pengingat_aktif").trim()
            val reminderEnabled = when {
                status == BillStatus.PAID -> false
                reminderFlagRaw.equals("tidak", ignoreCase = true) ||
                    reminderFlagRaw.equals("false", ignoreCase = true) ||
                    reminderFlagRaw.equals("0", ignoreCase = true) -> false
                else -> true
            }
            rows.add(
                OnlineScheduleRow(
                    id = resolvedId,
                    purpose = purpose,
                    memberName = memberName.ifBlank { rembugName }.take(120),
                    memberCode = obj.optString("kode_anggota").trim().ifBlank { "AGT" }.take(40),
                    memberPhone = phone.take(30),
                    village = village.take(80),
                    rembugName = rembugName.take(100),
                    title = title.take(160),
                    amount = amount,
                    dueDateMillis = dueMillis,
                    status = status,
                    notes = notes.take(500),
                    createdBy = createdBy.take(80),
                    updatedAtMillis = updatedMillis,
                    reminderEnabled = reminderEnabled
                )
            )
        }
        return rows
    }

    private fun formatSheetReadError(sheetName: String, err: Throwable): String {
        val msg = err.message.orEmpty()
        return when {
            msg.contains("HTML", ignoreCase = true) || msg.contains("401") || msg.contains("403") ->
                "Sheet \"$sheetName\" belum publik. Atur Share → Siapa saja yang memiliki link (Pelihat)."
            msg.contains("404") ->
                "Sheet \"$sheetName\" tidak ditemukan di Spreadsheet."
            else -> "Gagal membaca \"$sheetName\": ${msg.ifBlank { "Periksa koneksi internet." }}"
        }
    }

    fun parseJadwalCsv(rawText: String): List<OnlineScheduleRow> {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return emptyList()
        val lines = cleaned.split(Regex("\\r?\\n")).filter { it.isNotBlank() }
        if (lines.size < 2) {
            // Check if first line is data without header
            if (lines.isEmpty()) return emptyList()
        }

        val delimiter = detectDelimiter(lines.first())
        val firstCells = parseDelimitedLine(lines.first(), delimiter)
        val hasHeader = firstCells.any { cell ->
            val key = cell.lowercase(Locale.ROOT)
            key.contains("id") || key.contains("keperluan") || key.contains("nama") ||
                key.contains("anggota") || key.contains("rembug") || key.contains("tanggal") ||
                key.contains("status") || key.contains("petugas")
        }

        val headerMap: Map<String, Int>
        val startIndex: Int
        if (hasHeader) {
            headerMap = firstCells.mapIndexed { idx, raw -> normalizeJadwalHeader(raw) to idx }.toMap()
            startIndex = 1
        } else {
            headerMap = mapOf(
                "id" to 0,
                "keperluan" to 1,
                "desa" to 2,
                "rembug" to 3,
                "nama" to 4,
                "telepon" to 5,
                "judul" to 6,
                "nominal" to 7,
                "tanggal" to 8,
                "jam" to 9,
                "status" to 10,
                "catatan" to 11,
                "petugas" to 12,
                "diperbarui" to 13
            )
            startIndex = 0
        }

        val rows = mutableListOf<OnlineScheduleRow>()
        for (i in startIndex until lines.size) {
            val cells = parseDelimitedLine(lines[i], delimiter)
            fun col(vararg keys: String): String {
                for (k in keys) {
                    val idx = headerMap[k]
                    if (idx != null && idx in cells.indices) {
                        val v = cells[idx].trim()
                        if (v.isNotEmpty()) return v
                    }
                }
                return ""
            }

            val memberName = col("nama", "nama_anggota", "anggota")
            val rembugName = col("rembug", "rembug_pusat", "kelompok")
            if (memberName.isBlank() && rembugName.isBlank()) continue

            val village = col("desa", "kelurahan", "dusun")
            val purposeRaw = col("keperluan", "jenis", "tipe")
            val purpose = if (purposeRaw.contains("kunjung", ignoreCase = true)) {
                BillPurpose.KUNJUNGAN
            } else {
                BillPurpose.TAGIHAN
            }
            val rawDate = col("tanggal", "tgl", "jatuh_tempo", "tanggal_jadwal")
            val rawTime = col("jam", "waktu", "pukul")
            val rawAmount = col("nominal", "jumlah", "tagihan", "biaya")
            val amount = parseSafeAmount(rawAmount)
            val statusRaw = col("status", "keterangan_status")
            val phone = col("telepon", "no_hp", "hp", "wa", "no_wa")
            val notes = col("catatan", "keterangan", "notes")
            val createdBy = col("petugas", "input_oleh", "dibuat_oleh", "akun", "user")
            val rawTitle = col("judul", "judul_pengingat")
            val rawId = col("id", "id_jadwal", "kode")

            // Skip bare waiting-member rows that were not actually inputted as a schedule/reminder
            val hasInputData = rawId.isNotBlank() ||
                rawDate.isNotBlank() ||
                rawTitle.isNotBlank() ||
                amount > 0L ||
                createdBy.isNotBlank()
            if (!hasInputData) continue

            val dueMillis = parseDateAndTimeMillis(rawDate, rawTime)
            val status = parseJadwalStatus(statusRaw)
            val title = rawTitle.ifBlank {
                "${purpose.label} • ${memberName.ifBlank { rembugName }}"
            }
            val resolvedId = if (rawId.isNotBlank()) {
                rawId.take(100)
            } else {
                sanitizeDocId("gs_${rembugName}_${memberName}_${dueMillis / 60_000L}", "gs")
            }
            val rawUpdated = col("diperbarui", "updated_at", "timestamp")
            val updatedMillis = parseTimestampMillis(rawUpdated).takeIf { it > 0L } ?: System.currentTimeMillis()
            val reminderFlagRaw = col("pengingat_aktif", "alarm")
            val reminderEnabled = when {
                status == BillStatus.PAID -> false
                reminderFlagRaw.equals("tidak", ignoreCase = true) ||
                    reminderFlagRaw.equals("false", ignoreCase = true) ||
                    reminderFlagRaw.equals("0", ignoreCase = true) -> false
                else -> true
            }

            rows.add(
                OnlineScheduleRow(
                    id = resolvedId,
                    purpose = purpose,
                    memberName = memberName.ifBlank { rembugName }.take(120),
                    memberCode = col("kode_anggota", "kode").ifBlank { "AGT" }.take(40),
                    memberPhone = phone.take(30),
                    village = village.take(80),
                    rembugName = rembugName.take(100),
                    title = title.take(160),
                    amount = amount,
                    dueDateMillis = dueMillis,
                    status = status,
                    notes = notes.take(500),
                    createdBy = createdBy.take(80),
                    updatedAtMillis = updatedMillis,
                    reminderEnabled = reminderEnabled
                )
            )
        }
        return rows
    }

    suspend fun pushUpsertSchedule(
        appsScriptUrl: String,
        spreadsheetId: String,
        bill: Bill,
        petugas: String
    ): Result<String> = postAction(
        appsScriptUrl = appsScriptUrl,
        payload = JSONObject().apply {
            put("action", "upsert_jadwal")
            put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
            put("sheetName", SHEET_DATA_JADWAL)
            put("data", billToJson(bill, petugas))
        }
    )

    suspend fun pushDeleteSchedule(
        appsScriptUrl: String,
        spreadsheetId: String,
        billId: String
    ): Result<String> = postAction(
        appsScriptUrl = appsScriptUrl,
        payload = JSONObject().apply {
            put("action", "delete_jadwal")
            put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
            put("sheetName", SHEET_DATA_JADWAL)
            put("id", billId)
        }
    )

    suspend fun pushAllSchedules(
        appsScriptUrl: String,
        spreadsheetId: String,
        bills: List<Bill>,
        fallbackPetugas: String
    ): Result<String> {
        val array = JSONArray()
        bills.forEach { b ->
            array.put(billToJson(b, b.createdBy.ifBlank { fallbackPetugas }))
        }
        return postAction(
            appsScriptUrl = appsScriptUrl,
            payload = JSONObject().apply {
                put("action", "sync_all_jadwal")
                put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
                put("sheetName", SHEET_DATA_JADWAL)
                put("items", array)
            }
        )
    }

    suspend fun pushUpsertRembug(
        appsScriptUrl: String,
        spreadsheetId: String,
        rembug: Rembug,
        oldVillage: String = "",
        oldName: String = ""
    ): Result<String> = postAction(
        appsScriptUrl = appsScriptUrl,
        payload = JSONObject().apply {
            put("action", "upsert_rembug")
            put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
            put("sheetName", SHEET_DATA_REMBUG)
            put(
                "data",
                JSONObject().apply {
                    put("id", rembug.id)
                    put("kode", rembug.code)
                    put("desa", rembug.village)
                    put("rembug", rembug.name)
                    put("old_desa", oldVillage)
                    put("old_rembug", oldName)
                    put("hari", rembug.meetingDay)
                    put("jam", rembug.meetingTime)
                    put("lokasi", rembug.location)
                    put("ketua", rembug.leaderName)
                    put("catatan", rembug.notes)
                }
            )
        }
    )

    suspend fun pushDeleteRembug(
        appsScriptUrl: String,
        spreadsheetId: String,
        rembug: Rembug
    ): Result<String> = postAction(
        appsScriptUrl = appsScriptUrl,
        payload = JSONObject().apply {
            put("action", "delete_rembug")
            put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
            put("sheetName", SHEET_DATA_REMBUG)
            put(
                "data",
                JSONObject().apply {
                    put("desa", rembug.village)
                    put("rembug", rembug.name)
                }
            )
        }
    )

    suspend fun pushUpsertMember(
        appsScriptUrl: String,
        spreadsheetId: String,
        member: Member,
        oldVillage: String = "",
        oldRembug: String = "",
        oldName: String = ""
    ): Result<String> = postAction(
        appsScriptUrl = appsScriptUrl,
        payload = JSONObject().apply {
            put("action", "upsert_anggota")
            put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
            put("sheetName", SHEET_DATA_REMBUG)
            put(
                "data",
                JSONObject().apply {
                    put("id", member.id)
                    put("kode_anggota", member.memberCode)
                    put("desa", member.village)
                    put("rembug", member.rembugName)
                    put("nama", member.fullName)
                    put("telepon", member.phone)
                    put("alamat", member.address)
                    put("catatan", member.notes)
                    put("old_desa", oldVillage)
                    put("old_rembug", oldRembug)
                    put("old_nama", oldName)
                }
            )
        }
    )

    suspend fun pushDeleteMember(
        appsScriptUrl: String,
        spreadsheetId: String,
        member: Member
    ): Result<String> = postAction(
        appsScriptUrl = appsScriptUrl,
        payload = JSONObject().apply {
            put("action", "delete_anggota")
            put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
            put("sheetName", SHEET_DATA_REMBUG)
            put(
                "data",
                JSONObject().apply {
                    put("desa", member.village)
                    put("rembug", member.rembugName)
                    put("nama", member.fullName)
                }
            )
        }
    )

    suspend fun pullChatMessages(
        spreadsheetIdRaw: String,
        appsScriptUrl: String
    ): Result<List<TeamChatMessage>> = withContext(Dispatchers.IO) {
        val cleanScriptUrl = appsScriptUrl.trim().ifBlank { DEFAULT_APPS_SCRIPT_URL }
        var scriptError: Throwable? = null

        // 1. Try Apps Script doGet?action=get_chat first (fast JSON, works even if sheet isn't public)
        if (cleanScriptUrl.startsWith("https://", ignoreCase = true) ||
            cleanScriptUrl.startsWith("http://", ignoreCase = true)
        ) {
            val sep = if (cleanScriptUrl.contains("?")) "&" else "?"
            val url = "${cleanScriptUrl}${sep}action=get_chat&limit=300"
            val scriptResult = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/json,text/plain,*/*")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                        body.trimStart().startsWith("<html", ignoreCase = true)
                    ) {
                        throw IllegalStateException("Apps Script perlu akses 'Anyone'.")
                    }
                    val json = JSONObject(body)
                    if (!json.optBoolean("ok", true)) {
                        throw IllegalStateException(json.optString("error", "Gagal memuat chat."))
                    }
                    if (!json.has("messages")) {
                        throw IllegalStateException("Apps Script belum mendukung fitur Chat.")
                    }
                    parseChatJsonArray(json.optJSONArray("messages") ?: JSONArray())
                }
            }
            if (scriptResult.isSuccess) return@withContext scriptResult
            scriptError = scriptResult.exceptionOrNull()
        }

        // 2. Fallback to gviz CSV read of sheet "DATA CHAT" with strict header verification
        val id = extractSpreadsheetId(spreadsheetIdRaw)
        val csvFetch = SpreadsheetParser.fetchCsvFromUrl(sheetCsvUrl(id, SHEET_DATA_CHAT))
        csvFetch.fold(
            onSuccess = { csv ->
                parseChatCsv(csv)
            },
            onFailure = { csvErr ->
                val reason = scriptError?.message ?: formatSheetReadError(SHEET_DATA_CHAT, csvErr)
                Result.failure(IllegalStateException(reason))
            }
        )
    }

    fun parseChatJsonArray(array: JSONArray): List<TeamChatMessage> {
        val result = mutableListOf<TeamChatMessage>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val message = obj.optString("pesan").trim()
            if (id.isEmpty() || message.isEmpty()) continue
            val senderName = obj.optString("pengirim").trim().ifBlank { "Petugas" }
            val role = AccountRole.fromRaw(obj.optString("peran"))
            val rawTs = obj.optLong("timestamp", 0L)
            val createdAt = if (rawTs > 0L) {
                rawTs
            } else {
                parseTimestampMillis(obj.optString("waktu")).takeIf { it > 0L } ?: System.currentTimeMillis()
            }
            result.add(
                TeamChatMessage(
                    id = id.take(100),
                    senderName = senderName.take(80),
                    senderRole = role,
                    message = message.take(1000),
                    createdAtMillis = createdAt,
                    syncPending = false
                )
            )
        }
        return result.sortedBy { it.createdAtMillis }
    }

    fun parseChatCsv(rawText: String): Result<List<TeamChatMessage>> {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return Result.success(emptyList())
        val rows = parseCsvRowsMultiline(cleaned)
        if (rows.isEmpty()) return Result.success(emptyList())

        val headerRow = rows.first().map {
            it.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        }
        val hasPesan = headerRow.any { it == "pesan" || it == "message" || it == "isi_pesan" || it == "chat" }
        val hasSender = headerRow.any { it == "pengirim" || it == "sender" || it == "nama" || it == "petugas" || it == "waktu" }
        if (!hasPesan || !hasSender) {
            return Result.failure(
                IllegalStateException("Sheet \"$SHEET_DATA_CHAT\" belum ada atau header belum sesuai. Perbarui & Deploy ulang Apps Script.")
            )
        }

        val headerMap = headerRow.mapIndexed { idx, key -> key to idx }.toMap()
        val messages = mutableListOf<TeamChatMessage>()
        for (i in 1 until rows.size) {
            val cells = rows[i]
            fun col(vararg keys: String): String {
                for (k in keys) {
                    val idx = headerMap[k]
                    if (idx != null && idx in cells.indices) {
                        val v = cells[idx].trim()
                        if (v.isNotEmpty()) return v
                    }
                }
                return ""
            }
            val msgText = col("pesan", "message", "isi_pesan", "chat")
            if (msgText.isBlank()) continue
            val senderName = col("pengirim", "sender", "nama", "petugas").ifBlank { "Petugas" }
            val role = AccountRole.fromRaw(col("peran", "role"))
            val rawTime = col("waktu", "tanggal", "date")
            val rawTs = col("timestamp", "ts").filter(Char::isDigit).toLongOrNull() ?: 0L
            val createdAt = if (rawTs > 0L) {
                rawTs
            } else {
                parseTimestampMillis(rawTime).takeIf { it > 0L } ?: System.currentTimeMillis()
            }
            val rawId = col("id", "id_chat")
            val id = rawId.ifBlank {
                sanitizeDocId("chat_${createdAt}_${senderName.take(12)}_${msgText.hashCode()}", "chat")
            }
            messages.add(
                TeamChatMessage(
                    id = id.take(100),
                    senderName = senderName.take(80),
                    senderRole = role,
                    message = msgText.take(1000),
                    createdAtMillis = createdAt,
                    syncPending = false
                )
            )
        }
        return Result.success(messages.sortedBy { it.createdAtMillis })
    }

    suspend fun pushChatMessage(
        appsScriptUrl: String,
        spreadsheetId: String,
        chat: TeamChatMessage
    ): Result<String> {
        val tsSdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val waktuText = tsSdf.format(Date(chat.createdAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()))
        return postAction(
            appsScriptUrl = appsScriptUrl,
            payload = JSONObject().apply {
                put("action", "send_chat")
                put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
                put("sheetName", SHEET_DATA_CHAT)
                put(
                    "data",
                    JSONObject().apply {
                        put("id", chat.id)
                        put("waktu", waktuText)
                        put("pengirim", chat.senderName)
                        put("peran", chat.senderRole.name)
                        put("pesan", chat.message)
                        put("timestamp", chat.createdAtMillis)
                    }
                )
            }
        )
    }

    suspend fun pushDeleteChatMessage(
        appsScriptUrl: String,
        spreadsheetId: String,
        messageId: String
    ): Result<String> = postAction(
        appsScriptUrl = appsScriptUrl,
        payload = JSONObject().apply {
            put("action", "delete_chat")
            put("spreadsheetId", extractSpreadsheetId(spreadsheetId))
            put("sheetName", SHEET_DATA_CHAT)
            put("id", messageId)
        }
    )

    private suspend fun postAction(appsScriptUrl: String, payload: JSONObject): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanUrl = appsScriptUrl.trim()
            if (cleanUrl.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("URL Web App Apps Script belum diisi.")
                )
            }
            if (!cleanUrl.startsWith("https://", ignoreCase = true) &&
                !cleanUrl.startsWith("http://", ignoreCase = true)
            ) {
                return@withContext Result.failure(
                    IllegalStateException("URL Apps Script harus diawali https://")
                )
            }
            runCatching {
                val request = Request.Builder()
                    .url(cleanUrl)
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .header("Accept", "application/json,text/plain,*/*")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Gagal kirim ke Google Sheets (HTTP ${response.code}).")
                    }
                    if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                        body.trimStart().startsWith("<html", ignoreCase = true)
                    ) {
                        throw IllegalStateException("URL Apps Script perlu akses 'Anyone' (Siapa saja).")
                    }
                    val parsedMsg = runCatching {
                        val json = JSONObject(body)
                        if (json.has("ok") && !json.optBoolean("ok", true)) {
                            throw IllegalStateException(json.optString("error", "Apps Script mengembalikan error."))
                        }
                        json.optString("message", "Tersinkron ke Google Sheets.")
                    }.getOrElse { ex ->
                        if (ex is IllegalStateException) throw ex
                        "Terkirim ke Google Sheets."
                    }
                    parsedMsg
                }
            }
        }

    private fun billToJson(bill: Bill, petugas: String): JSONObject {
        val dateSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeSdf = SimpleDateFormat("HH:mm", Locale.US)
        val tsSdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val dueDate = Date(bill.dueDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis())
        val statusText = when (bill.effectiveStatus()) {
            BillStatus.PAID -> "SELESAI"
            BillStatus.OVERDUE -> "LEWAT TEMPO"
            BillStatus.PENDING -> "MENUNGGU"
        }
        return JSONObject().apply {
            put("id", bill.id)
            put("keperluan", bill.parsedPurpose.label)
            put("desa", bill.village)
            put("rembug", bill.groupName)
            put("nama", bill.memberName)
            put("kode_anggota", bill.memberCode)
            put("telepon", bill.memberPhone)
            put("judul", bill.title)
            put("nominal", bill.amount)
            put("tanggal", dateSdf.format(dueDate))
            put("jam", timeSdf.format(dueDate))
            put("status", statusText)
            put("catatan", bill.notes)
            put("petugas", petugas.ifBlank { bill.createdBy })
            put("pengingat_aktif", if (bill.reminderEnabled && bill.parsedStatus != BillStatus.PAID) "YA" else "TIDAK")
            put("diperbarui", tsSdf.format(Date(bill.updatedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis())))
        }
    }

    private fun normalizeJadwalHeader(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return when (lower) {
            "id", "id_jadwal", "kode_jadwal" -> "id"
            "keperluan", "jenis", "tipe", "purpose" -> "keperluan"
            "desa", "kelurahan", "dusun", "village" -> "desa"
            "rembug", "rembug_pusat", "kelompok", "group" -> "rembug"
            "nama", "nama_anggota", "anggota", "member" -> "nama"
            "kode_anggota", "kode", "member_code" -> "kode_anggota"
            "telepon", "no_hp", "hp", "wa", "no_wa", "whatsapp", "phone" -> "telepon"
            "judul", "judul_pengingat", "title" -> "judul"
            "nominal", "jumlah", "amount", "biaya" -> "nominal"
            "tanggal", "tgl", "jatuh_tempo", "tanggal_jadwal", "date" -> "tanggal"
            "jam", "waktu", "pukul", "time" -> "jam"
            "status", "keterangan_status" -> "status"
            "catatan", "note", "notes", "info" -> "catatan"
            "petugas", "input_oleh", "dibuat_oleh", "akun", "user", "nama_petugas" -> "petugas"
            "pengingat_aktif", "alarm", "aktif" -> "pengingat_aktif"
            "diperbarui", "updated_at", "timestamp", "waktu_input" -> "diperbarui"
            else -> lower
        }
    }

    private fun parseSafeAmount(raw: String): Long {
        if (raw.isBlank()) return 0L
        val digits = raw.replace("Rp", "", ignoreCase = true)
            .replace(".", "")
            .replace(",", "")
            .filter { it.isDigit() }
        return digits.toLongOrNull()?.coerceIn(0L, 1_000_000_000_000L) ?: 0L
    }

    private fun parseJadwalStatus(raw: String): BillStatus {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return when {
            lower.contains("selesai") || lower.contains("lunas") || lower.contains("paid") || lower.contains("sudah") ->
                BillStatus.PAID
            lower.contains("lewat") || lower.contains("terlambat") || lower.contains("overdue") ->
                BillStatus.OVERDUE
            else -> BillStatus.PENDING
        }
    }

    private fun parseDateAndTimeMillis(rawDate: String, rawTime: String): Long {
        val cal = Calendar.getInstance()
        val formats = listOf(
            "yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "d/M/yyyy", "d-M-yyyy", "yyyy/MM/dd", "dd MMM yyyy"
        )
        val localeId = Locale.forLanguageTag("id-ID")
        var dateParsed = false
        val dateText = rawDate.trim()
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, if (pattern.contains("MMM")) localeId else Locale.US)
                sdf.isLenient = false
                val parsed = sdf.parse(dateText)
                if (parsed != null) {
                    cal.time = parsed
                    dateParsed = true
                    break
                }
            } catch (_: Exception) {
                // next
            }
        }
        if (!dateParsed) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        val cleanTime = rawTime.trim().replace('.', ':')
        val timeParts = cleanTime.split(":")
        val hour = timeParts.getOrNull(0)?.filter(Char::isDigit)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
        val minute = timeParts.getOrNull(1)?.filter(Char::isDigit)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun parseTimestampMillis(raw: String): Long {
        val text = raw.trim()
        if (text.isEmpty()) return 0L
        val formats = listOf("yyyy-MM-dd HH:mm:ss", "dd/MM/yyyy HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm")
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                val parsed = sdf.parse(text)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // next
            }
        }
        return 0L
    }

    private fun detectDelimiter(headerLine: String): Char {
        val commas = headerLine.count { it == ',' }
        val semis = headerLine.count { it == ';' }
        val tabs = headerLine.count { it == '\t' }
        return when {
            tabs >= commas && tabs >= semis && tabs > 0 -> '\t'
            semis > commas -> ';'
            else -> ','
        }
    }

    private fun parseDelimitedLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == delimiter && !inQuotes -> {
                    result.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        result.add(sb.toString().trim())
        return result
    }

    private fun parseCsvRowsMultiline(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    currentRow.add(field.toString())
                    field.clear()
                }
                (c == '\n' || c == '\r') && !inQuotes -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(field.toString())
                    field.clear()
                    if (currentRow.any { it.isNotBlank() }) {
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            if (currentRow.any { it.isNotBlank() }) {
                rows.add(currentRow.toList())
            }
        }
        return rows
    }

    /**
     * Ready-to-deploy Google Apps Script bound to Spreadsheet ID
     * 149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U for real-time team sync.
     */
    const val GOOGLE_APPS_SCRIPT_CODE = """/**
 * APLIKASI KRAMAT INGET - GOOGLE APPS SCRIPT SYNC
 * Spreadsheet ID: 149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U
 * Sheet: DATA REMBUG, DATA JADWAL & DATA CHAT
 */
const SPREADSHEET_ID = '149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U';
const SHEET_JADWAL = 'DATA JADWAL';
const SHEET_REMBUG = 'DATA REMBUG';
const SHEET_CHAT = 'DATA CHAT';
const DEFAULT_FCM_PROJECT_ID = 'gen-lang-client-0772216523';

const JADWAL_HEADERS = [
  'ID', 'KEPERLUAN', 'DESA', 'REMBUG', 'NAMA ANGGOTA', 'KODE ANGGOTA',
  'TELEPON', 'JUDUL', 'NOMINAL', 'TANGGAL', 'JAM', 'STATUS',
  'CATATAN', 'PETUGAS', 'PENGINGAT AKTIF', 'DIPERBARUI'
];

const REMBUG_HEADERS = [
  'DESA', 'REMBUG', 'NAMA', 'TELEPON', 'HARI', 'JAM', 'LOKASI', 'KETUA', 'CATATAN'
];

const CHAT_HEADERS = [
  'ID', 'WAKTU', 'PENGIRIM', 'PERAN', 'PESAN', 'TIMESTAMP'
];

function getSpreadsheet() {
  return SpreadsheetApp.openById(SPREADSHEET_ID);
}

function findSheetFlexible(ss, targetName) {
  const exact = ss.getSheetByName(targetName);
  if (exact) return exact;
  const normalized = String(targetName || '').trim().toUpperCase();
  const sheets = ss.getSheets();
  for (let i = 0; i < sheets.length; i++) {
    if (sheets[i].getName().trim().toUpperCase() === normalized) {
      return sheets[i];
    }
  }
  return null;
}

function getOrCreateSheet(name, headers) {
  const ss = getSpreadsheet();
  let sheet = findSheetFlexible(ss, name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
  }
  if (sheet.getLastRow() === 0 && headers && headers.length > 0) {
    sheet.appendRow(headers);
    sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
    if (name === SHEET_JADWAL) {
      // Kolom TELEPON (7), TANGGAL (10), JAM (11) sebagai teks agar format tidak berubah
      sheet.getRange('G:G').setNumberFormat('@');
      sheet.getRange('J:K').setNumberFormat('@');
    }
  }
  return sheet;
}

function doGet(e) {
  try {
    const action = (e && e.parameter && e.parameter.action) ? String(e.parameter.action).trim() : '';
    if (action === 'get_jadwal') {
      const jadwalSheet = getOrCreateSheet(SHEET_JADWAL, JADWAL_HEADERS);
      const items = readJadwalRows(jadwalSheet);
      return jsonOk('Data jadwal berhasil dimuat.', {
        count: items.length,
        items: items
      });
    }
    if (action === 'get_chat') {
      const chatSheet = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
      const limit = Math.min(Math.max(Number((e.parameter && e.parameter.limit) || 300), 1), 500);
      const messages = readChatMessages(chatSheet, limit);
      return jsonOk('Riwayat chat berhasil dimuat.', {
        count: messages.length,
        messages: messages
      });
    }

    const ss = getSpreadsheet();
    const jadwalSheet = getOrCreateSheet(SHEET_JADWAL, JADWAL_HEADERS);
    const chatSheet = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
    const rembugSheet = findSheetFlexible(ss, SHEET_REMBUG);
    return jsonOk('Aplikasi Kramat Inget Sync AKTIF & siap digunakan.', {
      spreadsheet: ss.getName(),
      spreadsheetId: SPREADSHEET_ID,
      dataJadwalRows: Math.max(0, jadwalSheet.getLastRow() - 1),
      dataRembugRows: rembugSheet ? Math.max(0, rembugSheet.getLastRow() - 1) : 0,
      dataChatRows: Math.max(0, chatSheet.getLastRow() - 1),
      sheets: ss.getSheets().map(function(s) { return s.getName(); })
    });
  } catch (err) {
    return jsonErr('Gagal mengakses Spreadsheet: ' + String(err));
  }
}

function doPost(e) {
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(15000);
    const raw = (e && e.postData && e.postData.contents) ? e.postData.contents : '{}';
    const body = JSON.parse(raw);
    const action = String(body.action || '').trim();
    const sheet = getOrCreateSheet(SHEET_JADWAL, JADWAL_HEADERS);

    if (action === 'upsert_jadwal' && body.data) {
      ensureJadwalHeaders(sheet);
      const id = upsertRowSingle(sheet, body.data);
      try {
        const keperluan = String(body.data.keperluan || 'Jadwal').trim();
        const nama = String(body.data.nama || '').trim();
        const rembug = String(body.data.rembug || '').trim();
        const petugas = String(body.data.petugas || 'Petugas').trim();
        const telepon = String(body.data.telepon || '').trim();
        const status = String(body.data.status || 'MENUNGGU').trim();
        sendFcmTopicPush('admin_kramat', {
          type: 'admin_incoming',
          title: 'Data Baru • ' + keperluan,
          body: (nama || rembug || 'Data baru') +
                (rembug && nama ? ' (' + rembug + ')' : '') +
                ' • ' + status + ' • Input: ' + petugas,
          billId: id,
          senderName: petugas,
          phone: telepon
        });
      } catch (pushErr) {
        Logger.log('FCM push upsert_jadwal dilewati: ' + String(pushErr));
      }
      return jsonOk('Jadwal berhasil direkap ke DATA JADWAL.', { id: id });
    }

    if (action === 'delete_jadwal' && body.id) {
      const removed = deleteById(sheet, String(body.id));
      return jsonOk(
        removed ? 'Jadwal dihapus dari DATA JADWAL.' : 'Jadwal tidak ditemukan di DATA JADWAL.',
        { removed: removed }
      );
    }

    if (action === 'sync_all_jadwal' && Array.isArray(body.items)) {
      ensureJadwalHeaders(sheet);
      const count = upsertRowsBatch(sheet, body.items);
      return jsonOk(count + ' jadwal berhasil disinkronkan ke DATA JADWAL.', { count: count });
    }

    if (action === 'upsert_rembug' && body.data) {
      const rSheet = getOrCreateSheet(SHEET_REMBUG, REMBUG_HEADERS);
      const msg = upsertRembugFlexible(rSheet, body.data);
      return jsonOk(msg);
    }

    if (action === 'delete_rembug' && body.data) {
      const rSheet = getOrCreateSheet(SHEET_REMBUG, REMBUG_HEADERS);
      const removed = deleteRembugFlexible(rSheet, body.data);
      return jsonOk(
        removed > 0
          ? removed + ' baris rembug dihapus dari DATA REMBUG.'
          : 'Data rembug tidak ditemukan di DATA REMBUG.',
        { removed: removed }
      );
    }

    if (action === 'upsert_anggota' && body.data) {
      const rSheet = getOrCreateSheet(SHEET_REMBUG, REMBUG_HEADERS);
      const msg = upsertAnggotaFlexible(rSheet, body.data);
      return jsonOk(msg);
    }

    if (action === 'delete_anggota' && body.data) {
      const rSheet = getOrCreateSheet(SHEET_REMBUG, REMBUG_HEADERS);
      const removed = deleteAnggotaFlexible(rSheet, body.data);
      return jsonOk(
        removed > 0
          ? 'Anggota dihapus dari DATA REMBUG.'
          : 'Anggota tidak ditemukan di DATA REMBUG.',
        { removed: removed }
      );
    }

    if (action === 'send_chat' && body.data) {
      const cSheet = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
      const id = appendChatMessage(cSheet, body.data);
      try {
        const pengirim = String(body.data.pengirim || 'Petugas').trim();
        const pesan = String(body.data.pesan || '').trim().substring(0, 180);
        if (pesan) {
          sendFcmTopicPush('tim_kramat', {
            type: 'team_chat',
            title: 'Chat Tim • ' + pengirim,
            body: pesan,
            senderName: pengirim
          });
        }
      } catch (pushErr) {
        Logger.log('FCM push send_chat dilewati: ' + String(pushErr));
      }
      return jsonOk('Pesan terkirim ke DATA CHAT.', { id: id });
    }

    if (action === 'delete_chat' && body.id) {
      const cSheet = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
      const removed = deleteById(cSheet, String(body.id));
      return jsonOk(
        removed ? 'Pesan dihapus dari DATA CHAT.' : 'Pesan tidak ditemukan.',
        { removed: removed }
      );
    }

    return jsonErr('Aksi tidak dikenal: ' + action);
  } catch (err) {
    return jsonErr('Error server: ' + String(err));
  } finally {
    try { lock.releaseLock(); } catch (_) {}
  }
}

function ensureJadwalHeaders(sheet) {
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(JADWAL_HEADERS);
    sheet.getRange(1, 1, 1, JADWAL_HEADERS.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
    sheet.getRange('G:G').setNumberFormat('@');
    sheet.getRange('J:K').setNumberFormat('@');
  }
}

function asText(value) {
  const s = String(value == null ? '' : value).trim();
  if (!s) return '';
  return s.startsWith("'") ? s : "'" + s;
}

function normalizePhoneText(value) {
  const s = String(value == null ? '' : value).trim();
  if (!s) return '';
  return asText(s);
}

function rowFromData(d) {
  const id = String(d.id || ('jdl_' + Date.now() + '_' + Math.floor(Math.random() * 1000))).trim();
  const tanggal = d.tanggal ? asText(d.tanggal) : '';
  const jam = d.jam ? asText(d.jam) : '';
  return [
    id,
    String(d.keperluan || 'Tagihan').trim(),
    String(d.desa || '').trim(),
    String(d.rembug || '').trim(),
    String(d.nama || '').trim(),
    String(d.kode_anggota || '').trim(),
    normalizePhoneText(d.telepon),
    String(d.judul || '').trim(),
    Number(d.nominal || 0),
    tanggal,
    jam,
    String(d.status || 'MENUNGGU').trim(),
    String(d.catatan || '').trim(),
    String(d.petugas || '').trim(),
    String(d.pengingat_aktif || 'YA').trim(),
    String(d.diperbarui || new Date().toISOString()).trim()
  ];
}

function upsertRowSingle(sheet, d) {
  const row = rowFromData(d);
  const id = String(row[0]);
  const lastRow = sheet.getLastRow();
  if (lastRow >= 2) {
    const idValues = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
    for (let i = 0; i < idValues.length; i++) {
      if (String(idValues[i][0]).trim() === id) {
        sheet.getRange(i + 2, 1, 1, JADWAL_HEADERS.length).setValues([row]);
        return id;
      }
    }
  }
  sheet.appendRow(row);
  return id;
}

function upsertRowsBatch(sheet, items) {
  if (!items || items.length === 0) return 0;
  const lastRow = sheet.getLastRow();
  const existingIndexById = {};
  const existingRows = lastRow >= 2
    ? sheet.getRange(2, 1, lastRow - 1, JADWAL_HEADERS.length).getValues()
    : [];

  for (let i = 0; i < existingRows.length; i++) {
    const key = String(existingRows[i][0] || '').trim();
    if (key) existingIndexById[key] = i;
  }

  const toAppend = [];
  const pendingIndexById = {};
  let updatedCount = 0;

  for (let i = 0; i < items.length; i++) {
    const row = rowFromData(items[i]);
    const id = String(row[0]);
    if (Object.prototype.hasOwnProperty.call(existingIndexById, id)) {
      existingRows[existingIndexById[id]] = row;
      updatedCount++;
    } else if (Object.prototype.hasOwnProperty.call(pendingIndexById, id)) {
      toAppend[pendingIndexById[id]] = row;
    } else {
      pendingIndexById[id] = toAppend.length;
      toAppend.push(row);
    }
  }

  if (existingRows.length > 0 && updatedCount > 0) {
    sheet.getRange(2, 1, existingRows.length, JADWAL_HEADERS.length).setValues(existingRows);
  }
  if (toAppend.length > 0) {
    const startRow = sheet.getLastRow() + 1;
    sheet.getRange(startRow, 1, toAppend.length, JADWAL_HEADERS.length).setValues(toAppend);
  }
  return items.length;
}

function deleteById(sheet, id) {
  const target = String(id || '').trim();
  if (!target) return false;
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return false;
  const idValues = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
  let deleted = false;
  for (let i = idValues.length - 1; i >= 0; i--) {
    if (String(idValues[i][0]).trim() === target) {
      sheet.deleteRow(i + 2);
      deleted = true;
    }
  }
  return deleted;
}

function getRembugColumnMap(sheet) {
  const lastCol = Math.max(sheet.getLastColumn(), 1);
  const headers = sheet.getRange(1, 1, 1, lastCol).getValues()[0].map(function(h) {
    return String(h || '').trim().toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_|_$/g, '');
  });
  function colIdx(names) {
    for (let i = 0; i < names.length; i++) {
      const idx = headers.indexOf(names[i]);
      if (idx !== -1) return idx;
    }
    return -1;
  }
  return {
    lastCol: lastCol,
    desa: colIdx(['DESA', 'KELURAHAN', 'DUSUN', 'VILLAGE']),
    rembug: colIdx(['REMBUG', 'REMBUG_PUSAT', 'NAMA_REMBUG', 'KELOMPOK', 'UNIT', 'GROUP']),
    nama: colIdx(['NAMA', 'NAMA_ANGGOTA', 'ANGGOTA', 'NAME', 'FULL_NAME']),
    kode: colIdx(['KODE_ANGGOTA', 'KODE', 'ID_ANGGOTA', 'NO_ANGGOTA']),
    telepon: colIdx(['TELEPON', 'NO_HP', 'HP', 'WA', 'NO_WA', 'WHATSAPP', 'TELP']),
    alamat: colIdx(['ALAMAT', 'ADDRESS']),
    hari: colIdx(['HARI', 'HARI_REMBUG', 'HARI_PERTEMUAN', 'JADWAL_HARI']),
    jam: colIdx(['JAM', 'JAM_REMBUG', 'WAKTU', 'WAKTU_REMBUG']),
    lokasi: colIdx(['LOKASI', 'LOKASI_REMBUG', 'TEMPAT']),
    ketua: colIdx(['KETUA', 'KETUA_REMBUG', 'KOORDINATOR', 'PJ']),
    catatan: colIdx(['CATATAN', 'KETERANGAN', 'NOTE', 'NOTES'])
  };
}

function normKey(v) {
  return String(v == null ? '' : v).trim().toUpperCase();
}

function upsertRembugFlexible(sheet, d) {
  const cols = getRembugColumnMap(sheet);
  const newDesa = String(d.desa || '').trim();
  const newRembug = String(d.rembug || '').trim();
  const targetDesa = normKey(d.old_desa || newDesa);
  const targetRembug = normKey(d.old_rembug || newRembug);

  if (cols.rembug !== -1 && targetRembug) {
    const lastRow = sheet.getLastRow();
    if (lastRow >= 2) {
      const values = sheet.getRange(2, 1, lastRow - 1, cols.lastCol).getValues();
      let updated = 0;
      for (let r = 0; r < values.length; r++) {
        const rowRembug = normKey(values[r][cols.rembug]);
        const rowDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
        if (rowRembug === targetRembug && (!targetDesa || !rowDesa || rowDesa === targetDesa)) {
          if (cols.desa !== -1 && newDesa) values[r][cols.desa] = newDesa;
          if (cols.rembug !== -1 && newRembug) values[r][cols.rembug] = newRembug;
          if (cols.hari !== -1 && d.hari) values[r][cols.hari] = d.hari;
          if (cols.jam !== -1 && d.jam) values[r][cols.jam] = asText(d.jam);
          if (cols.lokasi !== -1 && d.lokasi) values[r][cols.lokasi] = d.lokasi;
          if (cols.ketua !== -1 && d.ketua) values[r][cols.ketua] = d.ketua;
          if (cols.catatan !== -1 && d.catatan) values[r][cols.catatan] = d.catatan;
          updated++;
        }
      }
      if (updated > 0) {
        sheet.getRange(2, 1, values.length, cols.lastCol).setValues(values);
        return 'Data rembug diperbarui (' + updated + ' baris) di DATA REMBUG.';
      }
    }
  }

  const newRow = new Array(cols.lastCol).fill('');
  if (cols.desa !== -1) newRow[cols.desa] = newDesa;
  if (cols.rembug !== -1) newRow[cols.rembug] = newRembug;
  if (cols.hari !== -1) newRow[cols.hari] = d.hari || '';
  if (cols.jam !== -1) newRow[cols.jam] = d.jam ? asText(d.jam) : '';
  if (cols.lokasi !== -1) newRow[cols.lokasi] = d.lokasi || '';
  if (cols.ketua !== -1) newRow[cols.ketua] = d.ketua || '';
  if (cols.catatan !== -1) newRow[cols.catatan] = d.catatan || '';
  sheet.appendRow(newRow);
  return 'Rembug baru ditambahkan ke DATA REMBUG.';
}

function deleteRembugFlexible(sheet, d) {
  const cols = getRembugColumnMap(sheet);
  const targetDesa = normKey(d.desa);
  const targetRembug = normKey(d.rembug);
  if (cols.rembug === -1 || !targetRembug) return 0;
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return 0;
  const values = sheet.getRange(2, 1, lastRow - 1, cols.lastCol).getValues();
  let removed = 0;
  for (let r = values.length - 1; r >= 0; r--) {
    const rowRembug = normKey(values[r][cols.rembug]);
    const rowDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
    if (rowRembug === targetRembug && (!targetDesa || !rowDesa || rowDesa === targetDesa)) {
      sheet.deleteRow(r + 2);
      removed++;
    }
  }
  return removed;
}

function upsertAnggotaFlexible(sheet, d) {
  const cols = getRembugColumnMap(sheet);
  const newDesa = String(d.desa || '').trim();
  const newRembug = String(d.rembug || '').trim();
  const newNama = String(d.nama || '').trim();
  if (!newNama) return 'Nama anggota kosong.';

  const matchKeys = [
    { desa: normKey(d.old_desa), rembug: normKey(d.old_rembug), nama: normKey(d.old_nama) },
    { desa: normKey(newDesa), rembug: normKey(newRembug), nama: normKey(newNama) }
  ].filter(function(k) { return k.nama; });

  const lastRow = sheet.getLastRow();
  if (cols.nama !== -1 && lastRow >= 2) {
    const values = sheet.getRange(2, 1, lastRow - 1, cols.lastCol).getValues();
    for (let k = 0; k < matchKeys.length; k++) {
      const mk = matchKeys[k];
      for (let r = 0; r < values.length; r++) {
        const rNama = normKey(values[r][cols.nama]);
        const rRembug = cols.rembug !== -1 ? normKey(values[r][cols.rembug]) : '';
        const rDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
        if (rNama === mk.nama &&
            (!mk.rembug || !rRembug || rRembug === mk.rembug) &&
            (!mk.desa || !rDesa || rDesa === mk.desa)) {
          if (cols.desa !== -1) values[r][cols.desa] = newDesa;
          if (cols.rembug !== -1) values[r][cols.rembug] = newRembug;
          if (cols.nama !== -1) values[r][cols.nama] = newNama;
          if (cols.kode !== -1 && d.kode_anggota) values[r][cols.kode] = d.kode_anggota;
          if (cols.telepon !== -1) values[r][cols.telepon] = normalizePhoneText(d.telepon);
          if (cols.alamat !== -1 && d.alamat) values[r][cols.alamat] = d.alamat;
          if (cols.catatan !== -1 && d.catatan) values[r][cols.catatan] = d.catatan;
          sheet.getRange(r + 2, 1, 1, cols.lastCol).setValues([values[r]]);
          return 'Data anggota diperbarui di DATA REMBUG.';
        }
      }
    }
    // If this rembug had a placeholder row with empty member name, fill it instead of duplicating
    if (cols.rembug !== -1 && newRembug) {
      for (let r = 0; r < values.length; r++) {
        const rNama = normKey(values[r][cols.nama]);
        const rRembug = normKey(values[r][cols.rembug]);
        const rDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
        if (!rNama && rRembug === normKey(newRembug) && (!newDesa || !rDesa || rDesa === normKey(newDesa))) {
          if (cols.desa !== -1) values[r][cols.desa] = newDesa;
          values[r][cols.nama] = newNama;
          if (cols.kode !== -1 && d.kode_anggota) values[r][cols.kode] = d.kode_anggota;
          if (cols.telepon !== -1) values[r][cols.telepon] = normalizePhoneText(d.telepon);
          if (cols.alamat !== -1 && d.alamat) values[r][cols.alamat] = d.alamat;
          if (cols.catatan !== -1 && d.catatan) values[r][cols.catatan] = d.catatan;
          sheet.getRange(r + 2, 1, 1, cols.lastCol).setValues([values[r]]);
          return 'Anggota baru ditambahkan ke DATA REMBUG.';
        }
      }
    }
  }

  const newRow = new Array(cols.lastCol).fill('');
  if (cols.desa !== -1) newRow[cols.desa] = newDesa;
  if (cols.rembug !== -1) newRow[cols.rembug] = newRembug;
  if (cols.nama !== -1) newRow[cols.nama] = newNama;
  if (cols.kode !== -1 && d.kode_anggota) newRow[cols.kode] = d.kode_anggota;
  if (cols.telepon !== -1) newRow[cols.telepon] = normalizePhoneText(d.telepon);
  if (cols.alamat !== -1 && d.alamat) newRow[cols.alamat] = d.alamat;
  if (cols.catatan !== -1 && d.catatan) newRow[cols.catatan] = d.catatan;
  sheet.appendRow(newRow);
  return 'Anggota baru ditambahkan ke DATA REMBUG.';
}

function deleteAnggotaFlexible(sheet, d) {
  const cols = getRembugColumnMap(sheet);
  const targetDesa = normKey(d.desa);
  const targetRembug = normKey(d.rembug);
  const targetNama = normKey(d.nama);
  if (cols.nama === -1 || !targetNama) return 0;
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return 0;
  const values = sheet.getRange(2, 1, lastRow - 1, cols.lastCol).getValues();
  let removed = 0;
  for (let r = values.length - 1; r >= 0; r--) {
    const rNama = normKey(values[r][cols.nama]);
    const rRembug = cols.rembug !== -1 ? normKey(values[r][cols.rembug]) : '';
    const rDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
    if (rNama === targetNama &&
        (!targetRembug || !rRembug || rRembug === targetRembug) &&
        (!targetDesa || !rDesa || rDesa === targetDesa)) {
      sheet.deleteRow(r + 2);
      removed++;
    }
  }
  return removed;
}

function readJadwalRows(sheet) {
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return [];
  const range = sheet.getRange(2, 1, lastRow - 1, JADWAL_HEADERS.length);
  const values = range.getValues();
  const displayValues = range.getDisplayValues();
  const list = [];
  for (let i = 0; i < values.length; i++) {
    const r = values[i];
    const d = displayValues[i];
    const id = String(r[0] || '').trim();
    const nama = String(r[4] || '').trim();
    const rembug = String(r[3] || '').trim();
    if (!nama && !rembug) continue;
    const stripQuote = function(v) { return String(v == null ? '' : v).replace(/^'/, '').trim(); };
    const tgl = stripQuote(d[9] || r[9]);
    const jam = stripQuote(d[10] || r[10]);
    const diperbarui = stripQuote(d[15] || r[15]);
    list.push({
      id: id,
      keperluan: String(r[1] || 'Tagihan').trim(),
      desa: String(r[2] || '').trim(),
      rembug: rembug,
      nama: nama,
      kode_anggota: String(r[5] || '').trim(),
      telepon: stripQuote(r[6]),
      judul: String(r[7] || '').trim(),
      nominal: Number(r[8] || 0),
      tanggal: tgl,
      jam: jam,
      status: String(r[11] || 'MENUNGGU').trim(),
      catatan: String(r[12] || '').trim(),
      petugas: String(r[13] || '').trim(),
      pengingat_aktif: String(r[14] || 'YA').trim(),
      diperbarui: diperbarui
    });
  }
  return list;
}

function readChatMessages(sheet, limit) {
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return [];
  const total = lastRow - 1;
  const take = Math.min(total, limit || 300);
  const startRow = lastRow - take + 1;
  const values = sheet.getRange(startRow, 1, take, CHAT_HEADERS.length).getValues();
  const list = [];
  for (let i = 0; i < values.length; i++) {
    const r = values[i];
    const id = String(r[0] || '').trim();
    const pesan = String(r[4] || '').trim();
    if (!id || !pesan) continue;
    list.push({
      id: id,
      waktu: String(r[1] || '').replace(/^'/, '').trim(),
      pengirim: String(r[2] || 'Petugas').trim(),
      peran: String(r[3] || 'UMUM').trim(),
      pesan: pesan,
      timestamp: Number(r[5] || 0)
    });
  }
  return list;
}

function appendChatMessage(sheet, d) {
  const id = String(d.id || ('chat_' + Date.now() + '_' + Math.floor(Math.random() * 1000))).trim();
  const pesan = String(d.pesan || '').trim().substring(0, 1000);
  if (!pesan) throw new Error('Pesan kosong.');
  const lastRow = sheet.getLastRow();
  if (lastRow >= 2) {
    const checkCount = Math.min(lastRow - 1, 200);
    const startRow = lastRow - checkCount + 1;
    const ids = sheet.getRange(startRow, 1, checkCount, 1).getValues();
    for (let i = 0; i < ids.length; i++) {
      if (String(ids[i][0]).trim() === id) return id;
    }
  }
  const ts = Number(d.timestamp || Date.now());
  const waktu = d.waktu ? asText(d.waktu) : asText(new Date(ts).toISOString());
  const pengirim = String(d.pengirim || 'Petugas').trim().substring(0, 80);
  const peran = String(d.peran || 'UMUM').trim().toUpperCase();
  sheet.appendRow([id, waktu, pengirim, peran, pesan, ts]);
  return id;
}

function base64UrlEncode_(input) {
  return Utilities.base64EncodeWebSafe(input).replace(/=+$/, '');
}

function getFcmAccessToken_() {
  const cache = CacheService.getScriptCache();
  const cached = cache.get('fcm_access_token_v1');
  if (cached) return cached;

  const props = PropertiesService.getScriptProperties();
  const clientEmail = String(props.getProperty('FCM_CLIENT_EMAIL') || '').trim();
  const rawKey = String(props.getProperty('FCM_PRIVATE_KEY') || '').trim();
  if (!clientEmail || !rawKey) {
    throw new Error('Script Properties FCM_CLIENT_EMAIL / FCM_PRIVATE_KEY belum diisi.');
  }
  const privateKey = rawKey.replace(/\\n/g, '\n');

  const now = Math.floor(Date.now() / 1000);
  const header = base64UrlEncode_(JSON.stringify({ alg: 'RS256', typ: 'JWT' }));
  const claim = base64UrlEncode_(JSON.stringify({
    iss: clientEmail,
    scope: 'https://www.googleapis.com/auth/firebase.messaging',
    aud: 'https://oauth2.googleapis.com/token',
    iat: now,
    exp: now + 3600
  }));
  const unsignedJwt = header + '.' + claim;
  const sigBytes = Utilities.computeRsaSha256Signature(unsignedJwt, privateKey);
  const signedJwt = unsignedJwt + '.' + base64UrlEncode_(sigBytes);

  const resp = UrlFetchApp.fetch('https://oauth2.googleapis.com/token', {
    method: 'post',
    contentType: 'application/x-www-form-urlencoded',
    payload: {
      grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
      assertion: signedJwt
    },
    muteHttpExceptions: true
  });

  const code = resp.getResponseCode();
  const json = JSON.parse(resp.getContentText() || '{}');
  if (code < 200 || code >= 300 || !json.access_token) {
    throw new Error('Gagal ambil token OAuth FCM (' + code + '): ' + resp.getContentText());
  }

  cache.put('fcm_access_token_v1', json.access_token, 3000);
  return json.access_token;
}

function sendFcmTopicPush(topic, dataPayload) {
  const props = PropertiesService.getScriptProperties();
  const projectId = String(props.getProperty('FCM_PROJECT_ID') || DEFAULT_FCM_PROJECT_ID).trim();
  const cleanTopic = String(topic || '').trim();
  if (!projectId || !cleanTopic) return false;

  const strData = {};
  Object.keys(dataPayload || {}).forEach(function(key) {
    strData[key] = String(dataPayload[key] == null ? '' : dataPayload[key]);
  });

  const token = getFcmAccessToken_();
  const url = 'https://fcm.googleapis.com/v1/projects/' + encodeURIComponent(projectId) + '/messages:send';
  const payload = {
    message: {
      topic: cleanTopic,
      data: strData,
      android: {
        priority: 'HIGH'
      }
    }
  };

  const resp = UrlFetchApp.fetch(url, {
    method: 'post',
    contentType: 'application/json',
    headers: { Authorization: 'Bearer ' + token },
    payload: JSON.stringify(payload),
    muteHttpExceptions: true
  });

  const code = resp.getResponseCode();
  if (code < 200 || code >= 300) {
    Logger.log('FCM send error (' + code + '): ' + resp.getContentText());
    return false;
  }
  return true;
}

/**
 * Jalankan fungsi testSetup() sekali di editor Apps Script
 * untuk memberi izin akses Spreadsheet dan memeriksa semua sheet.
 */
function testSetup() {
  const ss = getSpreadsheet();
  const jadwal = getOrCreateSheet(SHEET_JADWAL, JADWAL_HEADERS);
  const chat = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
  const rembug = findSheetFlexible(ss, SHEET_REMBUG);
  Logger.log('Spreadsheet OK: ' + ss.getName());
  Logger.log('DATA JADWAL baris: ' + jadwal.getLastRow());
  Logger.log('DATA CHAT baris: ' + chat.getLastRow());
  Logger.log('DATA REMBUG ditemukan: ' + (rembug ? 'YA (' + rembug.getLastRow() + ' baris)' : 'BELUM ADA'));
}

function jsonOk(message, extra) {
  const payload = Object.assign({ ok: true, message: message }, extra || {});
  return ContentService
    .createTextOutput(JSON.stringify(payload))
    .setMimeType(ContentService.MimeType.JSON);
}

function jsonErr(error) {
  return ContentService
    .createTextOutput(JSON.stringify({ ok: false, error: error }))
    .setMimeType(ContentService.MimeType.JSON);
}"""
}
