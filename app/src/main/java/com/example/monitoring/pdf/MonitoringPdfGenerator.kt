package com.example.monitoring.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import com.example.monitoring.data.KemampuanBayar
import com.example.monitoring.data.KesesuaianPembiayaan
import com.example.monitoring.data.KondisiUsaha
import com.example.monitoring.data.MonitoringForm
import com.example.monitoring.util.SignatureCodec
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min

/**
 * Generates an exact vector A4 PDF matching the official "FORM MONITORING PEMBIAYAAN" template.
 * Page 1 always mirrors the original 1-page layout; Page 2 is appended only when photo attachments
 * exist and [includePhotoPage] is true.
 */
object MonitoringPdfGenerator {

    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842

    // Colors matched to the PDF template
    private val COLOR_BANNER = Color.rgb(11, 79, 168)       // #0B4FA8
    private val COLOR_PILL = Color.rgb(21, 110, 196)        // #156EC4
    private val COLOR_BORDER = Color.rgb(27, 122, 209)      // #1B7AD1
    private val COLOR_LINE = Color.rgb(59, 140, 224)        // #3B8CE0
    private val COLOR_SIG_BG = Color.rgb(242, 247, 253)     // #F2F7FD
    private val COLOR_LABEL = Color.rgb(22, 42, 74)         // #162A4A
    private val COLOR_TEXT = Color.rgb(15, 23, 42)          // #0F172A
    private val COLOR_MUTED = Color.rgb(71, 85, 105)        // #475569
    private val COLOR_CHECK_FILL = Color.rgb(225, 238, 252) // #E1EEFC

