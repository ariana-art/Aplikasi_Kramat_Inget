package com.example.ui.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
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
import com.example.data.model.MemberReport
import com.example.data.model.formatDateTime
import com.example.data.model.formatShortDate
import com.example.ui.util.DriveImageCompat
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pembuat PDF / cetak laporan (Report Anggota) offline tanpa library tambahan.
 * Mendukung filter tanggal (semua / dari tanggal), orientasi, sertakan foto
 * ber-watermark, alamat, link Google Maps, dan keterangan.
 */
object MemberReportPdfExporter {

    data class Options(
        val headerTitle: String = "REKAP REPORT ANGGOTA",
        val headerSubtitle: String = "Kramat Inget",
        val footerNote: String = "Dicetak dari Aplikasi Kramat Inget",
        val includePhotos: Boolean = true,
        val landscape: Boolean = true,
        val showAddress: Boolean = true,
        val showMapsLink: Boolean = true,
        val showNote: Boolean = true
    )

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val MARGIN = 26f

    /** Saring report berdasarkan batas tanggal (mulai dari tanggal tertentu). */
    fun filterReports(
        reports: List<MemberReport>,
        fromDayMillis: Long?
    ): List<MemberReport> = if (fromDayMillis == null) {
        reports
    } else {
        reports.filter { it.capturedAtMillis >= fromDayMillis }
    }

