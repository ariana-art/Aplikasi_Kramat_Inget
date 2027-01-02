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
import com.example.data.model.TransferProof
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Pembuat PDF rekap bukti transfer satu tanggal transaksi.
 * Tampilan mengikuti tema pilihan petugas pada preview cetak.
 */
object TransferProofPdfExporter {

    data class Options(
        val headerTitle: String = "REKAP BUKTI TRANSFER",
        val headerSubtitle: String = "Koperasi Kramat Inget",
        val footerNote: String = "Dicetak dari Aplikasi Kramat Inget",
        val includePhotos: Boolean = true,
        val landscape: Boolean = false,
        val showVillage: Boolean = true,
        val showRembug: Boolean = true,
        val theme: RecapPrintTheme = RecapPrintTheme.HIJAU_KRAMAT
    )

    /** Dokumen rekap yang sama untuk preview layar dan PDF. */
    fun documentFor(
        proofs: List<TransferProof>,
        dateText: String,
        options: Options
    ): RecapPrintDocument {
        val rows = proofs.map { proof ->
            val wilayah = listOfNotNull(
                proof.village.takeIf { options.showVillage && it.isNotBlank() },
                proof.rembugName.takeIf { options.showRembug && it.isNotBlank() }
            ).joinToString(" · ")
            RecapPrintRow(
                title = proof.memberName.ifBlank { "-" },
                lines = listOfNotNull(
                    wilayah.takeIf { it.isNotBlank() },
                    proof.createdBy.takeIf { it.isNotBlank() }?.let { "Petugas $it" },
                    proof.notes.takeIf { it.isNotBlank() }
                ),
                rightText = if (proof.amount > 0L) formatRupiah(proof.amount) else "-",
                photoPath = proof.photoPath,
                photoUrl = proof.photoUrl
            )
        }
        return RecapPrintDocument(
            title = options.headerTitle.ifBlank { "REKAP BUKTI TRANSFER" },
            headerName = options.headerSubtitle.trim()
                .ifBlank { "Koperasi Kramat Inget" },
            dateText = dateText,
            countText = "${proofs.size} data",
            totalText = formatRupiah(proofs.sumOf { it.amount.coerceAtLeast(0L) }),
            petugasText = proofs.map { it.createdBy.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", "),
            footerNote = options.footerNote,
            rows = rows,
            includePhotos = options.includePhotos,
            filePrefix = "rekap_bukti_transfer"
        )
    }

    fun buildPdf(
        context: Context,
        proofs: List<TransferProof>,
        filterLabel: String,
        options: Options
    ): File {
        val dateText = filterLabel
            .removePrefix("Tanggal transaksi: ")
            .removePrefix("Filter: ")
        return RecapPdfRenderer.buildPdf(
            context,
            documentFor(proofs, dateText, options),
            options.theme
        )
    }

    fun printPdf(context: Context, file: File, jobName: String, landscape: Boolean = false) {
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
