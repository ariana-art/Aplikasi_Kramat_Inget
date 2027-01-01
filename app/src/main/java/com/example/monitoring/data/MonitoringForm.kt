package com.example.monitoring.data

import org.json.JSONObject
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class KesesuaianPembiayaan(val label: String) {
    SESUAI("Sesuai"),
    SEBAGIAN_SESUAI("Sebagian Sesuai"),
    TIDAK_SESUAI("Tidak Sesuai");

    companion object {
        fun fromName(name: String?): KesesuaianPembiayaan? =
            entries.firstOrNull { it.name == name }
    }
}

enum class KondisiUsaha(val label: String) {
    BAIK("Baik"),
    CUKUP("Cukup"),
    KURANG("Kurang"),
    TIDAK_ADA_USAHA("Tidak Ada Usaha");

    companion object {
        fun fromName(name: String?): KondisiUsaha? =
            entries.firstOrNull { it.name == name }
    }
}

enum class KemampuanBayar(val label: String) {
    LANCAR("Lancar"),
    TERDAPAT_KENDALA("Terdapat Kendala"),
    TIDAK_MAMPU("Tidak Mampu");

    companion object {
        fun fromName(name: String?): KemampuanBayar? =
            entries.firstOrNull { it.name == name }
    }
}

data class MonitoringForm(
    val id: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis(),

    // A. DATA ANGGOTA
    val namaAnggota: String = "",
    val noAnggota: String = "",
    val noPembiayaan: String = "",
    val jenisPembiayaan: String = "",
    val plafonPembiayaan: String = "", // stored as digits only, displayed as Rp. 10.000.000
    val tanggalAkad: String = "",
    val tenorBulan: String = "",
    val tanggalPencairan: String = "",

    // B. DATA KUNJUNGAN
    val tanggalKunjungan: String = "",
    val waktuKunjungan: String = "",
    val petugasLapangan: String = "",
    val metodeRumah: Boolean = false,
    val metodeTempatUsaha: Boolean = false,
    val metodeLainnya: Boolean = false,
    val metodeLainnyaText: String = "",
    val alamatKunjungan: String = "",
    val namaYangDitemui: String = "",
    val hubunganDenganAnggota: String = "",

    // C. HASIL MONITORING
    val kesesuaian: KesesuaianPembiayaan? = null,
    val kesesuaianUraian: String = "",
    val kondisiUsaha: KondisiUsaha? = null,
    val kondisiUsahaUraian: String = "",
    val kemampuanBayar: KemampuanBayar? = null,
    val kemampuanBayarUraian: String = "",
    val temuanLain: String = "",

    // D. DOKUMENTASI (Checklist) + optional photo paths in internal filesDir
    val docFotoRumah: Boolean = false,
    val docFotoRumahPath: String = "",
    val docFotoUsaha: Boolean = false,
    val docFotoUsahaPath: String = "",
    val docFotoAset: Boolean = false,
    val docFotoAsetPath: String = "",
    val docPendukungLain: Boolean = false,
    val docPendukungLainPath: String = "",
    val docCatatan: String = "",

    // E. TINDAK LANJUT
    val rekTidakAda: Boolean = false,
    val rekEdukasi: Boolean = false,
    val rekPendampingan: Boolean = false,
    val rekRestrukturisasi: Boolean = false,
    val rekLainnya: Boolean = false,
    val rekLainnyaText: String = "",
    val targetTindakLanjut: String = "",
    val tanggalTindakLanjut: String = "",
    val uraianTindakLanjut: String = "",

    // TANDA TANGAN
    val ttdPetugasData: String = "",
    val ttdPetugasNama: String = "",
    val ttdPetugasTanggal: String = "",
    val ttdCabangData: String = "",
    val ttdCabangNama: String = "",
    val ttdCabangTanggal: String = "",
    val ttdRegionalData: String = "",
    val ttdRegionalNama: String = "",
    val ttdRegionalTanggal: String = "",
) {
    val isSectionAComplete: Boolean
        get() = namaAnggota.isNotBlank() && noAnggota.isNotBlank() && plafonPembiayaan.isNotBlank()

    val isSectionBComplete: Boolean
        get() = tanggalKunjungan.isNotBlank() && petugasLapangan.isNotBlank() &&
            (metodeRumah || metodeTempatUsaha || metodeLainnya)

    val isSectionCComplete: Boolean
        get() = kesesuaian != null && kondisiUsaha != null && kemampuanBayar != null

    val isSectionDComplete: Boolean
        get() = docFotoRumah || docFotoUsaha || docFotoAset || docPendukungLain || docCatatan.isNotBlank()

    val isSectionEComplete: Boolean
        get() = rekTidakAda || rekEdukasi || rekPendampingan || rekRestrukturisasi || rekLainnya ||
            uraianTindakLanjut.isNotBlank()

    val isReadyToPrint: Boolean
        get() = isSectionAComplete && isSectionBComplete && isSectionCComplete

    val completedSectionsCount: Int
        get() = listOf(
            isSectionAComplete,
            isSectionBComplete,
            isSectionCComplete,
            isSectionDComplete,
            isSectionEComplete
        ).count { it }

    val hasAnyPhoto: Boolean
        get() = docFotoRumahPath.isNotBlank() || docFotoUsahaPath.isNotBlank() ||
            docFotoAsetPath.isNotBlank() || docPendukungLainPath.isNotBlank()

    val hasWarningCondition: Boolean
        get() = kesesuaian == KesesuaianPembiayaan.TIDAK_SESUAI ||
            kesesuaian == KesesuaianPembiayaan.SEBAGIAN_SESUAI ||
            kondisiUsaha == KondisiUsaha.KURANG ||
            kondisiUsaha == KondisiUsaha.TIDAK_ADA_USAHA ||
            kemampuanBayar == KemampuanBayar.TERDAPAT_KENDALA ||
            kemampuanBayar == KemampuanBayar.TIDAK_MAMPU

    fun attachedPhotos(): List<Pair<String, String>> = buildList {
        if (docFotoRumahPath.isNotBlank()) add("Foto Rumah / Tempat Usaha" to docFotoRumahPath)
        if (docFotoUsahaPath.isNotBlank()) add("Foto Usaha / Kegiatan" to docFotoUsahaPath)
        if (docFotoAsetPath.isNotBlank()) add("Foto Barang / Aset (Jika Ada)" to docFotoAsetPath)
        if (docPendukungLainPath.isNotBlank()) add("Dokumen Pendukung Lainnya" to docPendukungLainPath)
    }

    fun suggestedFileName(extension: String): String {
        val cleanName = namaAnggota.trim()
            .replace(Regex("[^a-zA-Z0-9\\s_-]"), "")
            .replace(Regex("\\s+"), "_")
            .take(28)
            .ifBlank { "Blank" }
        val datePart = tanggalKunjungan.trim()
            .replace("/", "-")
            .replace(Regex("[^0-9-]"), "")
            .ifBlank { SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date()) }
        return "Monitoring_${cleanName}_${datePart}.$extension"
    }

    fun toJsonString(includeLocalPhotoPaths: Boolean = false): String {
        val obj = JSONObject().apply {
            put("schema", "form_monitoring_pembiayaan_v1")
            put("namaAnggota", namaAnggota)
            put("noAnggota", noAnggota)
            put("noPembiayaan", noPembiayaan)
            put("jenisPembiayaan", jenisPembiayaan)
            put("plafonPembiayaan", plafonPembiayaan)
            put("tanggalAkad", tanggalAkad)
            put("tenorBulan", tenorBulan)
            put("tanggalPencairan", tanggalPencairan)

            put("tanggalKunjungan", tanggalKunjungan)
            put("waktuKunjungan", waktuKunjungan)
            put("petugasLapangan", petugasLapangan)
            put("metodeRumah", metodeRumah)
            put("metodeTempatUsaha", metodeTempatUsaha)
            put("metodeLainnya", metodeLainnya)
            put("metodeLainnyaText", metodeLainnyaText)
            put("alamatKunjungan", alamatKunjungan)
            put("namaYangDitemui", namaYangDitemui)
            put("hubunganDenganAnggota", hubunganDenganAnggota)

            put("kesesuaian", kesesuaian?.name ?: "")
            put("kesesuaianUraian", kesesuaianUraian)
            put("kondisiUsaha", kondisiUsaha?.name ?: "")
            put("kondisiUsahaUraian", kondisiUsahaUraian)
            put("kemampuanBayar", kemampuanBayar?.name ?: "")
            put("kemampuanBayarUraian", kemampuanBayarUraian)
            put("temuanLain", temuanLain)

            put("docFotoRumah", docFotoRumah)
            put("docFotoUsaha", docFotoUsaha)
            put("docFotoAset", docFotoAset)
            put("docPendukungLain", docPendukungLain)
            put("docCatatan", docCatatan)
            if (includeLocalPhotoPaths) {
                put("docFotoRumahPath", docFotoRumahPath)
                put("docFotoUsahaPath", docFotoUsahaPath)
                put("docFotoAsetPath", docFotoAsetPath)
                put("docPendukungLainPath", docPendukungLainPath)
            }

            put("rekTidakAda", rekTidakAda)
            put("rekEdukasi", rekEdukasi)
            put("rekPendampingan", rekPendampingan)
            put("rekRestrukturisasi", rekRestrukturisasi)
            put("rekLainnya", rekLainnya)
            put("rekLainnyaText", rekLainnyaText)
            put("targetTindakLanjut", targetTindakLanjut)
            put("tanggalTindakLanjut", tanggalTindakLanjut)
            put("uraianTindakLanjut", uraianTindakLanjut)

            put("ttdPetugasData", ttdPetugasData)
            put("ttdPetugasNama", ttdPetugasNama)
            put("ttdPetugasTanggal", ttdPetugasTanggal)
            put("ttdCabangData", ttdCabangData)
            put("ttdCabangNama", ttdCabangNama)
            put("ttdCabangTanggal", ttdCabangTanggal)
            put("ttdRegionalData", ttdRegionalData)
            put("ttdRegionalNama", ttdRegionalNama)
            put("ttdRegionalTanggal", ttdRegionalTanggal)
        }
        return obj.toString()
    }

    companion object {
        fun fromJsonString(json: String): MonitoringForm? {
            return runCatching {
                val obj = JSONObject(json)
                if (obj.optString("schema") != "form_monitoring_pembiayaan_v1" &&
                    !obj.has("namaAnggota")
                ) {
                    return null
                }
                MonitoringForm(
                    namaAnggota = obj.optString("namaAnggota"),
                    noAnggota = obj.optString("noAnggota"),
                    noPembiayaan = obj.optString("noPembiayaan"),
                    jenisPembiayaan = obj.optString("jenisPembiayaan"),
                    plafonPembiayaan = obj.optString("plafonPembiayaan"),
                    tanggalAkad = obj.optString("tanggalAkad"),
                    tenorBulan = obj.optString("tenorBulan"),
                    tanggalPencairan = obj.optString("tanggalPencairan"),

                    tanggalKunjungan = obj.optString("tanggalKunjungan"),
                    waktuKunjungan = obj.optString("waktuKunjungan"),
                    petugasLapangan = obj.optString("petugasLapangan"),
                    metodeRumah = obj.optBoolean("metodeRumah"),
                    metodeTempatUsaha = obj.optBoolean("metodeTempatUsaha"),
                    metodeLainnya = obj.optBoolean("metodeLainnya"),
                    metodeLainnyaText = obj.optString("metodeLainnyaText"),
                    alamatKunjungan = obj.optString("alamatKunjungan"),
                    namaYangDitemui = obj.optString("namaYangDitemui"),
                    hubunganDenganAnggota = obj.optString("hubunganDenganAnggota"),

                    kesesuaian = KesesuaianPembiayaan.fromName(obj.optString("kesesuaian")),
                    kesesuaianUraian = obj.optString("kesesuaianUraian"),
                    kondisiUsaha = KondisiUsaha.fromName(obj.optString("kondisiUsaha")),
                    kondisiUsahaUraian = obj.optString("kondisiUsahaUraian"),
                    kemampuanBayar = KemampuanBayar.fromName(obj.optString("kemampuanBayar")),
                    kemampuanBayarUraian = obj.optString("kemampuanBayarUraian"),
                    temuanLain = obj.optString("temuanLain"),

                    docFotoRumah = obj.optBoolean("docFotoRumah"),
                    docFotoRumahPath = obj.optString("docFotoRumahPath"),
                    docFotoUsaha = obj.optBoolean("docFotoUsaha"),
                    docFotoUsahaPath = obj.optString("docFotoUsahaPath"),
                    docFotoAset = obj.optBoolean("docFotoAset"),
                    docFotoAsetPath = obj.optString("docFotoAsetPath"),
                    docPendukungLain = obj.optBoolean("docPendukungLain"),
                    docPendukungLainPath = obj.optString("docPendukungLainPath"),
                    docCatatan = obj.optString("docCatatan"),

                    rekTidakAda = obj.optBoolean("rekTidakAda"),
                    rekEdukasi = obj.optBoolean("rekEdukasi"),
                    rekPendampingan = obj.optBoolean("rekPendampingan"),
                    rekRestrukturisasi = obj.optBoolean("rekRestrukturisasi"),
                    rekLainnya = obj.optBoolean("rekLainnya"),
                    rekLainnyaText = obj.optString("rekLainnyaText"),
                    targetTindakLanjut = obj.optString("targetTindakLanjut"),
                    tanggalTindakLanjut = obj.optString("tanggalTindakLanjut"),
                    uraianTindakLanjut = obj.optString("uraianTindakLanjut"),

                    ttdPetugasData = obj.optString("ttdPetugasData"),
                    ttdPetugasNama = obj.optString("ttdPetugasNama"),
                    ttdPetugasTanggal = obj.optString("ttdPetugasTanggal"),
                    ttdCabangData = obj.optString("ttdCabangData"),
                    ttdCabangNama = obj.optString("ttdCabangNama"),
                    ttdCabangTanggal = obj.optString("ttdCabangTanggal"),
                    ttdRegionalData = obj.optString("ttdRegionalData"),
                    ttdRegionalNama = obj.optString("ttdRegionalNama"),
                    ttdRegionalTanggal = obj.optString("ttdRegionalTanggal"),
                )
            }.getOrNull()
        }

        fun formatRupiahDigits(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            if (digits.isEmpty()) return ""
            val value = digits.toLongOrNull() ?: return digits
            val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            return DecimalFormat("#,###", symbols).format(value)
        }

        fun todayFormatted(): String =
            SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")).format(Date())

        fun nowTimeFormatted(): String =
            SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date()) + " WIB"
    }
}
