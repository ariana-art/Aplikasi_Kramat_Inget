package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Helper kompatibilitas gambar untuk berbagai jenis HP Android & link Google Drive.
 *
 * - Mendukung fallback URL Google Drive (thumbnail -> lh3 -> uc?export=view -> URL asli)
 *   karena sebagian HP/jaringan menolak salah satu endpoint.
 * - Menonaktifkan hardware bitmap agar tidak crash di ROM lawas atau saat rendering software.
 * - Membatasi ukuran decode agar tidak OutOfMemoryError di HP RAM kecil.
 */
object DriveImageCompat {
    private val FILE_D_REGEX = Regex("""/file/d/([a-zA-Z0-9_-]+)""")
    private val ID_PARAM_REGEX = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")
    private val LH3_REGEX = Regex("""lh3\.googleusercontent\.com/d/([a-zA-Z0-9_-]+)""")

    fun extractDriveFileId(rawUrl: String): String? {
        val url = rawUrl.trim()
        if (url.isBlank()) return null
        FILE_D_REGEX.find(url)?.groupValues?.getOrNull(1)?.let { return it }
        LH3_REGEX.find(url)?.groupValues?.getOrNull(1)?.let { return it }
        if (url.contains("drive.google.com", ignoreCase = true) ||
            url.contains("docs.google.com", ignoreCase = true)
        ) {
            ID_PARAM_REGEX.find(url)?.groupValues?.getOrNull(1)?.let { return it }
        }
        return null
    }

    /** Daftar kandidat URL gambar berurutan dari yang paling ringan/kompatibel. */
    fun candidateUrls(rawUrl: String, width: Int = 1280): List<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return emptyList()
        val id = extractDriveFileId(trimmed) ?: return listOf(trimmed)
        return linkedSetOf(
            "https://drive.google.com/thumbnail?id=$id&sz=w$width",
            "https://lh3.googleusercontent.com/d/$id=w$width",
            "https://drive.google.com/uc?export=view&id=$id",
            trimmed
        ).toList()
    }

    /** Link yang paling aman dibuka di browser/aplikasi Drive eksternal. */
    fun externalViewUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val id = extractDriveFileId(trimmed) ?: return trimmed
        return "https://drive.google.com/file/d/$id/view"
    }

    /** Buka URL eksternal dengan aman + pesan error bila tidak ada aplikasi pendukung. */
    fun openExternalUrl(
        context: Context,
        rawUrl: String,
        onError: (String) -> Unit = {}
    ) {
        val url = rawUrl.trim()
        if (url.isBlank()) {
            onError("Link foto belum tersedia.")
            return
        }
        val target = externalViewUrl(url)
        val parsed = runCatching { Uri.parse(target) }.getOrNull()
        if (parsed == null || (parsed.scheme != "https" && parsed.scheme != "http")) {
            onError("Link foto tidak valid.")
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                onError("Tidak ada browser/aplikasi untuk membuka foto.")
            }
    }

    private val pdfImageClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Unduh & decode gambar dari URL (mis. Google Drive) untuk keperluan PDF/cetak.
     * Mencoba beberapa URL kandidat Google Drive dan melakukan downscale agar aman dari OOM.
     * Harus dipanggil dari background thread (Dispatchers.IO).
     */
    fun downloadScaledBitmap(rawUrl: String, targetWidth: Int, driveWidth: Int = 800): Bitmap? {
        val candidates = candidateUrls(rawUrl, width = driveWidth)
        if (candidates.isEmpty()) return null
        val safeTargetW = targetWidth.coerceAtLeast(60)
        for (url in candidates) {
            val bytes = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Android)")
                    .build()
                pdfImageClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body ?: return@use null
                    val contentType = body.contentType()?.toString().orEmpty()
                    if (contentType.contains("text/html", ignoreCase = true)) return@use null
                    val data = body.bytes()
                    if (data.isEmpty()) null else data
                }
            }.getOrNull() ?: continue

            val bitmap = runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= safeTargetW * 2) sample *= 2
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }.getOrNull()
            if (bitmap != null) return bitmap
        }
        return null
    }
}

/**
 * Komponen gambar lintas perangkat dengan placeholder, fallback URL Google Drive,
 * ikon error yang jelas, dan pembatasan ukuran decode.
 */
@Composable
fun CompatibleAsyncImage(
    rawUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    targetSizePx: Int = 1080,
    driveWidth: Int = 1280
) {
    val context = LocalContext.current
    val candidates = remember(rawUrl, driveWidth) {
        DriveImageCompat.candidateUrls(rawUrl, width = driveWidth)
    }
    var attemptIndex by remember(rawUrl) { mutableIntStateOf(0) }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        val currentUrl = candidates.getOrNull(attemptIndex)
        if (currentUrl.isNullOrBlank()) {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(24.dp)
            )
        } else {
            val request = remember(context, currentUrl, targetSizePx) {
                ImageRequest.Builder(context)
                    .data(currentUrl)
                    .size(targetSizePx)
                    .allowHardware(false)
                    .crossfade(true)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    }
                },
                error = {
                    val hasFallback = attemptIndex < candidates.lastIndex
                    if (hasFallback) {
                        LaunchedEffect(currentUrl, attemptIndex) {
                            attemptIndex += 1
                        }
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.BrokenImage,
                                contentDescription = "Foto gagal dimuat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            )
        }
    }
}

/** Komponen gambar lokal (File) yang aman dari crash hardware bitmap / OOM. */
@Composable
fun CompatibleLocalImage(
    filePath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    targetSizePx: Int = 1080
) {
    val context = LocalContext.current
    val file = remember(filePath) { if (filePath.isBlank()) null else File(filePath) }
    val exists = remember(filePath) { file != null && file.exists() && file.length() > 0L }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (!exists || file == null) {
            Icon(
                imageVector = Icons.Filled.BrokenImage,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(24.dp)
            )
        } else {
            val request = remember(context, file.absolutePath, file.lastModified(), targetSizePx) {
                ImageRequest.Builder(context)
                    .data(file)
                    .size(targetSizePx)
                    .allowHardware(false)
                    .crossfade(true)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    }
                },
                error = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.BrokenImage,
                            contentDescription = "Foto gagal dimuat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            )
        }
    }
}
