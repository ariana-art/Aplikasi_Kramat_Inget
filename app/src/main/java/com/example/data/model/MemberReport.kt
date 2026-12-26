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
    val rembugName: String,
    val village: String,
    val photoPath: String,
    val latitude: Double?,
    val longitude: Double?,
    val address: String,
    val capturedAtMillis: Long,
    val note: String,
    val createdBy: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("memberName", memberName)
        put("rembugName", rembugName)
        put("village", village)
        put("photoPath", photoPath)
        put("latitude", latitude ?: JSONObject.NULL)
        put("longitude", longitude ?: JSONObject.NULL)
        put("address", address)
        put("capturedAtMillis", capturedAtMillis)
        put("note", note)
        put("createdBy", createdBy)
    }

    /** Baris singkat untuk ditampilkan di daftar. */
    fun coordinateText(): String {
        val lat = latitude ?: return "-"
        val lng = longitude ?: return "-"
        return String.format(java.util.Locale.US, "%.6f, %.6f", lat, lng)
    }

    companion object {
        fun fromJson(json: JSONObject): MemberReport = MemberReport(
            id = json.optString("id"),
            memberName = json.optString("memberName"),
            rembugName = json.optString("rembugName"),
            village = json.optString("village"),
            photoPath = json.optString("photoPath"),
            latitude = if (json.isNull("latitude")) null else json.optDouble("latitude"),
            longitude = if (json.isNull("longitude")) null else json.optDouble("longitude"),
            address = json.optString("address"),
            capturedAtMillis = json.optLong("capturedAtMillis"),
            note = json.optString("note"),
            createdBy = json.optString("createdBy")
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