    private val fontRegular: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val fontBold: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val fontItalic: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)

    fun generatePdfBytes(form: MonitoringForm, includePhotoPage: Boolean): ByteArray {
        val doc = PdfDocument()
        try {
            // Page 1: Exact template layout
            val pageInfo1 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page1 = doc.startPage(pageInfo1)
            drawPage1Form(page1.canvas, form)
            doc.finishPage(page1)

            // Optional Page 2: Photo Documentation Appendix
            val photos = if (includePhotoPage) form.attachedPhotos().filter { File(it.second).exists() } else emptyList()
            if (photos.isNotEmpty()) {
                val pageInfo2 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
                val page2 = doc.startPage(pageInfo2)
                drawPage2Photos(page2.canvas, form, photos)
                doc.finishPage(page2)
            }

            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            return out.toByteArray()
        } finally {
            doc.close()
        }
    }

    private fun drawPage1Form(canvas: Canvas, form: MonitoringForm) {
        // Pure white paper background
        canvas.drawColor(Color.WHITE)

        val outerRect = RectF(24f, 24f, 571f, 818f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LINE
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1.25f
        }

        // Top Banner clipped to rounded top corners of outer frame
        val bannerHeight = 44f
        val bannerPath = Path().apply {
            addRoundRect(
                RectF(outerRect.left, outerRect.top, outerRect.right, outerRect.top + bannerHeight),
                floatArrayOf(13f, 13f, 13f, 13f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        fillPaint.color = COLOR_BANNER
        canvas.drawPath(bannerPath, fillPaint)

        // Banner Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = fontBold
            textSize = 23f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.03f
        }
        canvas.drawText("FORM MONITORING PEMBIAYAAN", outerRect.centerX(), outerRect.top + 30.5f, titlePaint)

        // Draw outer rounded border over banner edges for clean seam
        canvas.drawRoundRect(outerRect, 13f, 13f, borderPaint)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL
            typeface = fontRegular
            textSize = 8.4f
        }
        val labelBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL
            typeface = fontBold
            textSize = 8.4f
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            typeface = fontBold
            textSize = 8.2f
        }
        val smallCheckPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL
            typeface = fontRegular
            textSize = 6.9f
        }

        // ============================================================
        // ROW 1: A. DATA ANGGOTA (left) & B. DATA KUNJUNGAN (right)
        // ============================================================
        val r1Top = 83f
        val r1Bottom = 272f

        val cardA = RectF(36f, r1Top, 292.5f, r1Bottom)
        val cardB = RectF(302.5f, r1Top, 559f, r1Bottom)
        canvas.drawRoundRect(cardA, 9f, 9f, cardStrokePaint)
        canvas.drawRoundRect(cardB, 9f, 9f, cardStrokePaint)

        drawPillHeader(canvas, 36f, r1Top - 9f, "A. DATA ANGGOTA", fillPaint, minWidth = 114f)
        drawPillHeader(canvas, 302.5f, r1Top - 9f, "B. DATA KUNJUNGAN", fillPaint, minWidth = 128f)

        // Card A fields
        val aLabelX = 45f
        val aColonX = 126f
        val aLineStart = 134f
        val aLineEnd = 282f
        val aStartY = 109f
        val aStep = 21.6f

        drawUnderlineRow(canvas, "Nama Anggota", form.namaAnggota, aLabelX, aColonX, aLineStart, aLineEnd, aStartY + aStep * 0, labelPaint, valuePaint, linePaint)
        drawUnderlineRow(canvas, "No. Anggota", form.noAnggota, aLabelX, aColonX, aLineStart, aLineEnd, aStartY + aStep * 1, labelPaint, valuePaint, linePaint)
        drawUnderlineRow(canvas, "No. Pembiayaan", form.noPembiayaan, aLabelX, aColonX, aLineStart, aLineEnd, aStartY + aStep * 2, labelPaint, valuePaint, linePaint)
        drawUnderlineRow(canvas, "Jenis Pembiayaan", form.jenisPembiayaan, aLabelX, aColonX, aLineStart, aLineEnd, aStartY + aStep * 3, labelPaint, valuePaint, linePaint)

        // Plafon Pembiayaan : Rp. __________
        val plafonY = aStartY + aStep * 4
        canvas.drawText("Plafon Pembiayaan", aLabelX, plafonY, labelPaint)
        canvas.drawText(":", aColonX, plafonY, labelPaint)
        canvas.drawText("Rp.", aLineStart, plafonY, labelPaint)
        val plafonFormatted = MonitoringForm.formatRupiahDigits(form.plafonPembiayaan)
        drawSingleValueLine(canvas, plafonFormatted, aLineStart + 17f, aLineEnd, plafonY, valuePaint, linePaint)

        drawUnderlineRow(canvas, "Tanggal Akad", form.tanggalAkad, aLabelX, aColonX, aLineStart, aLineEnd, aStartY + aStep * 5, labelPaint, valuePaint, linePaint)

        // Tenor : ____ Bulan
        val tenorY = aStartY + aStep * 6
        val bulanWidth = labelPaint.measureText("Bulan")
        canvas.drawText("Tenor", aLabelX, tenorY, labelPaint)
        canvas.drawText(":", aColonX, tenorY, labelPaint)
        drawSingleValueLine(canvas, form.tenorBulan, aLineStart, aLineEnd - bulanWidth - 6f, tenorY, valuePaint, linePaint, center = true)
        canvas.drawText("Bulan", aLineEnd - bulanWidth, tenorY, labelPaint)

        drawUnderlineRow(canvas, "Tanggal Pencairan", form.tanggalPencairan, aLabelX, aColonX, aLineStart, aLineEnd, aStartY + aStep * 7, labelPaint, valuePaint, linePaint)

        // Card B fields
        val bLabelX = 311.5f
        val bColonX = 399f
        val bLineStart = 407f
        val bLineEnd = 549f

        drawUnderlineRow(canvas, "Tanggal Kunjungan", form.tanggalKunjungan, bLabelX, bColonX, bLineStart, bLineEnd, 109f, labelPaint, valuePaint, linePaint)
        drawUnderlineRow(canvas, "Waktu Kunjungan", form.waktuKunjungan, bLabelX, bColonX, bLineStart, bLineEnd, 130.6f, labelPaint, valuePaint, linePaint)
        drawUnderlineRow(canvas, "Petugas Lapangan", form.petugasLapangan, bLabelX, bColonX, bLineStart, bLineEnd, 152.2f, labelPaint, valuePaint, linePaint)

        // Metode Kunjungan checkboxes (carefully sized to fit cleanly inside card B)
        val mY = 173.8f
        canvas.drawText("Metode Kunjungan", bLabelX, mY, labelPaint)
        canvas.drawText(":", bColonX, mY, labelPaint)
        var cbX = bLineStart - 4f
        cbX = drawCheckboxItem(canvas, cbX, mY - 7.0f, 7.8f, form.metodeRumah, "Rumah", smallCheckPaint, cardStrokePaint, fillPaint) + 5.5f
        cbX = drawCheckboxItem(canvas, cbX, mY - 7.0f, 7.8f, form.metodeTempatUsaha, "Tempat Usaha", smallCheckPaint, cardStrokePaint, fillPaint) + 5.5f
        drawCheckboxItem(canvas, cbX, mY - 7.0f, 7.8f, form.metodeLainnya, "Lainnya", smallCheckPaint, cardStrokePaint, fillPaint)

        // Extra line for Lainnya detail (matching PDF gap)
        if (form.metodeLainnyaText.isNotBlank()) {
            drawSingleValueLine(canvas, form.metodeLainnyaText, bLineStart, bLineEnd, 190f, valuePaint, linePaint)
        } else {
            canvas.drawLine(bLineStart, 192f, bLineEnd, 192f, linePaint)
        }

        // Alamat Kunjungan (supports 2 lines cleanly)
        canvas.drawText("Alamat Kunjungan", bLabelX, 211f, labelPaint)
        canvas.drawText(":", bColonX, 211f, labelPaint)
        val addrLines = wrapText(form.alamatKunjungan, valuePaint, bLineEnd - bLineStart, maxLines = 2)
        canvas.drawLine(bLineStart, 213.5f, bLineEnd, 213.5f, linePaint)
        if (addrLines.isNotEmpty()) {
            canvas.drawText(addrLines[0], bLineStart + 2f, 211f, valuePaint)
        }
        if (addrLines.size > 1) {
            canvas.drawLine(bLineStart, 226f, bLineEnd, 226f, linePaint)
            canvas.drawText(addrLines[1], bLineStart + 2f, 223.5f, valuePaint)
        }

        drawUnderlineRow(canvas, "Nama yang Ditemui", form.namaYangDitemui, bLabelX, bColonX, bLineStart, bLineEnd, 240.5f, labelPaint, valuePaint, linePaint)

        // Hubungan dengan Anggota (slightly tighter label X-colon so text never collides)
        val hubY = 260.5f
        val hubLabelPaint = TextPaint(labelPaint).apply { textSize = 7.7f }
        canvas.drawText("Hubungan dengan Anggota", bLabelX, hubY, hubLabelPaint)
        canvas.drawText(":", 412f, hubY, labelPaint)
        drawSingleValueLine(canvas, form.hubunganDenganAnggota, 419f, bLineEnd, hubY, valuePaint, linePaint)

        // ============================================================
        // ROW 2: C. HASIL MONITORING (left) & D. DOKUMENTASI (right)
        // ============================================================
        val r2Top = 292f
        val r2Bottom = 576f
        val cardC = RectF(36f, r2Top, 344f, r2Bottom)
        val cardD = RectF(354f, r2Top, 559f, r2Bottom)
        canvas.drawRoundRect(cardC, 9f, 9f, cardStrokePaint)
        canvas.drawRoundRect(cardD, 9f, 9f, cardStrokePaint)

        drawPillHeader(canvas, 36f, r2Top - 9f, "C. HASIL MONITORING", fillPaint, minWidth = 136f)
        drawPillHeader(canvas, 354f, r2Top - 9f, "D. DOKUMENTASI (Checklist)", fillPaint, minWidth = 166f)

        val cX = 46f
        val cEnd = 333f
        val cCheckTextPaint = TextPaint(labelPaint).apply { textSize = 8.0f }

        // C1. Kesesuaian penggunaan pembiayaan dengan tujuan
        var cy = 315f
        canvas.drawText("1. Kesesuaian penggunaan pembiayaan dengan tujuan", cX, cy, labelBoldPaint)
        cy += 11f
        var xPos = cX + 10f
        xPos = drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kesesuaian == KesesuaianPembiayaan.SESUAI, "Sesuai", cCheckTextPaint, cardStrokePaint, fillPaint) + 22f
        xPos = drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kesesuaian == KesesuaianPembiayaan.SEBAGIAN_SESUAI, "Sebagian Sesuai", cCheckTextPaint, cardStrokePaint, fillPaint) + 22f
        drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kesesuaian == KesesuaianPembiayaan.TIDAK_SESUAI, "Tidak Sesuai", cCheckTextPaint, cardStrokePaint, fillPaint)
        drawUraianBlock(canvas, form.kesesuaianUraian, cX + 10f, cEnd, 348f, lineStep = 15f, lineCount = 2, labelPaint = labelPaint, valuePaint = valuePaint, linePaint = linePaint)

        // C2. Kondisi Usaha / Pekerjaan Anggota
        cy = 381f
        canvas.drawText("2. Kondisi Usaha / Pekerjaan Anggota", cX, cy, labelBoldPaint)
        cy += 11f
        xPos = cX + 10f
        xPos = drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kondisiUsaha == KondisiUsaha.BAIK, "Baik", cCheckTextPaint, cardStrokePaint, fillPaint) + 18f
        xPos = drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kondisiUsaha == KondisiUsaha.CUKUP, "Cukup", cCheckTextPaint, cardStrokePaint, fillPaint) + 18f
        xPos = drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kondisiUsaha == KondisiUsaha.KURANG, "Kurang", cCheckTextPaint, cardStrokePaint, fillPaint) + 18f
        drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kondisiUsaha == KondisiUsaha.TIDAK_ADA_USAHA, "Tidak Ada Usaha", cCheckTextPaint, cardStrokePaint, fillPaint)
        drawUraianBlock(canvas, form.kondisiUsahaUraian, cX + 10f, cEnd, 414f, lineStep = 15f, lineCount = 2, labelPaint = labelPaint, valuePaint = valuePaint, linePaint = linePaint)

        // C3. Kemampuan Anggota dalam membayar angsuran
        cy = 447f
        canvas.drawText("3. Kemampuan Anggota dalam membayar angsuran", cX, cy, labelBoldPaint)
        cy += 11f
        xPos = cX + 10f
        xPos = drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kemampuanBayar == KemampuanBayar.LANCAR, "Lancar", cCheckTextPaint, cardStrokePaint, fillPaint) + 22f
        xPos = drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kemampuanBayar == KemampuanBayar.TERDAPAT_KENDALA, "Terdapat Kendala", cCheckTextPaint, cardStrokePaint, fillPaint) + 22f
        drawCheckboxItem(canvas, xPos, cy - 1f, 9.5f, form.kemampuanBayar == KemampuanBayar.TIDAK_MAMPU, "Tidak Mampu", cCheckTextPaint, cardStrokePaint, fillPaint)
        drawUraianBlock(canvas, form.kemampuanBayarUraian, cX + 10f, cEnd, 480f, lineStep = 15f, lineCount = 2, labelPaint = labelPaint, valuePaint = valuePaint, linePaint = linePaint)

        // C4. Temuan / Catatan Lain (4 lines)
        canvas.drawText("4. Temuan / Catatan Lain", cX, 513f, labelBoldPaint)
        drawRuledTextLines(canvas, form.temuanLain, cX + 10f, cEnd, 526f, lineStep = 13.5f, lineCount = 4, valuePaint = valuePaint, linePaint = linePaint)

        // Card D contents
        val dX = 366f
        val dBoxX = 528f
        val dBoxSize = 11f
        val dItems = listOf(
            "Foto Rumah / Tempat Usaha" to form.docFotoRumah,
            "Foto Usaha / Kegiatan" to form.docFotoUsaha,
            "Foto Barang / Aset (Jika Ada)" to form.docFotoAset,
            "Dokumen Pendukung Lainnya" to form.docPendukungLain,
        )
        dItems.forEachIndexed { idx, (label, checked) ->
            val y = 321f + idx * 21f
            canvas.drawText(label, dX, y, labelPaint)
            drawCheckbox(canvas, dBoxX, y - 9f, dBoxSize, checked, cardStrokePaint, fillPaint)
        }

        // D. Catatan :
        val dCatY = 416f
        canvas.drawText("Catatan :", dX, dCatY, labelBoldPaint)
        val catLabelW = labelBoldPaint.measureText("Catatan : ")
        val dEnd = 547f
        val catLines = wrapFirstLineDifferentWidth(
            text = form.docCatatan,
            paint = valuePaint,
            firstLineMaxWidth = dEnd - (dX + catLabelW),
            nextLineMaxWidth = dEnd - dX,
            maxLines = 8
        )
        // Line 1 starts after "Catatan :"
        canvas.drawLine(dX + catLabelW, dCatY + 2.5f, dEnd, dCatY + 2.5f, linePaint)
        if (catLines.isNotEmpty()) {
            canvas.drawText(catLines[0], dX + catLabelW + 2f, dCatY, valuePaint)
        }
        // Remaining lines full width inside card D
        for (i in 1 until 8) {
            val ly = dCatY + i * 19.5f
            if (ly > r2Bottom - 10f) break
            canvas.drawLine(dX, ly + 2.5f, dEnd, ly + 2.5f, linePaint)
            if (i < catLines.size) {
                canvas.drawText(catLines[i], dX + 2f, ly, valuePaint)
            }
        }

        // ============================================================
        // ROW 3: E. TINDAK LANJUT
        // ============================================================
        val r3Top = 596f
        val r3Bottom = 724f
        val cardE = RectF(36f, r3Top, 559f, r3Bottom)
        canvas.drawRoundRect(cardE, 9f, 9f, cardStrokePaint)
        drawPillHeader(canvas, 36f, r3Top - 9f, "E. TINDAK LANJUT", fillPaint, minWidth = 114f)

        val eLeftX = 46f
        val eLeftEnd = 266f
        canvas.drawText("Rekomendasi Tindak Lanjut", eLeftX, 616f, labelBoldPaint)
        val eChecks = listOf(
            "Tidak Ada Tindak Lanjut" to form.rekTidakAda,
            "Peningkatan / Edukasi" to form.rekEdukasi,
            "Pendampingan Usaha" to form.rekPendampingan,
            "Restrukturisasi (Usulan)" to form.rekRestrukturisasi,
        )
        eChecks.forEachIndexed { idx, (label, checked) ->
            drawCheckboxItem(
                canvas,
                eLeftX + 10f,
                622f + idx * 13.5f,
                9.2f,
                checked,
                label,
                cCheckTextPaint,
                cardStrokePaint,
                fillPaint
            )
        }
        // Lainnya : ___________
        val lainY = 622f + 4 * 13.5f
        val lainLabelEnd = drawCheckboxItem(
            canvas,
            eLeftX + 10f,
            lainY,
            9.2f,
            form.rekLainnya,
            "Lainnya :",
            cCheckTextPaint,
            cardStrokePaint,
            fillPaint
        )
        drawSingleValueLine(canvas, form.rekLainnyaText, lainLabelEnd + 4f, eLeftEnd, lainY + 7.5f, valuePaint, linePaint)

        // Target & Tanggal Tindak Lanjut
        val eTargetY = 700f
        canvas.drawText("Target Tindak Lanjut :", eLeftX, eTargetY, labelBoldPaint)
        val tW = labelBoldPaint.measureText("Target Tindak Lanjut : ")
        drawSingleValueLine(canvas, form.targetTindakLanjut, eLeftX + tW, eLeftEnd, eTargetY, valuePaint, linePaint)

        val eDateY = 715f
        canvas.drawText("Tanggal Tindak Lanjut :", eLeftX, eDateY, labelBoldPaint)
        val dW = labelBoldPaint.measureText("Tanggal Tindak Lanjut : ")
        drawSingleValueLine(canvas, form.tanggalTindakLanjut, eLeftX + dW, eLeftEnd, eDateY, valuePaint, linePaint)

        // Right column of E: Uraian Tindak Lanjut :
        val eRightX = 286f
        val eRightEnd = 547f
        canvas.drawText("Uraian Tindak Lanjut :", eRightX, 616f, labelBoldPaint)
        drawRuledTextLines(canvas, form.uraianTindakLanjut, eRightX, eRightEnd, 635f, lineStep = 15.5f, lineCount = 6, valuePaint = valuePaint, linePaint = linePaint)

        // ============================================================
        // ROW 4: SIGNATURE BOXES (3 equal boxes)
        // ============================================================
        val sigTop = 734f
        val sigBottom = 808f
        val sigGap = 8f
        val sigW = (523f - sigGap * 2) / 3f

        val sigSpecs = listOf(
            SignatureSpec("Petugas Lapangan", null, form.ttdPetugasData, form.ttdPetugasNama, form.ttdPetugasTanggal),
            SignatureSpec("Manajer Cabang", null, form.ttdCabangData, form.ttdCabangNama, form.ttdCabangTanggal),
            SignatureSpec("Manajer Regional", "(Jika Diperlukan)", form.ttdRegionalData, form.ttdRegionalNama, form.ttdRegionalTanggal),
        )

        val sigTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL
            typeface = fontBold
            textSize = 8.4f
            textAlign = Paint.Align.CENTER
        }
        val sigSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL
            typeface = fontBold
            textSize = 7.6f
            textAlign = Paint.Align.CENTER
        }
        val sigNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            typeface = fontRegular
            textSize = 7.2f
            textAlign = Paint.Align.CENTER
        }
        val sigInkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 35, 85)
            style = Paint.Style.STROKE
            strokeWidth = 1.45f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        sigSpecs.forEachIndexed { i, spec ->
            val left = 36f + i * (sigW + sigGap)
            val rect = RectF(left, sigTop, left + sigW, sigBottom)
            fillPaint.color = COLOR_SIG_BG
            canvas.drawRoundRect(rect, 7f, 7f, fillPaint)
            canvas.drawRoundRect(rect, 7f, 7f, cardStrokePaint)

            canvas.drawText(spec.title, rect.centerX(), sigTop + 12.5f, sigTitlePaint)
            if (spec.subtitle != null) {
                canvas.drawText(spec.subtitle, rect.centerX(), sigTop + 21.5f, sigSubPaint)
            }

            // Render vector signature inside safe box area
            if (spec.signatureData.isNotBlank()) {
                val padTop = if (spec.subtitle != null) 25f else 18f
                val sigAreaH = (sigBottom - 26f) - (sigTop + padTop)
                val path = SignatureCodec.toAndroidPath(
                    data = spec.signatureData,
                    left = left + 22f,
                    top = sigTop + padTop,
                    width = sigW - 44f,
                    height = sigAreaH.coerceAtLeast(18f)
                )
                canvas.drawPath(path, sigInkPaint)
            }

            // Optional printed name above Tanggal line
            if (spec.signerName.isNotBlank()) {
                canvas.drawText("(${spec.signerName})", rect.centerX(), sigBottom - 16.5f, sigNamePaint)
            }

            // Tanggal : _________
            val dtY = sigBottom - 6.5f
            canvas.drawText("Tanggal :", left + 10f, dtY, labelBoldPaint)
            val dtLabelW = labelBoldPaint.measureText("Tanggal : ")
            drawSingleValueLine(canvas, spec.dateText, left + 10f + dtLabelW, rect.right - 10f, dtY, valuePaint, linePaint)
        }
    }

    private fun drawPage2Photos(
        canvas: Canvas,
        form: MonitoringForm,
        photos: List<Pair<String, String>>
    ) {
        canvas.drawColor(Color.WHITE)

        val outerRect = RectF(24f, 24f, 571f, 818f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BANNER
            style = Paint.Style.FILL
        }
        val bannerPath = Path().apply {
            addRoundRect(
                RectF(outerRect.left, outerRect.top, outerRect.right, outerRect.top + 44f),
                floatArrayOf(13f, 13f, 13f, 13f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        canvas.drawPath(bannerPath, fillPaint)
        canvas.drawRoundRect(outerRect, 13f, 13f, borderPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = fontBold
            textSize = 18f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.03f
        }
        canvas.drawText("LAMPIRAN DOKUMENTASI FOTO", outerRect.centerX(), outerRect.top + 29f, titlePaint)

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL
            typeface = fontBold
            textSize = 9.5f
        }
        val metaSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            typeface = fontRegular
            textSize = 8.5f
        }
        val infoBg = RectF(36f, 80f, 559f, 118f)
        fillPaint.color = COLOR_SIG_BG
        canvas.drawRoundRect(infoBg, 8f, 8f, fillPaint)
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        canvas.drawRoundRect(infoBg, 8f, 8f, cardStroke)

        canvas.drawText(
            "Anggota: ${form.namaAnggota.ifBlank { "-" }}  (${form.noAnggota.ifBlank { "-" }})",
            48f, 96f, metaPaint
        )
        canvas.drawText(
            "No. Pembiayaan: ${form.noPembiayaan.ifBlank { "-" }}   |   Tanggal Kunjungan: ${form.tanggalKunjungan.ifBlank { "-" }}   |   Petugas: ${form.petugasLapangan.ifBlank { "-" }}",
            48f, 110f, metaSubPaint
        )

        // 2x2 photo grid
        val gap = 14f
        val cellW = (523f - gap) / 2f
        val cellH = 315f
        val startY = 132f
        val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = fontBold
            textSize = 8.8f
        }

        photos.take(4).forEachIndexed { idx, (caption, path) ->
            val col = idx % 2
            val row = idx / 2
            val left = 36f + col * (cellW + gap)
            val top = startY + row * (cellH + gap)
            val cardRect = RectF(left, top, left + cellW, top + cellH)
            canvas.drawRoundRect(cardRect, 9f, 9f, cardStroke)

            val headerRect = RectF(left, top, left + cellW, top + 24f)
            val headerPath = Path().apply {
                addRoundRect(headerRect, floatArrayOf(8f, 8f, 8f, 8f, 0f, 0f, 0f, 0f), Path.Direction.CW)
            }
            fillPaint.color = COLOR_PILL
            canvas.drawPath(headerPath, fillPaint)
            canvas.drawText("${idx + 1}. $caption", left + 10f, top + 15.5f, captionPaint)

            val imgRect = RectF(left + 8f, top + 32f, left + cellW - 8f, top + cellH - 8f)
            val bmp = decodeScaledBitmap(path, 900, 900)
            if (bmp != null) {
                val scale = min(imgRect.width() / bmp.width, imgRect.height() / bmp.height)
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val dx = imgRect.left + (imgRect.width() - drawW) / 2f
                val dy = imgRect.top + (imgRect.height() - drawH) / 2f
                canvas.drawBitmap(
                    bmp,
                    Rect(0, 0, bmp.width, bmp.height),
                    RectF(dx, dy, dx + drawW, dy + drawH),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                bmp.recycle()
            } else {
                val errPaint = TextPaint(metaSubPaint).apply { textAlign = Paint.Align.CENTER; typeface = fontItalic }
                canvas.drawText("Foto tidak tersedia", imgRect.centerX(), imgRect.centerY(), errPaint)
            }
        }

        // Footer note
        val footPaint = TextPaint(metaSubPaint).apply { textAlign = Paint.Align.CENTER; textSize = 7.5f }
        canvas.drawText("Halaman 2 — Lampiran Dokumentasi Form Monitoring Pembiayaan", outerRect.centerX(), 805f, footPaint)
    }

    private fun decodeScaledBitmap(path: String, reqW: Int, reqH: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > reqW || bounds.outHeight / sample > reqH) {
                sample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    private fun drawPillHeader(
        canvas: Canvas,
        left: Float,
        top: Float,
        title: String,
        fillPaint: Paint,
        minWidth: Float
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = fontBold
            textSize = 9.0f
            letterSpacing = 0.02f
        }
        val textW = paint.measureText(title)
        val width = maxOf(minWidth, textW + 20f)
        val pillRect = RectF(left, top, left + width, top + 18f)
        fillPaint.color = COLOR_PILL
        canvas.drawRoundRect(pillRect, 7f, 7f, fillPaint)
        canvas.drawText(title, left + 10f, top + 12.5f, paint)
    }

    private fun drawUnderlineRow(
        canvas: Canvas,
        label: String,
        value: String,
        labelX: Float,
        colonX: Float,
        lineStart: Float,
        lineEnd: Float,
        baselineY: Float,
        labelPaint: Paint,
        valuePaint: TextPaint,
        linePaint: Paint
    ) {
        canvas.drawText(label, labelX, baselineY, labelPaint)
        canvas.drawText(":", colonX, baselineY, labelPaint)
        drawSingleValueLine(canvas, value, lineStart, lineEnd, baselineY, valuePaint, linePaint)
    }

    private fun drawSingleValueLine(
        canvas: Canvas,
        value: String,
        lineStart: Float,
        lineEnd: Float,
        baselineY: Float,
        valuePaint: TextPaint,
        linePaint: Paint,
        center: Boolean = false
    ) {
        canvas.drawLine(lineStart, baselineY + 2.5f, lineEnd, baselineY + 2.5f, linePaint)
        if (value.isBlank()) return
        val maxW = (lineEnd - lineStart - 4f).coerceAtLeast(10f)
        val fitted = fitText(value.replace("\n", " "), valuePaint, maxW)
        if (center) {
            val w = valuePaint.measureText(fitted)
            canvas.drawText(fitted, lineStart + (lineEnd - lineStart - w) / 2f, baselineY, valuePaint)
        } else {
            canvas.drawText(fitted, lineStart + 2f, baselineY, valuePaint)
        }
    }

    private fun drawCheckboxItem(
        canvas: Canvas,
        x: Float,
        topY: Float,
        size: Float,
        checked: Boolean,
        label: String,
        textPaint: TextPaint,
        strokePaint: Paint,
        fillPaint: Paint
    ): Float {
        drawCheckbox(canvas, x, topY, size, checked, strokePaint, fillPaint)
        val tx = x + size + 3.5f
        canvas.drawText(label, tx, topY + size - 1.2f, textPaint)
        return tx + textPaint.measureText(label)
    }

    private fun drawCheckbox(
        canvas: Canvas,
        x: Float,
        topY: Float,
        size: Float,
        checked: Boolean,
        strokePaint: Paint,
        fillPaint: Paint
    ) {
        val r = RectF(x, topY, x + size, topY + size)
        if (checked) {
            fillPaint.color = COLOR_CHECK_FILL
            canvas.drawRoundRect(r, 1.5f, 1.5f, fillPaint)
        }
        val boxStroke = Paint(strokePaint).apply { strokeWidth = 1.0f }
        canvas.drawRoundRect(r, 1.5f, 1.5f, boxStroke)

        if (checked) {
            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_BANNER
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val p = Path().apply {
                moveTo(x + size * 0.2f, topY + size * 0.55f)
                lineTo(x + size * 0.42f, topY + size * 0.78f)
                lineTo(x + size * 0.82f, topY + size * 0.24f)
            }
            canvas.drawPath(p, tickPaint)
        }
    }

    private fun drawUraianBlock(
        canvas: Canvas,
        text: String,
        startX: Float,
        endX: Float,
        firstBaselineY: Float,
        lineStep: Float,
        lineCount: Int,
        labelPaint: Paint,
        valuePaint: TextPaint,
        linePaint: Paint
    ) {
        val label = "Uraian : "
        canvas.drawText(label, startX, firstBaselineY, labelPaint)
        val labelW = labelPaint.measureText(label)
        val lines = wrapFirstLineDifferentWidth(
            text = text,
            paint = valuePaint,
            firstLineMaxWidth = (endX - (startX + labelW) - 2f).coerceAtLeast(20f),
            nextLineMaxWidth = (endX - startX - 2f).coerceAtLeast(20f),
            maxLines = lineCount
        )
        canvas.drawLine(startX + labelW, firstBaselineY + 2.5f, endX, firstBaselineY + 2.5f, linePaint)
        if (lines.isNotEmpty()) {
            canvas.drawText(lines[0], startX + labelW + 2f, firstBaselineY, valuePaint)
        }
        for (i in 1 until lineCount) {
            val y = firstBaselineY + i * lineStep
            canvas.drawLine(startX, y + 2.5f, endX, y + 2.5f, linePaint)
            if (i < lines.size) {
                canvas.drawText(lines[i], startX + 2f, y, valuePaint)
            }
        }
    }

    private fun drawRuledTextLines(
        canvas: Canvas,
        text: String,
        startX: Float,
        endX: Float,
        firstBaselineY: Float,
        lineStep: Float,
        lineCount: Int,
        valuePaint: TextPaint,
        linePaint: Paint
    ) {
        val lines = wrapText(text, valuePaint, (endX - startX - 4f).coerceAtLeast(20f), lineCount)
        for (i in 0 until lineCount) {
            val y = firstBaselineY + i * lineStep
            canvas.drawLine(startX, y + 2.5f, endX, y + 2.5f, linePaint)
            if (i < lines.size) {
                canvas.drawText(lines[i], startX + 2f, y, valuePaint)
            }
        }
    }

    private fun fitText(text: String, paint: TextPaint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    private fun wrapText(text: String, paint: TextPaint, maxWidth: Float, maxLines: Int): List<String> {
        return wrapFirstLineDifferentWidth(text, paint, maxWidth, maxWidth, maxLines)
    }

    private fun wrapFirstLineDifferentWidth(
        text: String,
        paint: TextPaint,
        firstLineMaxWidth: Float,
        nextLineMaxWidth: Float,
        maxLines: Int
    ): List<String> {
        if (text.isBlank() || maxLines <= 0) return emptyList()
        val result = mutableListOf<String>()
        val paragraphs = text.replace("\r\n", "\n").split("\n")
        for (para in paragraphs) {
            if (result.size >= maxLines) break
            val words = para.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                result.add("")
                continue
            }
            var current = ""
            for (word in words) {
                val limit = if (result.isEmpty()) firstLineMaxWidth else nextLineMaxWidth
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= limit) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) {
                        result.add(current)
                        if (result.size >= maxLines) break
                        current = fitText(word, paint, nextLineMaxWidth)
                    } else {
                        result.add(fitText(word, paint, limit))
                        if (result.size >= maxLines) break
                        current = ""
                    }
                }
            }
            if (current.isNotEmpty() && result.size < maxLines) {
                result.add(current)
            }
        }
        return result.take(maxLines)
    }

    private data class SignatureSpec(
        val title: String,
        val subtitle: String?,
        val signatureData: String,
        val signerName: String,
        val dateText: String
    )
}
