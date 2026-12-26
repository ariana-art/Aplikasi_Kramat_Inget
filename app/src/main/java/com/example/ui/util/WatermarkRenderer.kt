package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Menempelkan watermark pada foto report anggota.
 *
 * Isi watermark bisa diatur Admin: logo, jam, koordinat, alamat, nama rembug,
 * dan teks footer. Semuanya digambar langsung ke bitmap sehingga ikut tersimpan
 * di file foto (bukan overlay tampilan).
 */
object WatermarkRenderer {

    data class Config(
        val showLogo: Boolean = true,
        val logoPath: String = "",
        val showClock: Boolean = true,
        val clockFormat: String = "dd MMM yyyy • HH:mm",
        val showCoordinates: Boolean = true,
        val showAddress: Boolean = true,
        val showRembug: Boolean = true,
        val showFooter: Boolean = true,
        val footerText: String = "Kramat Inget"
    )

    data class Info(
        val memberName: String,
        val rembugName: String,
        val village: String = "",
        val address: String = "",
        val latitude: Double? = null,
        val longitude: Double? = null,
        val capturedAtMillis: Long = System.currentTimeMillis()
    )

    private const val MAX_SIDE = 1600
    private const val ACCENT_COLOR = 0xFF34D399.toInt()

    /** Muat foto dari path, sekaligus perbaiki rotasi EXIF dari kamera. */
    fun loadBitmap(path: String, maxSide: Int = MAX_SIDE): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        var sample = 1
        while (
            (options.outWidth / (sample * 2)) >= maxSide &&
            (options.outHeight / (sample * 2)) >= maxSide
        ) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return null

