package com.example.monitoring.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.monitoring.data.MonitoringForm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets

sealed interface ImportResult {
    data class Success(val form: MonitoringForm, val sourceType: String) : ImportResult
    data object ExternalPdfNoData : ImportResult
    data class Error(val message: String) : ImportResult
}

/**
 * Handles PDF export with embedded editable form payload (comment marker after %%EOF so all
 * standard PDF viewers ignore it), JSON backup export, safe FileProvider sharing, native Android
 * PrintManager printing, PDF preview bitmap rendering via PdfRenderer, and PDF/JSON re-import.
 */
object PdfPrintAndIoManager {

    private const val EMBED_PREFIX = "%FMP_FORM_DATA_V1:"
    private const val EMBED_SUFFIX = ":END_FMP"

    fun appendEmbeddedFormData(pdfBytes: ByteArray, form: MonitoringForm): ByteArray {
        val jsonBytes = form.toJsonString(includeLocalPhotoPaths = false)
            .toByteArray(StandardCharsets.UTF_8)
        val encoded = Base64.encodeToString(jsonBytes, Base64.NO_WRAP)
        val marker = "\n$EMBED_PREFIX$encoded$EMBED_SUFFIX\n".toByteArray(StandardCharsets.US_ASCII)
        return pdfBytes + marker
    }

    fun extractEmbeddedFormData(pdfBytes: ByteArray): MonitoringForm? {
        // Scan tail portion first for speed on large PDFs
        val content = String(pdfBytes, StandardCharsets.ISO_8859_1)
        val startIdx = content.lastIndexOf(EMBED_PREFIX)
        if (startIdx == -1) return null
        val payloadStart = startIdx + EMBED_PREFIX.length
        val endIdx = content.indexOf(EMBED_SUFFIX, payloadStart)
        if (endIdx == -1) return null
        val b64 = content.substring(payloadStart, endIdx).trim()
        return runCatching {
            val decoded = Base64.decode(b64, Base64.DEFAULT)
            val json = String(decoded, StandardCharsets.UTF_8)
            MonitoringForm.fromJsonString(json)
        }.getOrNull()
    }

    suspend fun writePdfToUri(
        context: Context,
        uri: Uri,
        form: MonitoringForm,
        includePhotoPage: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val rawPdf = MonitoringPdfGenerator.generatePdfBytes(form, includePhotoPage)
            val pdfWithMeta = appendEmbeddedFormData(rawPdf, form)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(pdfWithMeta)
                out.flush()
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    suspend fun writeJsonToUri(
        context: Context,
        uri: Uri,
        form: MonitoringForm
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val json = form.toJsonString(includeLocalPhotoPaths = false)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(StandardCharsets.UTF_8))
                out.flush()
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    suspend fun importFromUri(context: Context, uri: Uri): ImportResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@runCatching ImportResult.Error("File kosong atau tidak dapat dibuka.")

                val mime = context.contentResolver.getType(uri) ?: ""
                val isPdf = mime.equals("application/pdf", ignoreCase = true) ||
                    (bytes.size >= 4 && String(bytes, 0, 4, StandardCharsets.US_ASCII) == "%PDF")

                if (isPdf) {
                    val embedded = extractEmbeddedFormData(bytes)
                    if (embedded != null) {
                        ImportResult.Success(embedded, "PDF MonPembiayaan")
                    } else {
                        ImportResult.ExternalPdfNoData
                    }
                } else {
                    val text = String(bytes, StandardCharsets.UTF_8)
                    val parsed = MonitoringForm.fromJsonString(text)
                    if (parsed != null) {
                        ImportResult.Success(parsed, "Backup JSON")
                    } else {
                        ImportResult.Error("Format JSON tidak sesuai template Form Monitoring Pembiayaan.")
                    }
                }
            }.getOrElse { e ->
                ImportResult.Error(e.message ?: "Gagal membaca file.")
            }
        }

    suspend fun sharePdf(
        context: Context,
        form: MonitoringForm,
        includePhotoPage: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val rawPdf = MonitoringPdfGenerator.generatePdfBytes(form, includePhotoPage)
            val pdfWithMeta = appendEmbeddedFormData(rawPdf, form)
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportsDir, form.suggestedFileName("pdf"))
            FileOutputStream(outFile).use { it.write(pdfWithMeta) }

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, "Form Monitoring Pembiayaan - ${form.namaAnggota.ifBlank { "Anggota" }}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Bagikan Form Monitoring PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Renders every page of the generated PDF into bitmaps using Android PdfRenderer so the
     * in-app preview is 100% WYSIWYG with printed/exported output.
     */
    suspend fun renderPreviewPages(
        context: Context,
        form: MonitoringForm,
        includePhotoPage: Boolean,
        scaleFactor: Float = 2.2f
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfBytes = MonitoringPdfGenerator.generatePdfBytes(form, includePhotoPage)
            val tempFile = File.createTempFile("fmp_preview_", ".pdf", context.cacheDir)
            try {
                FileOutputStream(tempFile).use { it.write(pdfBytes) }
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val pages = mutableListOf<Bitmap>()
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val w = (page.width * scaleFactor).toInt().coerceAtLeast(1)
                                val h = (page.height * scaleFactor).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pages.add(bmp)
                            }
                        }
                        pages
                    }
                }
            } finally {
                tempFile.delete()
            }
        }.getOrDefault(emptyList())
    }

    fun printForm(
        context: Context,
        form: MonitoringForm,
        includePhotoPage: Boolean
    ): Boolean {
        return runCatching {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return false
            val jobName = form.suggestedFileName("pdf").removeSuffix(".pdf")
            val adapter = object : PrintDocumentAdapter() {
                private var pdfBytes: ByteArray = ByteArray(0)
                private var pageCount: Int = 1

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    pdfBytes = MonitoringPdfGenerator.generatePdfBytes(form, includePhotoPage)
                    pageCount = if (includePhotoPage && form.attachedPhotos().any { File(it.second).exists() }) 2 else 1
                    val info = PrintDocumentInfo.Builder(form.suggestedFileName("pdf"))
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(pageCount)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    runCatching {
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            out.write(pdfBytes)
                            out.flush()
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    }.onFailure { err ->
                        callback.onWriteFailed(err.message)
                    }
                }
            }

            val attrs = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()

            printManager.print(jobName, adapter, attrs)
            true
        }.getOrDefault(false)
    }
}
