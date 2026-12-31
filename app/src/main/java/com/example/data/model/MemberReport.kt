package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Satu laporan (report) anggota berupa foto ber-watermark.
 * Lokasi & waktu diambil otomatis dari perangkat saat foto diambil.
 */
data class MemberReport(
    val id: String,
    val memberName: String,
    val memberCode: String = "",
    val rembugName: String,
    val village: String,
    val photoPath: String,
    val latitude: Double?,
    val longitude: Double?,
    val address: String,
    val capturedAtMillis: Long,
    val note: String,
    val createdBy: String,
    /** Link foto di Google Drive setelah diunggah (kosong bila masih lokal). */
    val photoUrl: String = "",
    val uploadedAtMillis: Long = 0L,
    /**
     * true = report masuk antrean unggah otomatis (semi-online): tersimpan di HP
     * dan akan dikirim sendiri begitu sinyal tersedia. false = lokal saja
     * (petugas mematikan opsi kirim) atau sudah terkirim.
     */
    val syncPending: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("memberName", memberName)
        put("memberCode", memberCode)
        put("rembugName", rembugName)
        put("village", village)
        put("photoPath", photoPath)
        put("latitude", latitude ?: JSONObject.NULL)
        put("longitude", longitude ?: JSONObject.NULL)
        put("address", address)
        put("capturedAtMillis", capturedAtMillis)
        put("note", note)
        put("createdBy", createdBy)
        put("photoUrl", photoUrl)
        put("uploadedAtMillis", uploadedAtMillis)
        put("syncPending", syncPending)
    }

    /** Baris singkat untuk ditampilkan di daftar. */
    fun coordinateText(): String {
        val lat = latitude ?: return "-"
        val lng = longitude ?: return "-"
        return String.format(java.util.Locale.US, "%.6f, %.6f", lat, lng)
    }

    /**
     * Link Google Maps untuk lokasi report.
     * Dipakai saat membuka peta maupun saat report dibagikan ke aplikasi lain.
     */
    fun mapsUrl(): String? {
        val lat = latitude
        val lng = longitude
        if (lat != null && lng != null) {
            return String.format(
                java.util.Locale.US,
                "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f",
                lat,
                lng
            )
        }
        if (address.isNotBlank()) {
            val query = runCatching {
                java.net.URLEncoder.encode(address, "UTF-8")
            }.getOrDefault(address.replace(" ", "+"))
            return "https://www.google.com/maps/search/?api=1&query=$query"
        }
        return null
    }

    /** Teks lengkap saat report dibagikan (link Maps otomatis bisa diklik). */
    fun shareText(): String = buildString {
        appendLine("Report Anggota - Kramat Inget")
        appendLine("Nama: ${memberName.ifBlank { "-" }}")
        if (memberCode.isNotBlank()) appendLine("Kode: $memberCode")
        appendLine("Rembug: ${rembugName.ifBlank { "-" }}")
        appendLine("Desa: ${village.ifBlank { "-" }}")
        appendLine("Waktu: ${formatDateTime(capturedAtMillis)}")
        appendLine("Koordinat: ${coordinateText()}")
        mapsUrl()?.let { appendLine("Maps: $it") }
        if (address.isNotBlank()) appendLine("Alamat: $address")
        if (note.isNotBlank()) appendLine("Keterangan: $note")
        appendLine("Petugas: ${createdBy.ifBlank { "-" }}")
        if (photoUrl.isNotBlank()) append("Foto: $photoUrl")
    }.trim()

    companion object {
        fun fromJson(json: JSONObject): MemberReport = MemberReport(
            id = json.optString("id"),
            memberName = json.optString("memberName"),
            memberCode = json.optString("memberCode"),
            rembugName = json.optString("rembugName"),
            village = json.optString("village"),
            photoPath = json.optString("photoPath"),
            latitude = if (json.isNull("latitude")) null else json.optDouble("latitude"),
            longitude = if (json.isNull("longitude")) null else json.optDouble("longitude"),
            address = json.optString("address"),
            capturedAtMillis = json.optLong("capturedAtMillis"),
            note = json.optString("note"),
            createdBy = json.optString("createdBy"),
            photoUrl = json.optString("photoUrl"),
            uploadedAtMillis = json.optLong("uploadedAtMillis"),
            // Data lama tanpa field ini: anggap menunggu unggah bila belum ada link foto,
            // agar report yang dulu gagal terkirim ikut terkirim otomatis.
            syncPending = if (json.has("syncPending")) {
                json.optBoolean("syncPending", false)
            } else {
                json.optString("photoUrl").isBlank()
            }
        )

        fun listFromJson(raw: String?): List<MemberReport> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        add(fromJson(item))
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun listToJson(items: List<MemberReport>): String {
            val array = JSONArray()
            items.forEach { array.put(it.toJson()) }
            return array.toString()
        }
    }
}
