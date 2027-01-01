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
import android.text.TextPaint
import android.text.TextUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Menempelkan watermark pada foto report anggota.
 *
 * Isi watermark bisa diatur: posisi (bawah/atas/sudut), logo, jam, koordinat,
 * alamat, nama rembug, dan teks footer. Semuanya digambar langsung ke bitmap
 * sehingga ikut tersimpan di file foto (bukan overlay tampilan).
 */
object WatermarkRenderer {

    /** Posisi watermark pada foto. */
    enum class Position(val label: String) {
        BAWAH("Bawah"),
        ATAS("Atas"),
        KIRI_BAWAH("Kiri Bawah"),
        KANAN_BAWAH("Kanan Bawah"),
        KIRI_ATAS("Kiri Atas"),
        KANAN_ATAS("Kanan Atas");

        val isCorner: Boolean
            get() = this != BAWAH && this != ATAS

        val isTop: Boolean
            get() = this == ATAS || this == KIRI_ATAS || this == KANAN_ATAS

        val isLeft: Boolean
            get() = this == KIRI_BAWAH || this == KIRI_ATAS

        companion object {
            fun fromRaw(raw: String?): Position =
                entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BAWAH
        }
    }

    /** Tema warna watermark. */
    enum class Theme(
        val label: String,
        val accent: Int,
        val labelColor: Int,
        val bodyColor: Int,
        val nameColor: Int,
        val mutedColor: Int,
        /** Warna pita/kartu (dengan alpha); 0 = tanpa latar (minimal). */
        val bandColor: Int,
        val cardColor: Int
    ) {
        KARTU_KACA(
            "Kartu Kaca", 0xFFFACC15.toInt(), 0xFFFDE68A.toInt(), Color.WHITE,
            Color.WHITE, 0xFFD9F2E2.toInt(), 0xCC081A12.toInt(), 0xCC081A12.toInt()
        ),
        KLASIK(
            "Klasik", 0xFF34D399.toInt(), 0xFFB9F6D0.toInt(), Color.WHITE,
            Color.WHITE, 0xFFE5E7EB.toInt(), 0xD9000000.toInt(), 0xB8000000.toInt()
        ),
        HIJAU_KRAMAT(
            "Hijau Kramat", 0xFFFACC15.toInt(), 0xFFBBF7D0.toInt(), Color.WHITE,
            Color.WHITE, 0xFFDCFCE7.toInt(), 0xE614532D.toInt(), 0xD914532D.toInt()
        ),
        TERANG(
            "Terang Bersih", 0xFF15803D.toInt(), 0xFF166534.toInt(), 0xFF1F2937.toInt(),
            0xFF111827.toInt(), 0xFF4B5563.toInt(), 0xE6FFFFFF.toInt(), 0xE6FFFFFF.toInt()
        ),
        EMAS(
            "Emas Elegan", 0xFFFACC15.toInt(), 0xFFFDE68A.toInt(), 0xFFFFFBEB.toInt(),
            Color.WHITE, 0xFFFDE68A.toInt(), 0xE62A1A05.toInt(), 0xD92A1A05.toInt()
        ),
        MINIMAL(
            "Minimal Garis", 0xFF4ADE80.toInt(), 0xFFBBF7D0.toInt(), Color.WHITE,
            Color.WHITE, 0xFFE5E7EB.toInt(), 0, 0
        );

        companion object {
            fun fromRaw(raw: String?): Theme =
                entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                    ?: KLASIK
        }
    }

