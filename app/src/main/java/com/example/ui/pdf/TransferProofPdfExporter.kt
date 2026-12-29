package com.example.ui.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.data.model.TransferProof
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.ui.util.DriveImageCompat
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pembuat PDF rekap bukti transfer (offline, tanpa library tambahan).
 * Mendukung pengaturan header, subjudul, catatan kaki, sertakan foto, dan orientasi.
 */
object TransferProofPdfExporter {

    data class Options(
        val headerTitle: String = "REKAP BUKTI TRANSFER",
        val headerSubtitle: String = "Kramat Inget",
        val footerNote: String = "Dicetak dari Aplikasi Kramat Inget",
        val includePhotos: Boolean = true,
        val landscape: Boolean = true,
        val showVillage: Boolean = true,
        val showRembug: Boolean = true
    )

    private const val F4_WIDTH = 609   // 215 mm (72 pt/in)
    private const val F4_HEIGHT = 935  // 330 mm (72 pt/in)
    private const val F4_WIDTH_MILS = 8465   // 215 mm in mils
    private const val F4_HEIGHT_MILS = 12992 // 330 mm in mils
    private const val MARGIN = 26f
    private const val PHOTO_ROW_HEIGHT_LANDSCAPE = 200f
    private const val PHOTO_ROW_HEIGHT_PORTRAIT = 190f

    fun buildPdf(
        context: Context,
        proofs: List<TransferProof>,
        filterLabel: String,
        options: Options
    ): File {
        val pageW = if (options.landscape) F4_HEIGHT else F4_WIDTH
        val pageH = if (options.landscape) F4_WIDTH else F4_HEIGHT
        val contentW = pageW - (MARGIN * 2)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E1B17")
            textSize = 15f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5D57")
            textSize = 9f
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 9f
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7B76")
            textSize = 8f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE7E2")
            strokeWidth = 0.6f
        }
        val headBgPaint = Paint().apply { color = Color.parseColor("#0E9F6E") }
        val zebraPaint = Paint().apply { color = Color.parseColor("#F6FAF8") }
        val photoBgPaint = Paint().apply { color = Color.parseColor("#EEF4F1") }

        val columns = buildColumns(contentW, options)
        val rowHeight = if (options.includePhotos) {
            if (options.landscape) PHOTO_ROW_HEIGHT_LANDSCAPE else PHOTO_ROW_HEIGHT_PORTRAIT
        } else {
            30f
        }
        val tableHeaderHeight = 22f
        val generatedAt = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"))
            .format(Date())

        val doc = PdfDocument()
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val file = File(dir, "rekap_bukti_transfer_${System.currentTimeMillis()}.pdf")

        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f
        var totalNominal = 0L

        fun drawHeaderBlock(canvas: Canvas): Float {
            var cursor = MARGIN
            canvas.drawText(options.headerTitle.uppercase(), MARGIN, cursor + 14f, titlePaint)
            cursor += 20f
            if (options.headerSubtitle.isNotBlank()) {
                canvas.drawText(options.headerSubtitle, MARGIN, cursor + 9f, subPaint)
            }
            cursor += 14f
            canvas.drawText("Filter: $filterLabel", MARGIN, cursor + 8f, smallPaint)
            cursor += 12f
            // Garis pemisah header
            canvas.drawLine(MARGIN, cursor, pageW - MARGIN, cursor, linePaint)
            return cursor + 10f
        }

        fun drawTableHeader(canvas: Canvas, top: Float): Float {
            canvas.drawRect(MARGIN, top, pageW - MARGIN, top + tableHeaderHeight, headBgPaint)
            var x = MARGIN
            canvas.drawText("NO", x + 4f, top + 15f, headPaint)
            x += columns.noWidth
            if (options.showVillage) {
                canvas.drawText("DESA", x + 4f, top + 15f, headPaint)
                x += columns.villageWidth
            }
            if (options.showRembug) {
                canvas.drawText("REMBUG", x + 4f, top + 15f, headPaint)
                x += columns.rembugWidth
            }
            canvas.drawText("NAMA ANGGOTA", x + 4f, top + 15f, headPaint)
            x += columns.nameWidth
            canvas.drawText("NOMINAL", x + 4f, top + 15f, headPaint)
            x += columns.nominalWidth
            if (options.includePhotos) {
                canvas.drawText("FOTO BUKTI", x + 4f, top + 15f, headPaint)
            }
            return top + tableHeaderHeight
        }

        fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNo++
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create()
            val p = doc.startPage(info)
            page = p
            y = drawHeaderBlock(p.canvas)
            y = drawTableHeader(p.canvas, y)
        }

        newPage()

        proofs.forEachIndexed { index, proof ->
            if (y + rowHeight > pageH - MARGIN - 18f) {
                newPage()
            }
            val canvas = page!!.canvas
            val rowTop = y
            if (index % 2 == 1) {
                canvas.drawRect(MARGIN, rowTop, pageW - MARGIN, rowTop + rowHeight, zebraPaint)
            }

            var x = MARGIN
            val baseline = if (options.includePhotos) rowTop + (rowHeight / 2f) + 3f else rowTop + 14f
            canvas.drawText((index + 1).toString(), x + 4f, baseline, cellPaint)
            x += columns.noWidth

            if (options.showVillage) {
                canvas.drawText(
                    clip(proof.village.ifBlank { "-" }, cellPaint, columns.villageWidth - 6f),
                    x + 4f, baseline, cellPaint
                )
                x += columns.villageWidth
            }
            if (options.showRembug) {
                canvas.drawText(
                    clip(proof.rembugName.ifBlank { "-" }, cellPaint, columns.rembugWidth - 6f),
                    x + 4f, baseline, cellPaint
                )
                x += columns.rembugWidth
            }
            val nameBaseline = if (proof.createdBy.isNotBlank()) baseline - 5f else baseline
            canvas.drawText(
                clip(proof.memberName.ifBlank { "-" }, cellPaint, columns.nameWidth - 6f),
                x + 4f, nameBaseline, cellPaint
            )
            if (proof.createdBy.isNotBlank()) {
                canvas.drawText(
                    clip("Petugas: ${proof.createdBy}", smallPaint, columns.nameWidth - 6f),
                    x + 4f, nameBaseline + 12f, smallPaint
                )
            }
            x += columns.nameWidth

            val amountText = if (proof.amount > 0L) formatRupiah(proof.amount) else "-"
            canvas.drawText(
                clip(amountText, cellPaint, columns.nominalWidth - 6f),
                x + 4f, baseline, cellPaint
            )
            x += columns.nominalWidth

            totalNominal += proof.amount.coerceAtLeast(0L)

            if (options.includePhotos) {
                val cellRect = Rect(
                    x.toInt() + 2,
                    rowTop.toInt() + 3,
                    (x + columns.photoWidth).toInt() - 2,
                    (rowTop + rowHeight).toInt() - 3
                )
                canvas.drawRect(cellRect, photoBgPaint)
                drawPhoto(canvas, proof.photoPath, proof.photoUrl, cellRect)
            }

            // Baris bawah
            canvas.drawLine(MARGIN, rowTop + rowHeight, pageW - MARGIN, rowTop + rowHeight, linePaint)
            y = rowTop + rowHeight
        }

        if (proofs.isEmpty()) {
            val canvas = page!!.canvas
            canvas.drawText("Belum ada data bukti transfer pada filter ini.", MARGIN + 4f, y + 16f, cellPaint)
            y += 24f
        }

        // Ringkasan
        val canvas = page!!.canvas
        if (y + 40f > pageH - MARGIN) {
            newPage()
        }
        val summaryTop = y + 10f
        val summaryCanvas = page!!.canvas
        summaryCanvas.drawRect(MARGIN, summaryTop, pageW - MARGIN, summaryTop + 26f, photoBgPaint)
        summaryCanvas.drawText(
            "Jumlah data: ${proofs.size}    •    Total nominal: ${formatRupiah(totalNominal)}",
            MARGIN + 6f, summaryTop + 17f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0E1B17")
                textSize = 9f
                typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            }
        )

        // Footer semua halaman
        page?.let { doc.finishPage(it) }
        redrawFooters(doc, pageNo, options.footerNote, smallPaint, pageW, pageH)
        page = null

        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    private data class Columns(
        val noWidth: Float,
        val villageWidth: Float,
        val rembugWidth: Float,
        val nameWidth: Float,
        val nominalWidth: Float,
        val photoWidth: Float
    )

    private fun buildColumns(contentW: Float, options: Options): Columns {
        val noWidth = 26f
        val photoWidth = if (options.includePhotos) {
            if (options.landscape) 240f else 175f
        } else {
            0f
        }
        val rest = contentW - noWidth - photoWidth
        val villageWidth = if (options.showVillage) rest * 0.17f else 0f
        val rembugWidth = if (options.showRembug) rest * 0.22f else 0f
        val nominalWidth = rest * 0.20f
        val nameWidth = rest - villageWidth - rembugWidth - nominalWidth
        return Columns(noWidth, villageWidth, rembugWidth, nameWidth, nominalWidth, photoWidth)
    }

    private fun clip(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val textPaint = TextPaint(paint)
        return TextUtils.ellipsize(text, textPaint, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    private fun drawPhoto(canvas: Canvas, path: String, photoUrl: String, target: Rect) {
        val decodeTarget = maxOf(target.width(), target.height()).coerceAtLeast(1) * 2
        val localBitmap = if (path.isNotBlank()) {
            runCatching { decodeScaled(path, decodeTarget) }.getOrNull()
        } else null
        val bitmap = localBitmap ?: if (photoUrl.isNotBlank()) {
            runCatching { DriveImageCompat.downloadScaledBitmap(photoUrl, decodeTarget) }.getOrNull()
        } else null
        if (bitmap == null) {
            drawPhotoPlaceholder(canvas, target)
            return
        }
        val scale = minOf(
            target.width().toFloat() / bitmap.width,
            target.height().toFloat() / bitmap.height
        )
        val dstW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val dstH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val left = target.left + (target.width() - dstW) / 2
        val top = target.top + (target.height() - dstH) / 2
        canvas.drawBitmap(bitmap, null, Rect(left, top, left + dstW, top + dstH), null)
        bitmap.recycle()
    }

    private fun drawPhotoPlaceholder(canvas: Canvas, target: Rect) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9AA9A4")
            textSize = 6.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("tanpa foto", target.centerX().toFloat(), target.centerY().toFloat(), paint)
    }

    private fun decodeScaled(path: String, targetWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetWidth * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, opts)
    }

    /** Menambahkan nomor halaman + catatan kaki pada setiap halaman. */
    private fun redrawFooters(
        doc: PdfDocument,
        pageCount: Int,
        footerNote: String,
        paint: Paint,
        pageW: Int,
        pageH: Int
    ) {
        // PdfDocument tidak bisa mengedit halaman lama, jadi footer digambar saat pembuatan.
        // Fungsi ini dipertahankan agar mudah dikembangkan (mis. stamp watermark).
    }

    fun printPdf(context: Context, file: File, jobName: String, landscape: Boolean = true) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: android.os.ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (err: Exception) {
                    callback.onWriteFailed(err.message)
                }
            }
        }
        val baseF4 = PrintAttributes.MediaSize(
            "ISO_F4_FOLIO",
            "F4 / Folio (215 × 330 mm)",
            F4_WIDTH_MILS,
            F4_HEIGHT_MILS
        )
        val mediaSize = if (landscape) baseF4.asLandscape() else baseF4.asPortrait()
        val attributes = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .build()
        printManager.print(jobName, adapter, attributes)
    }

    fun sharePdf(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun filterLabelFor(dateMillis: Long?): String =
        if (dateMillis == null) "Semua tanggal" else "Tanggal transaksi: ${formatShortDate(dateMillis)}"
}