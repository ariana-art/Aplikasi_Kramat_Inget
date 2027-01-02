package com.example.ui.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.ui.util.DriveImageCompat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Tema cetak rekap. Nama tampil dipakai di pilihan tema pada preview. */
enum class RecapPrintTheme(val label: String) {
    HIJAU_KRAMAT("Hijau Kramat"),
    BUKU_KAS("Buku Kas"),
    KARTU("Kartu"),
    ARSIP_BIRU("Arsip Biru")
}

/** Satu baris rekap yang dicetak, sama untuk preview layar dan PDF. */
data class RecapPrintRow(
    val title: String,
    val lines: List<String> = emptyList(),
    val rightText: String = "",
    val photoPath: String = "",
    val photoUrl: String = ""
)

/** Isi dokumen rekap satu tanggal. */
data class RecapPrintDocument(
    val title: String,
    /** Nama kop cetak dari pengaturan petugas. */
    val headerName: String = "Koperasi Kramat Inget",
    val dateText: String,
    val countText: String,
    val totalText: String? = null,
    val petugasText: String = "",
    val footerNote: String = "Dicetak dari Aplikasi Kramat Inget",
    val rows: List<RecapPrintRow>,
    val includePhotos: Boolean = true,
    val filePrefix: String = "rekap"
)

/**
 * Penggambar PDF rekap dengan 4 tema pilihan petugas.
 * Teks dibungkus, tidak dipotong. Foto digambar utuh (fit) tanpa crop.
 */
object RecapPdfRenderer {

    private const val A4_W = 595
    private const val A4_H = 842
    private const val MARGIN = 36f
    private const val FOOTER_H = 26f

    fun isLandscape(theme: RecapPrintTheme): Boolean = theme == RecapPrintTheme.ARSIP_BIRU

    private class Palette(
        val paper: Int,
        val ink: Int,
        val muted: Int,
        val accent: Int,
        val onAccent: Int,
        val line: Int,
        val zebra: Int,
        val photoBg: Int,
        val serif: Boolean = false
    )

    private fun palette(theme: RecapPrintTheme): Palette = when (theme) {
        RecapPrintTheme.HIJAU_KRAMAT -> Palette(
            paper = Color.WHITE,
            ink = Color.parseColor("#17211B"),
            muted = Color.parseColor("#4B5A50"),
            accent = Color.parseColor("#14532D"),
            onAccent = Color.WHITE,
            line = Color.parseColor("#D9E2DA"),
            zebra = Color.parseColor("#FAFAF8"),
            photoBg = Color.parseColor("#EEF4EE")
        )
        RecapPrintTheme.BUKU_KAS -> Palette(
            paper = Color.parseColor("#FDFBF6"),
            ink = Color.parseColor("#26221C"),
            muted = Color.parseColor("#5C564A"),
            accent = Color.parseColor("#26221C"),
            onAccent = Color.parseColor("#FDFBF6"),
            line = Color.parseColor("#D8D2C4"),
            zebra = Color.parseColor("#FDFBF6"),
            photoBg = Color.parseColor("#F1ECDF"),
            serif = true
        )
        RecapPrintTheme.KARTU -> Palette(
            paper = Color.WHITE,
            ink = Color.parseColor("#171717"),
            muted = Color.parseColor("#525252"),
            accent = Color.parseColor("#FACC15"),
            onAccent = Color.parseColor("#171717"),
            line = Color.parseColor("#171717"),
            zebra = Color.WHITE,
            photoBg = Color.parseColor("#F5F5F5")
        )
        RecapPrintTheme.ARSIP_BIRU -> Palette(
            paper = Color.WHITE,
            ink = Color.parseColor("#17202B"),
            muted = Color.parseColor("#52657A"),
            accent = Color.parseColor("#1E3A5F"),
            onAccent = Color.WHITE,
            line = Color.parseColor("#E2E8F0"),
            zebra = Color.WHITE,
            photoBg = Color.parseColor("#EEF2F7")
        )
    }