    data class Config(
        val showLogo: Boolean = true,
        val logoPath: String = "",
        val showClock: Boolean = true,
        val clockFormat: String = "dd MMM yyyy • HH:mm",
        val showCoordinates: Boolean = true,
        val showAddress: Boolean = true,
        val showRembug: Boolean = true,
        val showFooter: Boolean = true,
        val footerText: String = "Kramat Inget",
        val position: Position = Position.BAWAH,
        val theme: Theme = Theme.KLASIK,
        /** Perbesaran watermark: 0,6 = kecil, 1,0 = normal, 1,8 = sangat besar. */
        val scale: Float = 1f,
        /** Rasio lebar/tinggi foto hasil akhir; 0 = penuh tanpa potong. */
        val aspectRatio: Float = 0f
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
        runCatching { BitmapFactory.decodeFile(path, options) }
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        var sample = 1
        while (
            (options.outWidth / (sample * 2)) >= maxSide &&
            (options.outHeight / (sample * 2)) >= maxSide
        ) {
            sample *= 2
        }

        val decoded = decodeWithFallback(path, sample) ?: return null
        val rotated = applyExifRotation(path, decoded)
        if (rotated !== decoded) decoded.recycle()
        val scaled = downscale(rotated, maxSide)
        if (scaled !== rotated) rotated.recycle()
        return scaled
    }