    fun buildPdf(
        context: Context,
        reports: List<MemberReport>,
        filterLabel: String,
        options: Options
    ): File {
        val pageW = if (options.landscape) A4_HEIGHT else A4_WIDTH
        val pageH = if (options.landscape) A4_WIDTH else A4_HEIGHT
        val contentW = pageW - (MARGIN * 2)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E1B17")
            textSize = 15f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5D57")
            textSize = 9f
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 8f
        }
        val boldCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E1B17")
            textSize = 8.5f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7B76")
            textSize = 7f
        }
        val linkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E7A56")
            textSize = 6.8f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE7E2")
            strokeWidth = 0.6f
        }
        val headBgPaint = Paint().apply { color = Color.parseColor("#0E9F6E") }
        val zebraPaint = Paint().apply { color = Color.parseColor("#F6FAF8") }
        val photoBgPaint = Paint().apply { color = Color.parseColor("#EEF4F1") }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7B76")
            textSize = 7.5f
        }

        val columns = buildColumns(contentW, options)
        val rowHeight = if (options.includePhotos) 80f else 56f
        val tableHeaderHeight = 22f
        val generatedAt = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"))
            .format(Date())

        val doc = PdfDocument()
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val file = File(dir, "rekap_report_anggota_${System.currentTimeMillis()}.pdf")

        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f

        fun drawFooter(canvas: Canvas, currentPage: Int) {
            val footerLeft = options.footerNote.trim()
            val footerRight = "$generatedAt  •  Hal $currentPage"
            if (footerLeft.isNotBlank()) {
                canvas.drawText(footerLeft, MARGIN, pageH - 14f, footerPaint)
            }
            val rightWidth = footerPaint.measureText(footerRight)
            canvas.drawText(footerRight, pageW - MARGIN - rightWidth, pageH - 14f, footerPaint)
            canvas.drawLine(MARGIN, pageH - 22f, pageW - MARGIN, pageH - 22f, linePaint)
        }

        fun drawHeaderBlock(canvas: Canvas): Float {
            var cursor = MARGIN
            canvas.drawText(options.headerTitle.uppercase(), MARGIN, cursor + 14f, titlePaint)
            cursor += 20f
            if (options.headerSubtitle.isNotBlank()) {
                canvas.drawText(options.headerSubtitle, MARGIN, cursor + 9f, subPaint)
            }
            cursor += 14f
            canvas.drawText(
                "Filter: $filterLabel  •  Jumlah: ${reports.size} report",
                MARGIN,
                cursor + 8f,
                smallPaint
            )
            cursor += 12f
            canvas.drawLine(MARGIN, cursor, pageW - MARGIN, cursor, linePaint)
            return cursor + 8f
        }

        fun drawTableHeader(canvas: Canvas, top: Float): Float {
            canvas.drawRect(MARGIN, top, pageW - MARGIN, top + tableHeaderHeight, headBgPaint)
            val baseline = top + 14.5f
            var x = MARGIN
            canvas.drawText("NO", x + 4f, baseline, headPaint)
            x += columns.noWidth
            canvas.drawText("TANGGAL", x + 4f, baseline, headPaint)
            x += columns.timeWidth
            canvas.drawText("NAMA ANGGOTA", x + 4f, baseline, headPaint)
            x += columns.nameWidth
            canvas.drawText("REMBUG / DESA", x + 4f, baseline, headPaint)
            x += columns.rembugWidth
            canvas.drawText("LOKASI", x + 4f, baseline, headPaint)
            x += columns.locationWidth
            if (options.showNote) {
                canvas.drawText("KETERANGAN", x + 4f, baseline, headPaint)
                x += columns.noteWidth
            }
            if (options.includePhotos) {
                canvas.drawText("FOTO", x + 4f, baseline, headPaint)
            }
            return top + tableHeaderHeight
        }

        fun newPage() {
            page?.let { current ->
                drawFooter(current.canvas, pageNo)
                doc.finishPage(current)
            }
            pageNo++
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create()
            val p = doc.startPage(info)
            page = p
            y = drawHeaderBlock(p.canvas)
            y = drawTableHeader(p.canvas, y)
        }

        fun drawWrapped(
            canvas: Canvas,
            text: String,
            paint: Paint,
            x: Float,
            startY: Float,
            maxWidth: Float,
            maxLines: Int,
            lineHeight: Float,
            width: Float = maxWidth
        ): Float {
            if (text.isBlank()) return startY
            val lines = wrapToLines(text, paint, maxWidth, maxLines)
            var cursor = startY
            lines.forEach { line ->
                val clipped = clip(line, paint, width)
                canvas.drawText(clipped, x, cursor, paint)
                cursor += lineHeight
            }
            return cursor
        }

        newPage()

        reports.forEachIndexed { index, report ->
            if (y + rowHeight > pageH - MARGIN - 26f) {
                newPage()
            }
            val canvas = page!!.canvas
            val rowTop = y
            if (index % 2 == 1) {
                canvas.drawRect(MARGIN, rowTop, pageW - MARGIN, rowTop + rowHeight, zebraPaint)
            }

            var x = MARGIN
            // NO
            canvas.drawText((index + 1).toString(), x + 4f, rowTop + 14f, cellPaint)
            x += columns.noWidth

            // TANGGAL (tanggal + jam)
            val dateLines = formatDateTime(report.capturedAtMillis).split(", ")
            canvas.drawText(
                clip(dateLines.getOrElse(0) { "-" }, cellPaint, columns.timeWidth - 6f),
                x + 4f,
                rowTop + 14f,
                cellPaint
            )
            if (dateLines.size > 1) {
                canvas.drawText(
                    clip(dateLines[1], smallPaint, columns.timeWidth - 6f),
                    x + 4f,
                    rowTop + 24f,
                    smallPaint
                )
            }
            x += columns.timeWidth

            // NAMA ANGGOTA + kode + petugas
            var textY = rowTop + 14f
            textY = drawWrapped(
                canvas, report.memberName.ifBlank { "-" }, boldCellPaint,
                x + 4f, textY, columns.nameWidth - 8f, 2, 10f, columns.nameWidth - 6f
            )
            if (report.memberCode.isNotBlank()) {
                textY = drawWrapped(
                    canvas, "Kode: ${report.memberCode}", smallPaint,
                    x + 4f, textY + 1f, columns.nameWidth - 8f, 1, 9f, columns.nameWidth - 6f
                )
            }
            if (report.createdBy.isNotBlank()) {
                drawWrapped(
                    canvas, "Petugas: ${report.createdBy}", smallPaint,
                    x + 4f, textY + 1f, columns.nameWidth - 8f, 1, 9f, columns.nameWidth - 6f
                )
            }
            x += columns.nameWidth

            // REMBUG / DESA
            var rembugY = rowTop + 14f
            rembugY = drawWrapped(
                canvas, report.rembugName.ifBlank { "-" }, cellPaint,
                x + 4f, rembugY, columns.rembugWidth - 8f, 2, 10f, columns.rembugWidth - 6f
            )
            if (report.village.isNotBlank()) {
                drawWrapped(
                    canvas, "Desa ${report.village}", smallPaint,
                    x + 4f, rembugY + 1f, columns.rembugWidth - 8f, 2, 9f, columns.rembugWidth - 6f
                )
            }
            x += columns.rembugWidth

            // LOKASI (koordinat, alamat, link Maps)
            val mapsUrl = report.mapsUrl()
            var locY = rowTop + 14f
            val coords = report.coordinateText()
            if (coords != "-") {
                locY = drawWrapped(
                    canvas, coords, cellPaint,
                    x + 4f, locY, columns.locationWidth - 8f, 1, 10f, columns.locationWidth - 6f
                )
            }
            if (options.showAddress && report.address.isNotBlank()) {
                locY = drawWrapped(
                    canvas, report.address, smallPaint,
                    x + 4f, locY + 1f, columns.locationWidth - 8f, 2, 9f, columns.locationWidth - 6f
                )
            }
            if (options.showMapsLink && mapsUrl != null) {
                drawWrapped(
                    canvas, mapsUrl, linkPaint,
                    x + 4f, locY + 1f, columns.locationWidth - 8f, 1, 9f, columns.locationWidth - 6f
                )
            }
            x += columns.locationWidth

            // KETERANGAN
            if (options.showNote) {
                drawWrapped(
                    canvas, report.note.ifBlank { "-" }, cellPaint,
                    x + 4f, rowTop + 14f, columns.noteWidth - 8f, 4, 10f, columns.noteWidth - 6f
                )
                x += columns.noteWidth
            }

            // FOTO
            if (options.includePhotos) {
                val cellRect = Rect(
                    x.toInt() + 2,
                    rowTop.toInt() + 3,
                    (x + columns.photoWidth).toInt() - 2,
                    (rowTop + rowHeight).toInt() - 3
                )
                canvas.drawRect(cellRect, photoBgPaint)
                drawPhoto(canvas, report.photoPath, report.photoUrl, cellRect)
            }

            canvas.drawLine(MARGIN, rowTop + rowHeight, pageW - MARGIN, rowTop + rowHeight, linePaint)
            y = rowTop + rowHeight
        }

        if (reports.isEmpty()) {
            val canvas = page!!.canvas
            canvas.drawText(
                "Belum ada report anggota pada filter ini.",
                MARGIN + 4f,
                y + 16f,
                cellPaint
            )
            y += 24f
        }

        // Ringkasan
        val currentCanvas = page!!.canvas
        if (y + 44f > pageH - MARGIN - 26f) {
            newPage()
        }
        val summaryTop = y + 10f
        val summaryCanvas = page!!.canvas
        summaryCanvas.drawRect(MARGIN, summaryTop, pageW - MARGIN, summaryTop + 26f, photoBgPaint)
        summaryCanvas.drawText(
            "Jumlah report: ${reports.size}    •    Filter: $filterLabel",
            MARGIN + 6f,
            summaryTop + 17f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0E1B17")
                textSize = 9f
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
            }
        )

        page?.let { current ->
            drawFooter(current.canvas, pageNo)
            doc.finishPage(current)
        }
        page = null

        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    private data class Columns(
        val noWidth: Float,
        val timeWidth: Float,
        val nameWidth: Float,
        val rembugWidth: Float,
        val locationWidth: Float,
        val noteWidth: Float,
        val photoWidth: Float
    )

    private fun buildColumns(contentW: Float, options: Options): Columns {
        val noWidth = 22f
        val timeWidth = if (options.landscape) 78f else 58f
        val photoWidth = if (options.includePhotos) (if (options.landscape) 118f else 82f) else 0f
        val rembugWidth = if (options.landscape) 100f else 74f
        val locationWidth = if (options.landscape) 160f else 108f
        val noteWidth = if (options.showNote) (if (options.landscape) 90f else 58f) else 0f
        val nameWidth = (contentW - noWidth - timeWidth - rembugWidth - locationWidth - noteWidth - photoWidth)
            .coerceAtLeast(80f)
        return Columns(noWidth, timeWidth, nameWidth, rembugWidth, locationWidth, noteWidth, photoWidth)
    }

    private fun clip(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 0f || paint.measureText(text) <= maxWidth) return text
        val textPaint = TextPaint(paint)
        return TextUtils.ellipsize(text, textPaint, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    /** Bungkus teks menjadi beberapa baris (maksimal [maxLines]). */
    private fun wrapToLines(
        text: String,
        paint: Paint,
        maxWidth: Float,
        maxLines: Int
    ): List<String> {
        if (maxWidth <= 0f || maxLines <= 0) return emptyList()
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val words = text.split(' ')
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        if (lines.size <= maxLines) return lines
        val trimmed = lines.take(maxLines).toMutableList()
        trimmed[maxLines - 1] = clip(trimmed[maxLines - 1] + "…", paint, maxWidth)
        return trimmed
    }

    private fun drawPhoto(canvas: Canvas, path: String, photoUrl: String, target: Rect) {
        val localBitmap = if (path.isNotBlank()) {
            runCatching { decodeScaled(path, target.width()) }.getOrNull()
        } else null
        val bitmap = localBitmap ?: if (photoUrl.isNotBlank()) {
            runCatching { DriveImageCompat.downloadScaledBitmap(photoUrl, target.width()) }.getOrNull()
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
        canvas.drawText(
            "tanpa foto",
            target.centerX().toFloat(),
            target.centerY().toFloat(),
            paint
        )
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

    fun printPdf(context: Context, file: File, jobName: String) {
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
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun sharePdf(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, "Bagikan PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun filterLabelFor(fromDayMillis: Long?, toDayMillis: Long? = null): String = when {
        fromDayMillis == null && toDayMillis == null -> "Semua tanggal"
        fromDayMillis != null && toDayMillis == null ->
            "Dari tanggal ${formatShortDate(fromDayMillis)}"
        fromDayMillis == null && toDayMillis != null ->
            "Sampai tanggal ${formatShortDate(toDayMillis)}"
        else ->
            "${formatShortDate(fromDayMillis!!)} s.d. ${formatShortDate(toDayMillis!!)}"
    }
}
