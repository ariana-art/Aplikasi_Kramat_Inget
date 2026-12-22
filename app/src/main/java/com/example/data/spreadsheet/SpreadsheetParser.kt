package com.example.data.spreadsheet

import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.Rembug
import com.example.data.model.SpreadsheetParseResult
import com.example.data.model.SpreadsheetRowInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object SpreadsheetParser {

    const val TEMPLATE_HEADER =
        "kode_anggota,nama,telepon,rembug,hari_rembug,jam_rembug,lokasi_rembug,ketua_rembug,alamat,tagihan,nominal,jatuh_tempo,status,catatan"

    val SAMPLE_TEMPLATE_CSV = buildString {
        appendLine(TEMPLATE_HEADER)
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        cal.add(Calendar.DAY_OF_YEAR, 2)
        val date1 = sdf.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, 5)
        val date2 = sdf.format(cal.time)
        appendLine("AGT-001,Budi Santoso,081234567890,Rembug Melati,Senin,09:00,Balai RT 01,Bu Rina,Jl. Mawar No. 12,Iuran Bulanan,150000,$date1,BELUM,Hubungi pagi")
        appendLine("AGT-002,Siti Aminah,085612345678,Rembug Anggrek,Rabu,14:00,Rumah Pak Joko,Pak Joko,Jl. Melati No. 5,Angsuran Ke-3,250000,$date2,BELUM,Via transfer bank")
    }.trim()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun normalizeGoogleSheetsUrl(rawUrl: String): String {
        val url = rawUrl.trim()
        if (url.isEmpty()) return ""
        if (url.contains("output=csv", ignoreCase = true) ||
            url.contains("format=csv", ignoreCase = true)
        ) {
            return url
        }
        val docIdRegex = Regex("https://docs\\.google\\.com/spreadsheets/d/([a-zA-Z0-9\\-_]+)")
        val match = docIdRegex.find(url)
        if (match != null) {
            val docId = match.groupValues[1]
            val gidMatch = Regex("[?#&]gid=(\\d+)").find(url)
            val gidParam = if (gidMatch != null) "&gid=${gidMatch.groupValues[1]}" else ""
            return "https://docs.google.com/spreadsheets/d/$docId/export?format=csv$gidParam"
        }
        return url
    }

    suspend fun fetchCsvFromUrl(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val normalized = normalizeGoogleSheetsUrl(rawUrl)
            require(
                normalized.startsWith("https://", ignoreCase = true) ||
                    normalized.startsWith("http://", ignoreCase = true)
            ) {
                "URL harus diawali https:// atau http://"
            }
            val request = Request.Builder()
                .url(normalized)
                .header("Accept", "text/csv,text/plain;q=0.9,*/*;q=0.8")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Gagal mengambil spreadsheet (kode HTTP ${response.code}). Pastikan link publik/CSV aktif."
                        )
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Isi spreadsheet kosong.")
                    )
                }
                if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                    body.trimStart().startsWith("<html", ignoreCase = true)
                ) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Tautan mengarah ke halaman HTML. Aktifkan 'Publikasikan ke web' format CSV di Google Sheets."
                        )
                    )
                }
                Result.success(body)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseCsv(rawText: String): SpreadsheetParseResult {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) {
            return SpreadsheetParseResult(emptyList(), 0, listOf("Data spreadsheet kosong."))
        }
        val lines = cleaned.split(Regex("\\r?\\n")).filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return SpreadsheetParseResult(emptyList(), 0, listOf("Tidak ada baris yang dapat dibaca."))
        }

        val delimiter = detectDelimiter(lines.first())
        val firstCells = parseDelimitedLine(lines.first(), delimiter)
        val hasHeader = firstCells.any { cell ->
            val key = cell.lowercase(Locale.ROOT)
            key.contains("nama") || key.contains("name") ||
                key.contains("tagihan") || key.contains("nominal") ||
                key.contains("rembug") || key.contains("kode")
        }

        val headerMap: Map<String, Int>
        val startIndex: Int
        if (hasHeader) {
            headerMap = firstCells.mapIndexed { index, raw ->
                normalizeHeader(raw) to index
            }.toMap()
            startIndex = 1
        } else {
            headerMap = mapOf(
                "kode_anggota" to 0,
                "nama" to 1,
                "telepon" to 2,
                "rembug" to 3,
                "alamat" to 4,
                "tagihan" to 5,
                "nominal" to 6,
                "jatuh_tempo" to 7,
                "status" to 8,
                "catatan" to 9
            )
            startIndex = 0
        }

        val parsedRows = mutableListOf<SpreadsheetRowInput>()
        val errors = mutableListOf<String>()
        var skipped = 0

        for (lineIdx in startIndex until lines.size) {
            val cells = parseDelimitedLine(lines[lineIdx], delimiter)
            val rowNumber = lineIdx + 1

            fun col(vararg aliases: String): String {
                for (alias in aliases) {
                    val idx = headerMap[alias]
                    if (idx != null && idx in cells.indices) {
                        return cells[idx].trim()
                    }
                }
                return ""
            }

            val name = col("nama", "nama_anggota", "anggota", "name", "full_name")
            val village = col("desa", "kelurahan", "village", "dusun")
            val rembugName = col("rembug", "rembug_pusat", "kelompok", "unit", "rt", "rw", "wilayah", "group", "grup")
            if (name.isBlank() && rembugName.isBlank()) {
                skipped++
                errors.add("Baris $rowNumber: nama anggota dan rembug kosong.")
                continue
            }

            val code = if (name.isBlank()) "" else col("kode_anggota", "kode", "id_anggota", "code", "nik", "no_anggota")
                .ifBlank { "AGT-${rowNumber.toString().padStart(4, '0')}" }
            val phone = col("telepon", "hp", "no_hp", "wa", "whatsapp", "phone")
            val rembugDay = col("hari_rembug", "hari", "jadwal_hari")
            val rembugTime = col("jam_rembug", "jam", "waktu_rembug")
            val rembugLocation = col("lokasi_rembug", "lokasi", "tempat")
            val rembugLeader = col("ketua_rembug", "ketua", "pj", "petugas")
            val address = col("alamat", "address").ifBlank { if (village.isNotBlank()) "Desa $village" else "" }
            val title = col("tagihan", "judul", "keterangan", "jenis", "bill", "title")
            val rawAmount = col("nominal", "jumlah", "tagihan_rp", "amount", "total", "biaya")
            val amount = parseAmount(rawAmount)
            val rawDate = col("jatuh_tempo", "tanggal", "tgl", "due_date", "tempo")
            val dueMillis = parseDateMillis(rawDate)
            val status = parseStatus(col("status", "ket_status"))
            val notes = col("catatan", "note", "notes", "info")

            if (amount < 0L) {
                skipped++
                errors.add("Baris $rowNumber: nominal '$rawAmount' tidak valid.")
                continue
            }

            parsedRows.add(
                SpreadsheetRowInput(
                    memberCode = code.take(40),
                    fullName = name.take(120),
                    phone = phone.take(30),
                    village = village.take(80),
                    rembugName = rembugName.take(100),
                    rembugDay = rembugDay.take(24),
                    rembugTime = rembugTime.take(10),
                    rembugLocation = rembugLocation.take(120),
                    rembugLeader = rembugLeader.take(80),
                    address = address.take(250),
                    billTitle = title.take(160),
                    amount = amount.coerceIn(0L, 1_000_000_000_000L),
                    dueDateMillis = dueMillis,
                    status = status,
                    notes = notes.take(600)
                )
            )
        }

        return SpreadsheetParseResult(
            rows = parsedRows,
            skippedLines = skipped,
            errors = errors
        )
    }

    fun exportBillsToCsv(bills: List<Bill>, rembugList: List<Rembug>): String = buildString {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val rembugByName = rembugList.associateBy { it.name.lowercase(Locale.ROOT) }
        appendLine(TEMPLATE_HEADER)
        for (bill in bills) {
            val statusLabel = when (bill.effectiveStatus()) {
                BillStatus.PAID -> "LUNAS"
                BillStatus.OVERDUE -> "TERLAMBAT"
                BillStatus.PENDING -> "BELUM"
            }
            val rembug = rembugByName[bill.groupName.lowercase(Locale.ROOT)]
            val dateStr = if (bill.dueDateMillis > 0L) sdf.format(bill.dueDateMillis) else ""
            appendLine(
                listOf(
                    csvEscape(bill.memberCode),
                    csvEscape(bill.memberName),
                    csvEscape(bill.memberPhone),
                    csvEscape(bill.groupName),
                    csvEscape(rembug?.meetingDay.orEmpty()),
                    csvEscape(rembug?.meetingTime.orEmpty()),
                    csvEscape(rembug?.location.orEmpty()),
                    csvEscape(rembug?.leaderName.orEmpty()),
                    csvEscape(""),
                    csvEscape(bill.title),
                    bill.amount.toString(),
                    dateStr,
                    statusLabel,
                    csvEscape(bill.notes)
                ).joinToString(",")
            )
        }
    }.trim()

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"') || clean.contains(';')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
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

    private fun normalizeHeader(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return when (lower) {
            "kode_anggota", "kode", "id_anggota", "no_anggota", "member_code", "code" -> "kode_anggota"
            "nama", "nama_anggota", "anggota", "name", "full_name", "fullname" -> "nama"
            "telepon", "no_hp", "hp", "wa", "whatsapp", "no_wa", "phone", "telp" -> "telepon"
            "desa", "kelurahan", "village", "dusun" -> "desa"
            "rembug", "rembug_pusat", "kelompok", "nama_rembug", "unit", "wilayah", "rt", "rw", "grup", "group", "group_name" -> "rembug"
            "hari_rembug", "hari", "jadwal_rembug", "jadwal_hari" -> "hari_rembug"
            "jam_rembug", "jam", "waktu_rembug", "waktu" -> "jam_rembug"
            "lokasi_rembug", "lokasi", "tempat", "tempat_rembug" -> "lokasi_rembug"
            "ketua_rembug", "ketua", "pj", "penanggung_jawab", "petugas" -> "ketua_rembug"
            "alamat", "address" -> "alamat"
            "tagihan", "judul", "judul_tagihan", "keterangan", "jenis", "bill", "title" -> "tagihan"
            "nominal", "jumlah", "total", "biaya", "amount", "tagihan_rp", "nilai" -> "nominal"
            "jatuh_tempo", "tgl_jatuh_tempo", "tanggal", "tgl", "due_date", "tempo" -> "jatuh_tempo"
            "status", "status_bayar", "ket_status" -> "status"
            "catatan", "note", "notes", "info" -> "catatan"
            else -> lower
        }
    }

    private fun parseAmount(raw: String): Long {
        if (raw.isBlank()) return 0L
        val stripped = raw
            .replace("Rp", "", ignoreCase = true)
            .replace("IDR", "", ignoreCase = true)
            .replace(" ", "")
            .trim()
        val normalized = when {
            stripped.contains(',') && stripped.contains('.') -> {
                if (stripped.lastIndexOf(',') > stripped.lastIndexOf('.')) {
                    stripped.replace(".", "").substringBefore(',')
                } else {
                    stripped.replace(",", "").substringBefore('.')
                }
            }
            stripped.count { it == '.' } > 1 -> stripped.replace(".", "")
            stripped.contains('.') && stripped.substringAfterLast('.').length == 3 ->
                stripped.replace(".", "")
            stripped.contains(',') && stripped.substringAfterLast(',').length == 3 ->
                stripped.replace(",", "")
            else -> stripped.substringBefore(',').substringBefore('.')
        }
        return normalized.filter { it.isDigit() }.toLongOrNull() ?: -1L
    }

    private fun parseDateMillis(raw: String): Long {
        val text = raw.trim()
        val formats = listOf(
            "yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy",
            "d/M/yyyy", "d-M-yyyy", "yyyy/MM/dd", "dd MMM yyyy"
        )
        val localeId = Locale.forLanguageTag("id-ID")
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, if (pattern.contains("MMM")) localeId else Locale.US)
                sdf.isLenient = false
                val date = sdf.parse(text)
                if (date != null) {
                    val cal = Calendar.getInstance().apply {
                        time = date
                        set(Calendar.HOUR_OF_DAY, 9)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    return cal.timeInMillis
                }
            } catch (_: Exception) {
                // next pattern
            }
        }
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 3)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun parseStatus(raw: String): BillStatus {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return when {
            lower.contains("lunas") || lower.contains("paid") || lower.contains("sudah") -> BillStatus.PAID
            lower.contains("lewat") || lower.contains("terlambat") || lower.contains("overdue") -> BillStatus.OVERDUE
            else -> BillStatus.PENDING
        }
    }
}
