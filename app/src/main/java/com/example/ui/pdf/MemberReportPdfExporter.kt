package com.example.ui.pdf

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.model.MemberReport
import com.example.data.model.formatDateTime
import com.example.data.model.formatShortDate
import com.example.data.model.startOfDayMillis
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Pembuat PDF rekap foto anggota satu tanggal report.
 * Tampilan mengikuti tema pilihan petugas pada preview cetak.
 */
object MemberReportPdfExporter {

    data class Options(
        val headerTitle: String = "REKAP FOTO ANGGOTA",
        val headerSubtitle: String = "Koperasi Kramat Inget",
        val footerNote: String = "Dicetak dari Aplikasi Kramat Inget",
        val includePhotos: Boolean = true,
        val landscape: Boolean = false,
        val showAddress: Boolean = true,
        val showMapsLink: Boolean = true,
        val showNote: Boolean = true,
        val theme: RecapPrintTheme = RecapPrintTheme.HIJAU_KRAMAT
    )

    /** Saring report berdasarkan batas tanggal (mulai dari tanggal tertentu). */
    fun filterReports(
        reports: List<MemberReport>,
        fromDayMillis: Long?
    ): List<MemberReport> = if (fromDayMillis == null) {
        reports
    } else {
        reports.filter { it.capturedAtMillis >= fromDayMillis }
    }

    /** Saring report hanya pada satu tanggal tertentu. */
    fun filterReportsOnDay(
        reports: List<MemberReport>,
        dayMillis: Long
    ): List<MemberReport> {
        val day = startOfDayMillis(dayMillis)
        return reports.filter { startOfDayMillis(it.capturedAtMillis) == day }
    }

    /** Dokumen rekap yang sama untuk preview layar dan PDF. */
    fun documentFor(
        reports: List<MemberReport>,
        dateText: String,
        options: Options
    ): RecapPrintDocument {
        val rows = reports.map { report ->
            val wilayah = listOfNotNull(
                report.village.takeIf { it.isNotBlank() },
                report.rembugName.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            val waktuPetugas = listOfNotNull(
                formatDateTime(report.capturedAtMillis)
                    .substringAfter(", ", "")
                    .takeIf { it.isNotBlank() }
                    ?.let { "Jam $it" },
                report.createdBy.takeIf { it.isNotBlank() }?.let { "Petugas $it" },
                report.memberCode.takeIf { it.isNotBlank() }?.let { "Kode $it" }
            ).joinToString(" · ")
            RecapPrintRow(
                title = report.memberName.ifBlank { "-" },
                lines = listOfNotNull(
                    wilayah.takeIf { it.isNotBlank() },
                    waktuPetugas.takeIf { it.isNotBlank() },
                    report.note.takeIf { options.showNote && it.isNotBlank() },
                    report.address.takeIf { options.showAddress && it.isNotBlank() },
                    report.mapsUrl().takeIf { options.showMapsLink && !it.isNullOrBlank() }
                ),
                photoPath = report.photoPath,
                photoUrl = report.photoUrl
            )
        }
        return RecapPrintDocument(
            title = options.headerTitle.ifBlank { "REKAP FOTO ANGGOTA" },
            headerName = options.headerSubtitle.trim()
                .ifBlank { "Koperasi Kramat Inget" },
            dateText = dateText,
            countText = "${reports.size} report",
            totalText = null,
            petugasText = reports.map { it.createdBy.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", "),
            footerNote = options.footerNote,
            rows = rows,
            includePhotos = options.includePhotos,
            filePrefix = "rekap_foto_anggota"
        )
    }

    fun buildPdf(
        context: Context,
        reports: List<MemberReport>,
        filterLabel: String,
        options: Options
    ): File {
        val dateText = filterLabel
            .removePrefix("Tanggal report: ")
            .removePrefix("Filter: ")
        return RecapPdfRenderer.buildPdf(
            context,
            documentFor(reports, dateText, options),
            options.theme
        )
    }

    fun printPdf(
        context: Context,
        file: File,
        jobName: String,
        landscape: Boolean = false
    ) {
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
        val mediaSize = if (landscape) {
            PrintAttributes.MediaSize.ISO_A4.asLandscape()
        } else {
            PrintAttributes.MediaSize.ISO_A4.asPortrait()
        }
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder().setMediaSize(mediaSize).build()
        )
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

    fun singleDayLabelFor(dayMillis: Long): String =
        "Tanggal report: ${formatShortDate(dayMillis)}"
}
