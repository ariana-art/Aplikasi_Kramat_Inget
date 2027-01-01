package com.example.monitoring.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class MonitoringRepository(
    private val dao: MonitoringFormDao,
    private val appContext: Context,
) {
    val allForms: Flow<List<MonitoringForm>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun saveForm(form: MonitoringForm): Long = withContext(Dispatchers.IO) {
        dao.upsert(form.toEntity())
    }

    suspend fun deleteForm(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    /**
     * Copies a photo selected via Android Photo Picker into internal storage so it remains
     * accessible offline and when generating PDF attachments, without broad storage permissions.
     */
    suspend fun copyPickedPhotoToInternal(uri: Uri, slotKey: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val photoDir = File(appContext.filesDir, "doc_photos").apply { mkdirs() }
                val outFile = File(photoDir, "${slotKey}_${UUID.randomUUID()}.jpg")
                val inputStream = appContext.contentResolver.openInputStream(uri) ?: return@runCatching null
                val rawBytes = inputStream.use { it.readBytes() }

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
                val maxSide = 1400
                var sampleSize = 1
                while (bounds.outWidth / sampleSize > maxSide || bounds.outHeight / sampleSize > maxSide) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                    ?: return@runCatching null

                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
                bitmap.recycle()
                outFile.absolutePath
            }.getOrNull()
        }

    fun deletePhotoFileIfInternal(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            val internalRoot = File(appContext.filesDir, "doc_photos")
            if (file.canonicalPath.startsWith(internalRoot.canonicalPath) && file.exists()) {
                file.delete()
            }
        }
    }
}
