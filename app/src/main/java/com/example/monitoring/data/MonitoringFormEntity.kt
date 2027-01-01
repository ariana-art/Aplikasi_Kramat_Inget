package com.example.monitoring.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "monitoring_forms")
data class MonitoringFormEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val namaAnggota: String,
    val noAnggota: String,
    val noPembiayaan: String,
    val petugasLapangan: String,
    val tanggalKunjungan: String,
    val plafonPembiayaan: String,
    val isReady: Boolean,
    val hasWarning: Boolean,
    val payloadJson: String,
    val updatedAt: Long,
)

fun MonitoringForm.toEntity(): MonitoringFormEntity = MonitoringFormEntity(
    id = id,
    namaAnggota = namaAnggota.trim(),
    noAnggota = noAnggota.trim(),
    noPembiayaan = noPembiayaan.trim(),
    petugasLapangan = petugasLapangan.trim(),
    tanggalKunjungan = tanggalKunjungan.trim(),
    plafonPembiayaan = plafonPembiayaan.filter { it.isDigit() },
    isReady = isReadyToPrint,
    hasWarning = hasWarningCondition,
    payloadJson = toJsonString(includeLocalPhotoPaths = true),
    updatedAt = System.currentTimeMillis(),
)

fun MonitoringFormEntity.toDomain(): MonitoringForm {
    val parsed = MonitoringForm.fromJsonString(payloadJson) ?: MonitoringForm(
        namaAnggota = namaAnggota,
        noAnggota = noAnggota,
        noPembiayaan = noPembiayaan,
        petugasLapangan = petugasLapangan,
        tanggalKunjungan = tanggalKunjungan,
        plafonPembiayaan = plafonPembiayaan,
    )
    return parsed.copy(id = id, updatedAt = updatedAt)
}