    private fun paint(
        color: Int,
        size: Float,
        bold: Boolean = false,
        serif: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textAlign = align
        typeface = when {
            serif && bold -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            serif -> Typeface.SERIF
            bold -> Typeface.create("sans-serif", Typeface.BOLD)
            else -> Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }

    /** Bungkus teks per kata, kata yang terlalu panjang dipecah per huruf. */
    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank() || maxWidth <= 0f) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""
        fun pushCurrent() {
            if (current.isNotEmpty()) {
                lines.add(current)
                current = ""
            }
        }
        text.split(Regex("\\s+")).filter { it.isNotEmpty() }.forEach { word ->
            var rest = word
            while (paint.measureText(rest) > maxWidth && rest.length > 1) {
                var cut = rest.length - 1
                while (cut > 1 && paint.measureText(rest.substring(0, cut)) > maxWidth) cut--
                val head = rest.substring(0, cut)
                if (current.isEmpty()) {
                    lines.add(head)
                } else if (paint.measureText("$current $head") <= maxWidth) {
                    lines.add("$current $head")
                    current = ""
                } else {
                    pushCurrent()
                    lines.add(head)
                }
                rest = rest.substring(cut)
            }
            val candidate = if (current.isEmpty()) rest else "$current $rest"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                pushCurrent()
                current = rest
            }
        }
        pushCurrent()
        return lines.ifEmpty { listOf(text) }
    }

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        paint: Paint,
        x: Float,
        startBaseline: Float,
        maxWidth: Float,
        lineHeight: Float
    ): Float {
        var baseline = startBaseline
        wrap(text, paint, maxWidth).forEach { line ->
            canvas.drawText(line, x, baseline, paint)
            baseline += lineHeight
        }
        return baseline
    }

    private fun textHeight(row: RecapPrintRow, width: Float, pal: Palette): Float {
        val titlePaint = paint(pal.ink, 10.5f, bold = true, serif = pal.serif)
        val linePaint = paint(pal.muted, 8.5f, serif = pal.serif)
        var height = wrap(row.title, titlePaint, width).size * 13f
        row.lines.forEach { height += wrap(it, linePaint, width).size * 11f }
        return height
    }

    /** Nama kop yang benar-benar digambar, tidak pernah kosong. */
    private fun headerNameOf(doc: RecapPrintDocument): String =
        doc.headerName.trim().ifBlank { "Koperasi Kramat Inget" }

    /** Jumlah baris nama kop pada tema ini, untuk tinggi kepala halaman. */
    private fun headerNameLineCount(
        doc: RecapPrintDocument,
        theme: RecapPrintTheme,
        pageW: Int
    ): Int {
        val name = headerNameOf(doc)
        return when (theme) {
            RecapPrintTheme.HIJAU_KRAMAT -> wrap(
                "$name · ${doc.dateText}", paint(Color.BLACK, 9.5f), pageW - MARGIN * 2
            ).size
            RecapPrintTheme.BUKU_KAS -> wrap(
                name.uppercase(), paint(Color.BLACK, 11f, serif = true), pageW - MARGIN * 2
            ).size
            RecapPrintTheme.KARTU -> wrap(
                name.uppercase(), paint(Color.BLACK, 8.5f, bold = true),
                pageW - MARGIN * 2 - if (doc.totalText != null) 162f else 0f
            ).size
            RecapPrintTheme.ARSIP_BIRU -> wrap(
                name.uppercase(), paint(Color.BLACK, 8f, bold = true), 86f
            ).size
        }.coerceAtLeast(1)
    }

    fun buildPdf(context: Context, doc: RecapPrintDocument, theme: RecapPrintTheme): File {
        val pal = palette(theme)
        val landscape = isLandscape(theme)
        val pageW = if (landscape) A4_H else A4_W
        val pageH = if (landscape) A4_W else A4_H
        val printedAt = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
            .format(Date())

        val hasRight = doc.rows.any { it.rightText.isNotBlank() }
        val rightW = if (hasRight) 92f else 0f
        val photoW = when {
            !doc.includePhotos -> 0f
            theme == RecapPrintTheme.ARSIP_BIRU -> 118f
            theme == RecapPrintTheme.BUKU_KAS -> 118f
            else -> 132f
        }
        val contentLeft = if (theme == RecapPrintTheme.ARSIP_BIRU) 142f else MARGIN
        val contentW = pageW - contentLeft - MARGIN
        val noW = if (theme == RecapPrintTheme.BUKU_KAS) 34f else 28f
        val desaW = if (theme == RecapPrintTheme.ARSIP_BIRU) 150f else 0f
        val memberW = (contentW - noW - desaW - rightW - photoW - 24f).coerceAtLeast(90f)
        val cardW = (pageW - MARGIN * 2 - 14f) / 2f
        val cardTextW = cardW - 24f

        fun rowHeight(row: RecapPrintRow): Float = when (theme) {
            RecapPrintTheme.KARTU -> {
                val photoH = if (doc.includePhotos) 190f else 0f
                16f + textHeight(row, cardTextW, pal) + photoH +
                    (if (row.rightText.isNotBlank()) 24f else 8f) + 12f
            }
            else -> {
                val textW = if (theme == RecapPrintTheme.ARSIP_BIRU) {
                    memberW
                } else {
                    memberW
                }
                val minH = when {
                    !doc.includePhotos -> 42f
                    theme == RecapPrintTheme.ARSIP_BIRU -> 118f
                    theme == RecapPrintTheme.BUKU_KAS -> 142f
                    else -> 150f
                }
                maxOf(minH, textHeight(row, textW, pal) + 18f)
            }
        }

        val headerNameExtraH = (headerNameLineCount(doc, theme, pageW) - 1) * 13f
        val headerH = when (theme) {
            RecapPrintTheme.BUKU_KAS -> 104f + headerNameExtraH
            RecapPrintTheme.KARTU -> 84f + headerNameExtraH
            RecapPrintTheme.ARSIP_BIRU -> 24f
            RecapPrintTheme.HIJAU_KRAMAT -> 96f + headerNameExtraH
        }
        val tableHeadH = when (theme) {
            RecapPrintTheme.HIJAU_KRAMAT, RecapPrintTheme.ARSIP_BIRU -> 20f
            else -> 0f
        }
        val usableH = pageH - MARGIN - headerH - tableHeadH - FOOTER_H

        // Bagi baris ke halaman lebih dulu agar nomor halaman bisa ditulis "x dari y".
        val pages = mutableListOf<MutableList<Int>>()
        var currentPage = mutableListOf<Int>()
        var usedH = 0f
        fun flushPage() {
            pages.add(currentPage)
            currentPage = mutableListOf()
            usedH = 0f
        }
        if (theme == RecapPrintTheme.KARTU) {
            var i = 0
            while (i < doc.rows.size) {
                val pair = listOf(i, i + 1).filter { it < doc.rows.size }
                val pairH = pair.maxOf { rowHeight(doc.rows[it]) } + 14f
                if (currentPage.isNotEmpty() && usedH + pairH > usableH) flushPage()
                currentPage.addAll(pair)
                usedH += pairH
                i += 2
            }
        } else {
            doc.rows.indices.forEach { i ->
                val h = rowHeight(doc.rows[i])
                if (currentPage.isNotEmpty() && usedH + h > usableH) flushPage()
                currentPage.add(i)
                usedH += h
            }
        }
        // Baris total di akhir, pindah halaman bila tidak muat.
        val totalH = if (theme == RecapPrintTheme.KARTU || doc.totalText == null) 0f else 30f
        if (currentPage.isNotEmpty() && usedH + totalH > usableH) flushPage()
        pages.add(currentPage)
        val pageCount = pages.size

        val pdf = PdfDocument()
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val file = File(dir, "${doc.filePrefix}_${System.currentTimeMillis()}.pdf")

        pages.forEachIndexed { pageIndex, rowIndices ->
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageIndex + 1).create()
            val page = pdf.startPage(info)
            val canvas = page.canvas
            canvas.drawRect(0f, 0f, pageW.toFloat(), pageH.toFloat(), Paint().apply { color = pal.paper })

            var y = drawHeader(
                canvas, doc, theme, pal, pageW, printedAt,
                pageIndex + 1, pageCount, contentLeft, contentW
            )
            if (tableHeadH > 0f) {
                y = drawTableHead(
                    canvas, theme, pal, y, contentLeft, contentW,
                    noW, memberW, desaW, rightW, photoW, hasRight
                )
            }

            if (rowIndices.isEmpty()) {
                canvas.drawText(
                    "Tidak ada data pada tanggal ini.",
                    contentLeft + 4f, y + 20f,
                    paint(pal.muted, 10f, serif = pal.serif)
                )
                y += 32f
            }

            if (theme == RecapPrintTheme.KARTU) {
                var i = 0
                while (i < rowIndices.size) {
                    val pair = rowIndices.subList(i, minOf(i + 2, rowIndices.size))
                    val pairH = pair.maxOf { rowHeight(doc.rows[it]) }
                    pair.forEachIndexed { col, rowIndex ->
                        val left = MARGIN + col * (cardW + 14f)
                        drawCard(canvas, doc, doc.rows[rowIndex], rowIndex, pal, left, y, cardW, pairH)
                    }
                    y += pairH + 14f
                    i += 2
                }
            } else {
                rowIndices.forEach { rowIndex ->
                    val h = rowHeight(doc.rows[rowIndex])
                    drawRow(
                        canvas, doc, doc.rows[rowIndex], rowIndex, theme, pal,
                        contentLeft, y, contentW, h,
                        noW, memberW, desaW, rightW, photoW
                    )
                    y += h
                }
                if (pageIndex == pages.lastIndex && doc.totalText != null) {
                    y = drawTotal(canvas, doc, theme, pal, contentLeft, contentW, y, rightW, photoW)
                }
            }

            drawFooter(canvas, doc, pal, pageW, pageH, printedAt, pageIndex + 1, pageCount)
            pdf.finishPage(page)
        }

        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    private fun drawHeader(
        canvas: Canvas,
        doc: RecapPrintDocument,
        theme: RecapPrintTheme,
        pal: Palette,
        pageW: Int,
        printedAt: String,
        pageNo: Int,
        pageCount: Int,
        contentLeft: Float,
        contentW: Float
    ): Float {
        val rightEdge = pageW - MARGIN
        return when (theme) {
            RecapPrintTheme.HIJAU_KRAMAT -> {
                var y = MARGIN
                canvas.drawText(
                    doc.title.uppercase(), MARGIN, y + 16f,
                    paint(pal.ink, 16f, bold = true)
                )
                canvas.drawText(
                    "Dicetak $printedAt", rightEdge, y + 10f,
                    paint(pal.muted, 8.5f, align = Paint.Align.RIGHT)
                )
                canvas.drawText(
                    "Halaman $pageNo dari $pageCount", rightEdge, y + 22f,
                    paint(pal.muted, 8.5f, align = Paint.Align.RIGHT)
                )
                y += 24f
                val nameEnd = drawWrapped(
                    canvas, "${headerNameOf(doc)} · ${doc.dateText}",
                    paint(pal.muted, 9.5f), MARGIN, y + 10f, rightEdge - MARGIN, 13f
                )
                y = nameEnd - 5f
                val summary = listOf(
                    doc.countText,
                    doc.totalText?.let { "Total $it" },
                    doc.petugasText.takeIf { it.isNotBlank() }?.let { "Petugas $it" }
                ).filterNotNull().joinToString("    ·    ")
                canvas.drawText(summary, MARGIN, y + 10f, paint(pal.ink, 9.5f, bold = true))
                y += 18f
                canvas.drawRect(
                    MARGIN, y, rightEdge, y + 3f,
                    Paint().apply { color = pal.accent }
                )
                y + 12f
            }
            RecapPrintTheme.BUKU_KAS -> {
                val center = pageW / 2f
                var y = MARGIN
                val kopPaint = paint(
                    pal.ink, 11f, serif = true, align = Paint.Align.CENTER
                )
                wrap(headerNameOf(doc).uppercase(), kopPaint, rightEdge - MARGIN)
                    .forEach { line ->
                        canvas.drawText(line, center, y + 12f, kopPaint)
                        y += 13f
                    }
                y += 5f
                canvas.drawText(
                    doc.title.lowercase().replaceFirstChar { it.uppercase() },
                    center, y + 18f,
                    paint(pal.ink, 19f, bold = true, serif = true, align = Paint.Align.CENTER)
                )
                y += 26f
                canvas.drawText(
                    "${doc.dateText} · dicetak $printedAt",
                    center, y + 11f,
                    paint(pal.muted, 9.5f, serif = true, align = Paint.Align.CENTER)
                )
                y += 18f
                val line = Paint().apply { color = pal.ink; strokeWidth = 0.8f }
                canvas.drawLine(MARGIN, y, rightEdge, y, line)
                canvas.drawLine(MARGIN, y + 3.5f, rightEdge, y + 3.5f, line)
                y += 12f
                canvas.drawText(
                    listOf(
                        doc.countText,
                        doc.petugasText.takeIf { it.isNotBlank() }?.let { "petugas $it" }
                    ).filterNotNull().joinToString(" · "),
                    MARGIN, y + 11f, paint(pal.ink, 9.5f, serif = true)
                )
                doc.totalText?.let {
                    canvas.drawText(
                        "Total $it", rightEdge, y + 11f,
                        paint(pal.ink, 10f, bold = true, serif = true, align = Paint.Align.RIGHT)
                    )
                }
                y + 20f
            }
            RecapPrintTheme.KARTU -> {
                var y = MARGIN
                val nameWidth = rightEdge - MARGIN -
                    if (doc.totalText != null) 162f else 0f
                val nameEnd = drawWrapped(
                    canvas, headerNameOf(doc).uppercase(),
                    paint(pal.muted, 8.5f, bold = true), MARGIN, y + 10f, nameWidth, 13f
                )
                y = nameEnd - 9f
                canvas.drawText(
                    doc.title.lowercase().replaceFirstChar { it.uppercase() },
                    MARGIN, y + 20f, paint(pal.ink, 20f, bold = true)
                )
                y += 26f
                canvas.drawText(
                    "${doc.dateText} · ${doc.countText}",
                    MARGIN, y + 11f, paint(pal.muted, 9.5f)
                )
                if (doc.totalText != null) {
                    val boxW = 150f
                    val boxLeft = rightEdge - boxW
                    canvas.drawRect(
                        boxLeft, MARGIN, rightEdge, MARGIN + 48f,
                        Paint().apply { color = pal.accent }
                    )
                    canvas.drawText(
                        "TOTAL", rightEdge - 12f, MARGIN + 16f,
                        paint(pal.onAccent, 8.5f, bold = true, align = Paint.Align.RIGHT)
                    )
                    canvas.drawText(
                        doc.totalText, rightEdge - 12f, MARGIN + 36f,
                        paint(pal.onAccent, 15f, bold = true, align = Paint.Align.RIGHT)
                    )
                }
                y + 22f
            }
            RecapPrintTheme.ARSIP_BIRU -> {
                // Pita samping biru tua berisi judul, tanggal, jumlah, total.
                canvas.drawRect(0f, 0f, 118f, 595f, Paint().apply { color = pal.accent })
                var y = 36f
                val nameEnd = drawWrapped(
                    canvas, headerNameOf(doc).uppercase(),
                    paint(Color.parseColor("#B9CBE0"), 8f, bold = true),
                    16f, y, 86f, 11f
                )
                y = nameEnd + 5f
                doc.title.lowercase().replaceFirstChar { it.uppercase() }
                    .split(" ").forEach { word ->
                        canvas.drawText(word, 16f, y + 14f, paint(Color.WHITE, 15f, bold = true))
                        y += 19f
                    }
                y += 10f
                drawWrapped(
                    canvas, doc.dateText, paint(Color.parseColor("#D7E3F0"), 9f),
                    16f, y, 86f, 12f
                )
                var bottom = 595f - 96f
                canvas.drawText(doc.countText, 16f, bottom, paint(Color.WHITE, 9.5f))
                bottom += 20f
                doc.totalText?.let {
                    drawWrapped(
                        canvas, it, paint(Color.WHITE, 13f, bold = true),
                        16f, bottom, 88f, 16f
                    )
                    bottom += 34f
                }
                if (doc.petugasText.isNotBlank()) {
                    drawWrapped(
                        canvas, doc.petugasText, paint(Color.parseColor("#D7E3F0"), 8.5f),
                        16f, bottom, 86f, 11f
                    )
                }
                MARGIN
            }
        }
    }

    private fun drawTableHead(
        canvas: Canvas,
        theme: RecapPrintTheme,
        pal: Palette,
        top: Float,
        left: Float,
        contentW: Float,
        noW: Float,
        memberW: Float,
        desaW: Float,
        rightW: Float,
        photoW: Float,
        hasRight: Boolean
    ): Float {
        val headH = 20f
        if (theme == RecapPrintTheme.HIJAU_KRAMAT) {
            canvas.drawRect(left, top, left + contentW, top + headH, Paint().apply { color = pal.accent })
        }
        val headPaint = paint(
            if (theme == RecapPrintTheme.HIJAU_KRAMAT) pal.onAccent else pal.accent,
            8.5f, bold = true
        )
        val baseline = top + 14f
        var x = left
        canvas.drawText("NO", x + 4f, baseline, headPaint)
        x += noW
        canvas.drawText("ANGGOTA", x + 4f, baseline, headPaint)
        x += memberW + 8f
        if (desaW > 0f) {
            canvas.drawText("DESA / REMBUG", x + 4f, baseline, headPaint)
            x += desaW
        }
        if (hasRight) {
            canvas.drawText(
                "NOMINAL", x + rightW - 4f, baseline,
                paint(headPaint.color, 8.5f, bold = true, align = Paint.Align.RIGHT)
            )
            x += rightW
        }
        if (photoW > 0f) {
            canvas.drawText("FOTO BUKTI", x + 8f, baseline, headPaint)
        }
        if (theme == RecapPrintTheme.ARSIP_BIRU) {
            canvas.drawRect(
                left, top + headH - 2f, left + contentW, top + headH,
                Paint().apply { color = pal.accent }
            )
        }
        return top + headH
    }

    private fun drawRow(
        canvas: Canvas,
        doc: RecapPrintDocument,
        row: RecapPrintRow,
        index: Int,
        theme: RecapPrintTheme,
        pal: Palette,
        left: Float,
        top: Float,
        contentW: Float,
        rowH: Float,
        noW: Float,
        memberW: Float,
        desaW: Float,
        rightW: Float,
        photoW: Float
    ) {
        if (theme == RecapPrintTheme.HIJAU_KRAMAT && index % 2 == 1) {
            canvas.drawRect(left, top, left + contentW, top + rowH, Paint().apply { color = pal.zebra })
        }
        var x = left
        if (theme == RecapPrintTheme.BUKU_KAS) {
            canvas.drawText(
                (index + 1).toString(), x + 2f, top + 26f,
                paint(Color.parseColor("#8A7D5C"), 16f, serif = true)
            )
        } else {
            canvas.drawText(
                (index + 1).toString(), x + 4f, top + 18f,
                paint(pal.ink, 9.5f, serif = pal.serif)
            )
        }
        x += noW

        // Kolom anggota: nama tebal, keterangan di bawahnya.
        val memberLines = if (theme == RecapPrintTheme.ARSIP_BIRU && row.lines.isNotEmpty()) {
            row.lines.drop(1)
        } else {
            row.lines
        }
        var baseline = top + 18f
        baseline = drawWrapped(
            canvas, row.title.ifBlank { "-" },
            paint(pal.ink, 10.5f, bold = true, serif = pal.serif),
            x + 4f, baseline, memberW - 8f, 13f
        )
        memberLines.forEach { line ->
            baseline = drawWrapped(
                canvas, line,
                paint(pal.muted, 8.5f, serif = pal.serif),
                x + 4f, baseline + 1f, memberW - 8f, 11f
            )
        }
        x += memberW + 8f

        if (desaW > 0f) {
            val desaText = row.lines.firstOrNull().orEmpty()
            if (desaText.isNotBlank()) {
                drawWrapped(
                    canvas, desaText, paint(pal.ink, 9f),
                    x + 4f, top + 18f, desaW - 8f, 12f
                )
            }
            x += desaW
        }

        if (rightW > 0f) {
            if (row.rightText.isNotBlank()) {
                val rightPaint = paint(
                    pal.ink, 10.5f, bold = true, serif = pal.serif,
                    align = Paint.Align.RIGHT
                )
                var rightBaseline = top + 18f
                wrap(row.rightText, rightPaint, rightW - 8f).forEach { line ->
                    canvas.drawText(line, x + rightW - 4f, rightBaseline, rightPaint)
                    rightBaseline += 13f
                }
            }
            x += rightW
        }

        if (photoW > 0f) {
            val rect = Rect(
                (x + 6f).toInt(), (top + 5f).toInt(),
                (x + 6f + photoW - 6f).toInt(), (top + rowH - 5f).toInt()
            )
            drawPhoto(canvas, row, rect, pal)
        }

        canvas.drawLine(
            left, top + rowH, left + contentW, top + rowH,
            Paint().apply { color = pal.line; strokeWidth = 0.7f }
        )
    }

    private fun drawCard(
        canvas: Canvas,
        doc: RecapPrintDocument,
        row: RecapPrintRow,
        index: Int,
        pal: Palette,
        left: Float,
        top: Float,
        cardW: Float,
        cardH: Float
    ) {
        val border = Paint().apply {
            color = pal.ink
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        canvas.drawRect(left, top, left + cardW, top + cardH, border)
        val innerLeft = left + 12f
        val innerW = cardW - 24f
        canvas.drawText(
            String.format(Locale.US, "%02d", index + 1),
            left + cardW - 12f, top + 20f,
            paint(Color.parseColor("#A3A3A3"), 9f, align = Paint.Align.RIGHT)
        )
        var baseline = top + 20f
        baseline = drawWrapped(
            canvas, row.title.ifBlank { "-" },
            paint(pal.ink, 11f, bold = true),
            innerLeft, baseline, innerW - 30f, 14f
        )
        row.lines.forEach { line ->
            baseline = drawWrapped(
                canvas, line, paint(pal.muted, 8.5f),
                innerLeft, baseline + 1f, innerW, 11f
            )
        }
        var cursor = baseline + 6f
        if (doc.includePhotos) {
            val rect = Rect(
                innerLeft.toInt(), cursor.toInt(),
                (innerLeft + innerW).toInt(), (cursor + 190f).toInt()
            )
            drawPhoto(canvas, row, rect, pal)
            cursor += 190f
        }
        if (row.rightText.isNotBlank()) {
            canvas.drawText(
                row.rightText, innerLeft, cursor + 20f,
                paint(pal.ink, 13f, bold = true)
            )
        }
    }

    private fun drawTotal(
        canvas: Canvas,
        doc: RecapPrintDocument,
        theme: RecapPrintTheme,
        pal: Palette,
        left: Float,
        contentW: Float,
        top: Float,
        rightW: Float,
        photoW: Float
    ): Float {
        val label = if (theme == RecapPrintTheme.BUKU_KAS) {
            "Jumlah seluruhnya"
        } else {
            "Total ${doc.countText}"
        }
        if (theme == RecapPrintTheme.BUKU_KAS) {
            val line = Paint().apply { color = pal.ink; strokeWidth = 0.8f }
            canvas.drawLine(left, top + 4f, left + contentW, top + 4f, line)
            canvas.drawLine(left, top + 7.5f, left + contentW, top + 7.5f, line)
        } else {
            canvas.drawRect(
                left, top, left + contentW, top + 2.5f,
                Paint().apply { color = pal.accent }
            )
        }
        canvas.drawText(
            label, left + 4f, top + 22f,
            paint(pal.ink, 10.5f, bold = theme != RecapPrintTheme.BUKU_KAS, serif = pal.serif)
        )
        val totalX = if (rightW > 0f) {
            left + contentW - photoW - 4f
        } else {
            left + contentW - 4f
        }
        canvas.drawText(
            doc.totalText.orEmpty(), totalX, top + 22f,
            paint(pal.ink, 11.5f, bold = true, serif = pal.serif, align = Paint.Align.RIGHT)
        )
        return top + 30f
    }

    private fun drawFooter(
        canvas: Canvas,
        doc: RecapPrintDocument,
        pal: Palette,
        pageW: Int,
        pageH: Int,
        printedAt: String,
        pageNo: Int,
        pageCount: Int
    ) {
        val footerPaint = paint(pal.muted, 7.5f, serif = pal.serif)
        val left = if (doc.includePhotos) {
            "Foto ditampilkan utuh tanpa potong. ${doc.footerNote}".trim()
        } else {
            doc.footerNote
        }
        val leftEdge = if (pageW > pageH) 142f else MARGIN
        canvas.drawText(left, leftEdge, pageH - 16f, footerPaint)
        canvas.drawText(
            "Dicetak $printedAt · Halaman $pageNo dari $pageCount",
            pageW - MARGIN, pageH - 16f,
            paint(pal.muted, 7.5f, serif = pal.serif, align = Paint.Align.RIGHT)
        )
    }

    private fun drawPhoto(canvas: Canvas, row: RecapPrintRow, target: Rect, pal: Palette) {
        canvas.drawRect(target, Paint().apply { color = pal.photoBg })
        val decodeTarget = maxOf(target.width(), target.height()).coerceAtLeast(1) * 2
        val localBitmap = if (row.photoPath.isNotBlank()) {
            runCatching { decodeScaled(row.photoPath, decodeTarget) }.getOrNull()
        } else {
            null
        }
        val bitmap = localBitmap ?: if (row.photoUrl.isNotBlank()) {
            runCatching { DriveImageCompat.downloadScaledBitmap(row.photoUrl, decodeTarget) }
                .getOrNull()
        } else {
            null
        }
        if (bitmap == null) {
            canvas.drawText(
                "tanpa foto",
                target.centerX().toFloat(), target.centerY().toFloat(),
                paint(pal.muted, 7.5f, serif = pal.serif, align = Paint.Align.CENTER)
            )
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

    private fun decodeScaled(path: String, targetWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetWidth * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, opts)
    }
}