    private fun decodeWithFallback(path: String, initialSample: Int): Bitmap? {
        val configs = listOf(
            initialSample to Bitmap.Config.ARGB_8888,
            (initialSample * 2) to Bitmap.Config.ARGB_8888,
            (initialSample * 2) to Bitmap.Config.RGB_565,
            (initialSample * 4) to Bitmap.Config.RGB_565
        )
        for ((sample, config) in configs) {
            val bitmap = try {
                BitmapFactory.decodeFile(
                    path,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample.coerceAtLeast(1)
                        inPreferredConfig = config
                    }
                )
            } catch (_: OutOfMemoryError) {
                System.gc()
                null
            } catch (_: Throwable) {
                null
            }
            if (bitmap != null) return bitmap
        }
        return null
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
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Throwable) {
            bitmap
        }
    }

    private fun downscale(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        } catch (_: Throwable) {
            bitmap
        }
    }

    private data class Layout(
        val base: Float,
        val side: Float,
        val padding: Float,
        val labelWidth: Float,
        val titleHeight: Float,
        val nameHeight: Float,
        val rembugHeight: Float,
        val lineHeight: Float,
        val footerHeight: Float,
        val rembugText: String,
        val wrappedLines: List<Pair<String, String>>,
        val contentHeight: Float,
        val titlePaint: Paint,
        val namePaint: Paint,
        val rembugPaint: Paint,
        val bodyPaint: Paint,
        val labelPaint: Paint,
        val footerPaint: Paint
    )

    private fun buildLayout(
        width: Int,
        cardWidth: Float,
        compact: Boolean,
        scale: Float,
        config: Config,
        info: Info
    ): Layout {
        val base = (width / 32f) * scale
        val titleSize = base * 0.85f
        val nameSize = base * 1.45f
        val lineSize = base * 0.95f
        val side = base * 1.1f
        val padding = if (compact) base * 1.1f else side
        val availableWidth = if (compact) cardWidth - padding * 2f else width - side * 2f

        val theme = config.theme
        val shadow = if (theme == Theme.MINIMAL) base * 0.12f else 0f
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.bodyColor
            if (shadow > 0f) setShadowLayer(shadow, 0f, shadow * 0.6f, Color.BLACK)
            textSize = lineSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.labelColor
            textSize = lineSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent
            textSize = titleSize
            typeface = Typeface.DEFAULT_BOLD
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.nameColor
            if (shadow > 0f) setShadowLayer(shadow, 0f, shadow * 0.6f, Color.BLACK)
            textSize = nameSize
            typeface = Typeface.DEFAULT_BOLD
        }
        val rembugPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.mutedColor
            textSize = base * 0.95f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.mutedColor
            textSize = base * 0.85f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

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

        val labelWidth = (infoLines.maxOfOrNull { labelPaint.measureText(it.first) } ?: 0f) + base * 0.9f
        val bodyWidth = (availableWidth - labelWidth).coerceAtLeast(base * 4f)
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
        val contentHeight = titleHeight + nameHeight + rembugHeight + bodyHeight + footerHeight

        return Layout(
            base = base,
            side = side,
            padding = padding,
            labelWidth = labelWidth,
            titleHeight = titleHeight,
            nameHeight = nameHeight,
            rembugHeight = rembugHeight,
            lineHeight = lineHeight,
            footerHeight = footerHeight,
            rembugText = rembugText,
            wrappedLines = wrappedLines,
            contentHeight = contentHeight,
            titlePaint = titlePaint,
            namePaint = namePaint,
            rembugPaint = rembugPaint,
            bodyPaint = bodyPaint,
            labelPaint = labelPaint,
            footerPaint = footerPaint
        )
    }

    /**
     * Gambar watermark di atas foto. Bitmap sumber tidak diubah; hasilnya bitmap baru.
     */
    fun render(source: Bitmap, config: Config, info: Info): Bitmap {
        val cropped = cropCenter(source, config.aspectRatio)
        return renderCropped(cropped, config, info)
    }

    /** Potong tengah foto mengikuti rasio pilihan (3:4, 4:3, 1:1, 16:9). */
    private fun cropCenter(source: Bitmap, ratio: Float): Bitmap {
        if (ratio <= 0f) return source
        val current = source.width.toFloat() / source.height.toFloat()
        if (kotlin.math.abs(current - ratio) < 0.01f) return source
        return try {
            if (current > ratio) {
                val w = (source.height * ratio).toInt().coerceIn(1, source.width)
                Bitmap.createBitmap(source, (source.width - w) / 2, 0, w, source.height)
            } else {
                val h = (source.width / ratio).toInt().coerceIn(1, source.height)
                Bitmap.createBitmap(source, 0, (source.height - h) / 2, source.width, h)
            }
        } catch (_: Throwable) { source }
    }

    private fun renderCropped(source: Bitmap, config: Config, info: Info): Bitmap {
        val width = source.width
        val height = source.height
        val output = try {
            source.copy(Bitmap.Config.ARGB_8888, true)
        } catch (_: Throwable) {
            try {
                source.copy(Bitmap.Config.RGB_565, true)
            } catch (_: Throwable) {
                null
            }
        } ?: return source
        val canvas = Canvas(output)

        val position = config.position
        val compact = position.isCorner
        val cardWidth = width * 0.66f
        val maxContentHeight = height * if (compact) 0.58f else 0.56f

        var scale = config.scale.coerceIn(0.5f, 2f)
        var layout = buildLayout(width, cardWidth, compact, scale, config, info)
        var attempts = 0
        while (layout.contentHeight > maxContentHeight && attempts < 3) {
            scale *= (maxContentHeight / layout.contentHeight).coerceIn(0.5f, 0.95f)
            layout = buildLayout(width, cardWidth, compact, scale, config, info)
            attempts++
        }

        val showLogo = config.showLogo && config.logoPath.isNotBlank()
        val base = layout.base
        val padding = layout.padding

        if (!compact) {
            // Watermark pita penuh di atas (ATAS) atau bawah (BAWAH)
            val bandHeight = (layout.contentHeight + padding * 2f).coerceAtMost(height * 0.74f)
            val bandTop = if (position.isTop) 0f else height - bandHeight
            val bandBottom = bandTop + bandHeight
            val band = config.theme.bandColor
            val bandSoft = (band and 0x00FFFFFF) or 0x66000000
            val colors = if (position.isTop) {
                intArrayOf(band, bandSoft, Color.TRANSPARENT)
            } else {
                intArrayOf(Color.TRANSPARENT, bandSoft, band)
            }
            val stops = if (position.isTop) {
                floatArrayOf(0f, 0.68f, 1f)
            } else {
                floatArrayOf(0f, 0.32f, 1f)
            }
            val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, bandTop, 0f, bandBottom,
                    colors, stops, Shader.TileMode.CLAMP
                )
            }
            if (config.theme == Theme.MINIMAL) {
                canvas.drawRect(0f, bandTop, width.toFloat(), bandBottom, bandPaint)
            } else {
                val margin = layout.side * 0.6f
                val cardRect = RectF(
                    margin, bandTop + margin * 0.4f,
                    width - margin, bandBottom - margin * 0.4f
                )
                val radius = base * 0.9f
                canvas.drawRoundRect(
                    cardRect, radius, radius,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.theme.cardColor }
                )
                canvas.drawRoundRect(
                    cardRect, radius, radius,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0x33FFFFFF
                        style = Paint.Style.STROKE
                        strokeWidth = max(1f, base * 0.06f)
                    }
                )
                // Garis aksen kiri ala mockup
                canvas.drawRoundRect(
                    RectF(cardRect.left, cardRect.top + radius * 0.5f,
                        cardRect.left + base * 0.28f, cardRect.bottom - radius * 0.5f),
                    base * 0.14f, base * 0.14f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.theme.accent }
                )
            }

            val contentLeft = layout.side + base * 0.35f
            drawContent(
                canvas = canvas,
                left = contentLeft,
                startY = bandTop + padding,
                layout = layout,
                config = config,
                info = info,
                nameMaxWidth = width - layout.side * 2f
            )

            // Logo di sudut berlawanan dengan pita
            if (showLogo) {
                val logoPad = base * 1.0f
                val box = min(base * 4.2f, width * 0.22f)
                val logoLeft = width - box - logoPad
                val logoTop = if (position.isTop) height - box - logoPad else logoPad
                drawLogo(canvas, config.logoPath, logoLeft, logoTop, box, base)
            }
        } else {
            // Watermark kartu ringkas di sudut foto
            val cardHeight = layout.contentHeight + padding * 2f
            val margin = layout.side
            val left = if (position.isLeft) margin else width - cardWidth - margin
            val top = if (position.isTop) margin else height - cardHeight - margin
            val radius = base * 0.9f
            val cardRect = RectF(left, top, left + cardWidth, top + cardHeight)
            canvas.drawRoundRect(
                cardRect, radius, radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.theme.cardColor }
            )
            canvas.drawRoundRect(
                cardRect, radius, radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x33FFFFFF
                    style = Paint.Style.STROKE
                    strokeWidth = max(1f, base * 0.06f)
                }
            )

            val contentWidth = cardWidth - padding * 2f
            val logoBox = min(base * 2.5f, cardWidth * 0.22f)
            val nameMaxWidth = if (showLogo) {
                (contentWidth - logoBox - padding * 0.4f).coerceAtLeast(base * 4f)
            } else {
                contentWidth
            }
            drawContent(
                canvas = canvas,
                left = left + padding,
                startY = top + padding,
                layout = layout,
                config = config,
                info = info,
                nameMaxWidth = nameMaxWidth
            )
            if (showLogo) {
                drawLogo(
                    canvas = canvas,
                    logoPath = config.logoPath,
                    left = left + cardWidth - padding - logoBox,
                    top = top + padding,
                    boxSize = logoBox,
                    base = base
                )
            }
        }

        return output
    }

    private fun drawContent(
        canvas: Canvas,
        left: Float,
        startY: Float,
        layout: Layout,
        config: Config,
        info: Info,
        nameMaxWidth: Float
    ) {
        var y = startY
        val titleSize = layout.titlePaint.textSize

        // Judul + garis aksen
        canvas.drawRoundRect(
            RectF(left, y, left + titleSize * 0.3f, y + titleSize * 0.9f),
            titleSize * 0.15f,
            titleSize * 0.15f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.theme.accent }
        )
        canvas.drawText(
            "REPORT ANGGOTA",
            left + titleSize * 0.62f,
            y + titleSize * 0.82f,
            layout.titlePaint
        )
        y += layout.titleHeight

        // Nama anggota
        val nameText = fitText(
            info.memberName.ifBlank { "Anggota" },
            layout.namePaint,
            nameMaxWidth
        )
        canvas.drawText(
            nameText,
            left,
            y + layout.namePaint.textSize * 0.82f,
            layout.namePaint
        )
        y += layout.nameHeight

        // Rembug • Desa
        if (config.showRembug && layout.rembugText.isNotBlank()) {
            canvas.drawText(
                layout.rembugText,
                left,
                y + layout.rembugPaint.textSize,
                layout.rembugPaint
            )
            y += layout.rembugHeight
        }

        // Baris info (waktu, koordinat, alamat)
        layout.wrappedLines.forEach { (label, text) ->
            if (label.isNotBlank()) {
                canvas.drawText(label, left, y + layout.bodyPaint.textSize, layout.labelPaint)
            }
            canvas.drawText(
                text,
                left + layout.labelWidth,
                y + layout.bodyPaint.textSize,
                layout.bodyPaint
            )
            y += layout.lineHeight
        }

        // Footer
        if (config.showFooter && config.footerText.isNotBlank()) {
            canvas.drawText(
                config.footerText.trim(),
                left,
                y + layout.footerPaint.textSize,
                layout.footerPaint
            )
        }
    }

    private fun drawLogo(
        canvas: Canvas,
        logoPath: String,
        left: Float,
        top: Float,
        boxSize: Float,
        base: Float
    ) {
        val logo = try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(logoPath, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 256 && bounds.outHeight / (sample * 2) >= 256) {
                sample *= 2
            }
            BitmapFactory.decodeFile(logoPath, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (_: Throwable) {
            null
        } ?: return

        try {
            val padding = base * 0.5f
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6FFFFFF.toInt() }
            canvas.drawRoundRect(
                RectF(left, top, left + boxSize, top + boxSize),
                boxSize * 0.22f,
                boxSize * 0.22f,
                bg
            )

            val inner = (boxSize - padding * 2f).coerceAtLeast(1f)
            val ratio = min(inner / logo.width, inner / logo.height)
            val drawWidth = logo.width * ratio
            val drawHeight = logo.height * ratio
            val dst = RectF(
                left + (boxSize - drawWidth) / 2f,
                top + (boxSize - drawHeight) / 2f,
                left + (boxSize + drawWidth) / 2f,
                top + (boxSize + drawHeight) / 2f
            )
            canvas.drawBitmap(logo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
        } finally {
            runCatching { logo.recycle() }
        }
    }

    private fun fitText(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 0f || paint.measureText(text) <= maxWidth) return text
        val textPaint = TextPaint(paint)
        return TextUtils.ellipsize(text, textPaint, maxWidth, TextUtils.TruncateAt.END).toString()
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
        // Batasi maksimal 3 baris agar watermark tidak terlalu tinggi
        return if (lines.size <= 3) lines else lines.take(3)
    }

    /** Simpan hasil ber-watermark ke folder report. */
    fun save(
        context: Context,
        bitmap: Bitmap,
        id: String,
        quality: Int = 92
    ): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "report_$id.jpg")
        file.outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 100), stream)
        }
        return file
    }

    /**
     * "Foto" contoh untuk pratinjau setelan watermark, supaya pengguna bisa
     * melihat hasil akhir (posisi, ukuran, logo) sebelum memotret.
     */
    fun samplePhoto(width: Int = 960, height: Int = 720): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF7FB3D5.toInt(), 0xFFA9CCE3.toInt(), 0xFF5D8A66.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        // Bentuk sederhana sebagai pengganti objek foto.
        // Matahari + perbukitan sederhana agar pratinjau terasa seperti foto asli.
        val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF3B0.toInt() }
        canvas.drawCircle(width * 0.80f, height * 0.20f, width * 0.07f, sun)
        val hillFar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF6FA287.toInt() }
        canvas.drawCircle(width * 0.18f, height * 0.95f, width * 0.55f, hillFar)
        val hillNear = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4E7A5A.toInt() }
        canvas.drawCircle(width * 0.85f, height * 1.05f, width * 0.60f, hillNear)
        val house = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF5EFE0.toInt() }
        canvas.drawRect(width * 0.40f, height * 0.42f, width * 0.58f, height * 0.62f, house)
        val roof = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB3543F.toInt() }
        val roofPath = android.graphics.Path().apply {
            moveTo(width * 0.37f, height * 0.42f)
            lineTo(width * 0.49f, height * 0.30f)
            lineTo(width * 0.61f, height * 0.42f)
            close()
        }
        canvas.drawPath(roofPath, roof)
        return bitmap
    }
}
