package com.example

import com.example.data.model.MemberReport
import com.example.data.model.TransferProof
import com.example.notifications.PendingUploadSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Antrean semi-online: hanya data yang dipilih untuk dikirim dan belum
 * terkonfirmasi server yang boleh diunggah otomatis.
 */
class SemiOnlineQueueUnitTest {

    private fun proof(syncPending: Boolean, photoUrl: String = "") = TransferProof(
        id = "proof_1",
        memberName = "Siti",
        photoPath = "/tmp/foto.jpg",
        photoUrl = photoUrl,
        syncPending = syncPending
    )

    private fun report(syncPending: Boolean, photoUrl: String = "") = MemberReport(
        id = "rp_1",
        memberName = "Siti",
        rembugName = "Melati",
        village = "Kramat",
        photoPath = "/tmp/report.jpg",
        latitude = null,
        longitude = null,
        address = "",
        capturedAtMillis = 1_700_000_000_000L,
        note = "",
        createdBy = "Budi",
        photoUrl = photoUrl,
        syncPending = syncPending
    )

    @Test
    fun pendingProofOnlyWhenQueuedAndNotUploaded() {
        assertTrue(PendingUploadSync.isPendingProof(proof(syncPending = true)))
        // Lokal saja (opsi kirim dimatikan) tidak boleh diunggah otomatis.
        assertFalse(PendingUploadSync.isPendingProof(proof(syncPending = false)))
        // Sudah terkonfirmasi server tidak dikirim ulang.
        assertFalse(
            PendingUploadSync.isPendingProof(
                proof(syncPending = true, photoUrl = "https://drive.example/foto")
            )
        )
    }

    @Test
    fun pendingReportOnlyWhenQueuedAndNotUploaded() {
        assertTrue(PendingUploadSync.isPendingReport(report(syncPending = true)))
        assertFalse(PendingUploadSync.isPendingReport(report(syncPending = false)))
        assertFalse(
            PendingUploadSync.isPendingReport(
                report(syncPending = true, photoUrl = "https://drive.example/report")
            )
        )
    }

    @Test
    fun memberReportSyncPendingSurvivesJsonRoundTrip() {
        val queued = report(syncPending = true)
        val restored = MemberReport.listFromJson(MemberReport.listToJson(listOf(queued)))
        assertEquals(1, restored.size)
        assertTrue(restored.first().syncPending)

        val localOnly = report(syncPending = false)
        val restoredLocal = MemberReport.listFromJson(MemberReport.listToJson(listOf(localOnly)))
        assertFalse(restoredLocal.first().syncPending)
    }

    @Test
    fun legacyMemberReportWithoutSyncPendingFieldIsQueuedWhenNotUploaded() {
        // Data lama (sebelum antrean otomatis) belum punya field syncPending.
        val legacyJson = """
            [{
              "id": "rp_lama",
              "memberName": "Siti",
              "rembugName": "Melati",
              "village": "Kramat",
              "photoPath": "/tmp/report.jpg",
              "address": "",
              "capturedAtMillis": 1700000000000,
              "note": "",
              "createdBy": "Budi",
              "photoUrl": "",
              "uploadedAtMillis": 0
            }]
        """.trimIndent()
        val restored = MemberReport.listFromJson(legacyJson)
        assertEquals(1, restored.size)
        assertTrue(restored.first().syncPending)
        assertTrue(PendingUploadSync.isPendingReport(restored.first()))
    }
}