        val rotated = applyExifRotation(path, decoded)
        return downscale(rotated, maxSide)
    }

    private fun applyExifRotation(path: String, bitmap: Bitmap): Bitmap {
        val degrees = runCatching {
            @Suppress("DEPRECATION")
            val exif = ExifInterface(path)
            when (
                exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun downscale(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    /**
     * Gambar watermark di atas foto. Bitmap sumber tidak diubah; hasilnya bitmap baru.
     */
    fun render(source: Bitmap, config: Config, info: Info): Bitmap {
        val width = source.width
        val height = source.height
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)

        val base = width / 32f
        val titleSize = base * 0.85f
        val nameSize = base * 1.45f
        val lineSize = base * 0.95f
        val gap = base * 0.42f
        val side = base * 1.1f

        // --- Kumpulkan baris info ---
        val infoLines = buildList {
            if (config.showClock) {
                val pattern = config.clockFormat.ifBlank { "dd MMM yyyy • HH:mm" }
                val formatted = runCatching {
                    SimpleDateFormat(pattern, Locale("id", "ID")).format(Date(info.capturedAtMillis))
                }.getOrDefault("-")
                add("Waktu" to formatted)
            }
            if (config.showCoordinates) {
                val coords = if (info.latitude != null && info.longitude != null) {
                    String.format(Locale.US, "%.6f, %.6f", info.latitude, info.longitude)
                } else {
                    "Tidak tersedia"
                }
                add("Koordinat" to coords)
            }
            if (config.showAddress) {
                add("Alamat" to info.address.ifBlank { "-" })
            }
        }

        val rembugText = buildString {
            if (info.rembugName.isNotBlank()) append("Rembug ").append(info.rembugName)
            if (info.village.isNotBlank()) {
                if (isNotEmpty()) append("  •  ")
                append("Desa ").append(info.village)
            }
        }

        val labelWidth = base * 3.6f
        val bodyWidth = width - side * 2f - labelWidth

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = lineSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB9F6D0.toInt()
            textSize = lineSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ACCENT_COLOR
            textSize = titleSize
            typeface = Typeface.create(Typeface.DEFAULT_BOLD)
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = nameSize
            typeface = Typeface.create(Typeface.DEFAULT_BOLD)
        }
        val rembugPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5E7EB.toInt()
            textSize = base * 0.95f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5E7EB.toInt()
            textSize = base * 0.85f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        // Hitung baris info (dengan pembungkusan alamat)
        val wrappedLines = mutableListOf<Pair<String, String>>()
        infoLines.forEach { (label, value) ->
            wrapText(value, bodyPaint, bodyWidth).forEachIndexed { index, text ->
                wrappedLines.add((if (index == 0) label else "") to text)
            }
        }

        val titleHeight = titleSize * 1.75f
        val nameHeight = nameSize * 1.5f
        val rembugHeight = if (config.showRembug && rembugText.isNotBlank()) rembugPaint.textSize * 1.7f else 0f
        val lineHeight = lineSize * 1.62f
        val bodyHeight = wrappedLines.size * lineHeight
        val footerHeight = if (config.showFooter && config.footerText.isNotBlank()) footerPaint.textSize * 1.9f else 0f

        val bandHeight = min(
            height * 0.68f,
            side * 1.4f + titleHeight + nameHeight + rembugHeight + bodyHeight + footerHeight
        )
        val bandTop = height - bandHeight

        // Gradasi gelap agar teks tetap terbaca
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, bandTop, 0f, height.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    0x66000000,
                    0xD9000000.toInt()
                ),
                floatArrayOf(0f, 0.32f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, bandTop, width.toFloat(), height.toFloat(), bandPaint)

        var cursor = bandTop + side

        // Judul + garis aksen
        canvas.drawRoundRect(
            RectF(cursor, cursor, cursor + titleSize * 0.3f, cursor + titleSize * 0.9f),
            titleSize * 0.15f,
            titleSize * 0.15f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACCENT_COLOR }
        )
        canvas.drawText(
            "REPORT ANGGOTA",
            cursor + titleSize * 0.62f,
            cursor + titleSize * 0.82f,
            titlePaint
        )
        cursor += titleHeight

        // Nama anggota
        canvas.drawText(
            info.memberName.ifBlank { "Anggota" },
            cursor,
            cursor + nameSize * 0.82f,
            namePaint
        )
        cursor += nameHeight

        // Rembug • Desa
        if (config.showRembug && rembugText.isNotBlank()) {
            canvas.drawText(rembugText, cursor, cursor + rembugPaint.textSize, rembugPaint)
            cursor += rembugHeight
        }

        // Baris info (waktu, koordinat, alamat)
        wrappedLines.forEach { (label, text) ->
            if (label.isNotBlank()) {
                canvas.drawText(label, cursor, cursor + lineSize, labelPaint)
            }
            canvas.drawText(text, cursor + labelWidth, cursor + lineSize, bodyPaint)
            cursor += lineHeight
        }

        // Footer
        if (config.showFooter && config.footerText.isNotBlank()) {
            canvas.drawText(
                config.footerText.trim(),
                cursor,
                cursor + footerPaint.textSize,
                footerPaint
            )
        }

        // Logo (kanan atas)
        if (config.showLogo && config.logoPath.isNotBlank()) {
            drawLogo(canvas, config.logoPath, width, base)
        }

        return output
    }

    private fun drawLogo(canvas: Canvas, logoPath: String, width: Int, base: Float) {
        val logo = runCatching {
            BitmapFactory.decodeFile(logoPath)
        }.getOrNull() ?: return

        val padding = base * 0.5f
        val boxSize = base * 4.2f
        val boxSizeAdjusted = min(boxSize, width * 0.22f)
        val left = width - boxSizeAdjusted - padding * 2f
        val top = padding * 2f

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6FFFFFF.toInt() }
        canvas.drawRoundRect(
            RectF(left, top, left + boxSizeAdjusted, top + boxSizeAdjusted),
            boxSizeAdjusted * 0.22f,
            boxSizeAdjusted * 0.22f,
            bg
        )

        val inner = boxSizeAdjusted - padding * 2f
        val ratio = min(inner / logo.width, inner / logo.height)
        val drawWidth = logo.width * ratio
        val drawHeight = logo.height * ratio
        val dst = RectF(
            left + (boxSizeAdjusted - drawWidth) / 2f,
            top + (boxSizeAdjusted - drawHeight) / 2f,
            left + (boxSizeAdjusted + drawWidth) / 2f,
            top + (boxSizeAdjusted + drawHeight) / 2f
        )
        canvas.drawBitmap(logo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("-")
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
        // Batasi maksimal 3 baris agar band tidak terlalu tinggi
        return if (lines.size <= 3) lines else lines.take(3)
    }

    /** Simpan hasil ber-watermark ke folder report. */
    fun save(context: Context, bitmap: Bitmap, id: String): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "report_$id.jpg")
        file.outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        }
        return file
    }
}
