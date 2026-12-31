package com.example.data.local

import android.content.Context
import com.example.data.model.MemberReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Penyimpanan lokal report anggota (foto ber-watermark).
 * Memakai SharedPreferences karena isinya hanya metadata + path foto.
 */
object MemberReportStore {
    private const val PREF_NAME = "kramat_inget_member_reports"
    private const val KEY_ITEMS = "items"

    private val _items = MutableStateFlow<List<MemberReport>>(emptyList())
    val items: StateFlow<List<MemberReport>> = _items.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context): List<MemberReport> {
        if (!loaded) {
            val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            _items.value = MemberReport.listFromJson(sp.getString(KEY_ITEMS, null))
                .sortedByDescending { it.capturedAtMillis }
            loaded = true
        }
        return _items.value
    }

    fun add(context: Context, report: MemberReport) {
        val current = ensureLoaded(context)
        val updated = (listOf(report) + current.filterNot { it.id == report.id })
            .sortedByDescending { it.capturedAtMillis }
        persist(context, updated)
    }

    fun delete(context: Context, reportId: String) {
        val current = ensureLoaded(context)
        persist(context, current.filterNot { it.id == reportId })
    }

    /** Tandai report sudah terunggah ke Google Drive. */
    fun markUploaded(context: Context, reportId: String, photoUrl: String, uploadedAtMillis: Long) {
        val current = ensureLoaded(context)
        persist(
            context,
            current.map { item ->
                if (item.id == reportId) {
                    item.copy(
                        photoUrl = photoUrl,
                        uploadedAtMillis = uploadedAtMillis,
                        syncPending = false
                    )
                } else {
                    item
                }
            }
        )
    }

    /** Masukkan report ke antrean unggah otomatis (mis. setelah unggah manual gagal). */
    fun markPending(context: Context, reportId: String) {
        val current = ensureLoaded(context)
        persist(
            context,
            current.map { item ->
                if (item.id == reportId && item.photoUrl.isBlank()) {
                    item.copy(syncPending = true)
                } else {
                    item
                }
            }
        )
    }

    private fun persist(context: Context, updated: List<MemberReport>) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, MemberReport.listToJson(updated))
            .apply()
        _items.value = updated
    }
}
