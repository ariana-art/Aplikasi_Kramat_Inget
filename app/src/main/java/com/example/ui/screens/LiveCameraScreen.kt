package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.formatDateTime
import com.example.data.prefs.AppPrefsStore
import com.example.ui.util.WatermarkRenderer
import com.example.ui.util.toWatermarkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Kamera dalam aplikasi (CameraX).
 *
 * Watermark sudah tampil langsung di layar kamera dan ukurannya bisa diubah
 * (Kecil / Normal / Besar / Ekstra) tanpa menutup kamera. Hasil jepretan
 * langsung diberi watermark dan disimpan memakai ukuran foto dari setelan.
 */
@Composable
fun LiveCameraScreen(
    latitude: Double?,
    longitude: Double?,
    address: String,
    onPhotoCaptured: (File) -> Unit,
    onCancel: () -> Unit,
    onMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val prefs by AppPrefsStore.state.collectAsStateWithLifecycle()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    // Hidupkan kamera; ikut berganti saat lensa depan/belakang dipilih.
    LaunchedEffect(hasPermission, lensFacing, previewView) {
        val view = previewView ?: return@LaunchedEffect
        if (!hasPermission) return@LaunchedEffect
        cameraError = null
        runCatching {
            val provider = awaitCameraProvider(context)
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(view.surfaceProvider)
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            val selector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
            imageCapture = capture
        }.onFailure { error ->
            cameraError = error.message ?: "Kamera tidak dapat dibuka."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                val future = ProcessCameraProvider.getInstance(context)
                if (future.isDone) future.get().unbindAll()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        previewView = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            // Watermark langsung aktif di layar kamera.
            LiveWatermarkOverlay(
                scale = prefs.wmScale,
                showLogo = prefs.wmShowLogo,
                logoPath = prefs.wmLogoPath,
                address = address,
                latitude = latitude,
                longitude = longitude,
                position = prefs.wmPosition,
                showClock = prefs.wmShowClock,
                showCoordinates = prefs.wmShowCoordinates,
                showAddress = prefs.wmShowAddress,
                footerText = prefs.wmFooterText,
                showFooter = prefs.wmShowFooter,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CameraPermissionCard(
                onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onCancel = onCancel,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            )
        }

        // Bar atas: tombol tutup, ukuran watermark, ganti kamera
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoundIconButton(onClick = onCancel, tag = "live_camera_close") {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup kamera", tint = Color.White)
                }
                Spacer(modifier = Modifier.weight(1f))
                RoundIconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    tag = "live_camera_switch"
                ) {
                    Icon(
                        Icons.Filled.Cameraswitch,
                        contentDescription = "Ganti kamera",
                        tint = Color.White
                    )
                }
            }
            Text(
                text = "Watermark aktif • ukuran ${(prefs.wmScale * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WATERMARK_SIZES.forEach { option ->
                    val selected = kotlin.math.abs(prefs.wmScale - option.scale) < 0.02f
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clickable {
                                AppPrefsStore.update(context) { it.copy(wmScale = option.scale) }
                            }
                            .testTag("live_camera_size_${option.label.lowercase()}")
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Bar bawah: tombol jepret
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            cameraError?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White,
                modifier = Modifier
                    .size(74.dp)
                    .clickable(enabled = hasPermission && !isCapturing) {
                        val capture = imageCapture
                        if (capture == null) {
                            onMessage("Kamera belum siap. Tunggu sebentar lalu coba lagi.")
                            return@clickable
                        }
                        isCapturing = true
                        capturePhotoToFile(
                            context = context,
                            capture = capture,
                            onSuccess = { file ->
                                isCapturing = false
                                onPhotoCaptured(file)
                            },
                            onFailure = { message ->
                                isCapturing = false
                                onMessage(message)
                            }
                        )
                    }
                    .testTag("live_camera_shutter"),
                border = BorderStroke(4.dp, Color.White.copy(alpha = 0.5f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isCapturing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            Icons.Filled.PhotoCamera,
                            contentDescription = "Ambil foto",
                            tint = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.5f)
            ) {
                Text(
                    text = "Watermark otomatis • ukuran foto ${prefs.photoSizePreset.label.lowercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/** Watermark yang tampil langsung di atas preview kamera. */
@Composable
private fun LiveWatermarkOverlay(
    scale: Float,
    showLogo: Boolean,
    logoPath: String,
    address: String,
    latitude: Double?,
    longitude: Double?,
    position: String,
    showClock: Boolean,
    showCoordinates: Boolean,
    showAddress: Boolean,
    footerText: String,
    showFooter: Boolean,
    modifier: Modifier = Modifier
) {
    val parsed = WatermarkRenderer.Position.fromRaw(position)
    val bandHeight = (150f * scale).dp.coerceIn(110.dp, 260.dp)
    val bottomReserve = if (parsed.isTop) 0.dp else 168.dp
    val alignment = if (parsed.isTop) Alignment.TopStart else Alignment.BottomStart
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .align(alignment)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = bottomReserve, top = if (parsed.isTop) 108.dp else 0.dp)
                .height(bandHeight)
                .background(Color(0xCC081A12), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = if (parsed.isTop) Arrangement.Top else Arrangement.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 14.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                )
                Text(
                    text = "REPORT ANGGOTA",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.weight(1f))
                if (showLogo && logoPath.isNotBlank()) {
                    AsyncImage(
                        model = File(logoPath),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size((26f * scale).dp.coerceIn(20.dp, 52.dp))
                            .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                            .padding(2.dp)
                    )
                }
            }
            Text(
                text = "Nama anggota diisi setelah memotret",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = (13f * scale).sp
                ),
                color = Color.White
            )
            if (showClock) {
                Text(
                    text = "Waktu  ${formatDateTime(System.currentTimeMillis())}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = (9.5f * scale).sp),
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            if (showCoordinates && latitude != null && longitude != null) {
                Text(
                    text = "Koordinat  " + String.format(Locale.US, "%.6f, %.6f", latitude, longitude),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = (9.5f * scale).sp),
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            if (showAddress && address.isNotBlank()) {
                Text(
                    text = "Alamat  $address",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = (9.5f * scale).sp),
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2
                )
            }
            if (showFooter && footerText.isNotBlank()) {
                Text(
                    text = footerText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = (9f * scale).sp),
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun RoundIconButton(
    onClick: () -> Unit,
    tag: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.45f),
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun CameraPermissionCard(
    onRequest: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Izin kamera diperlukan",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Aplikasi memakai kamera untuk memotret anggota dengan watermark otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onRequest)
                ) {
                    Text(
                        text = "Izinkan Kamera",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(vertical = 12.dp),
                        textAlign = TextAlign.Center
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onCancel)
                ) {
                    Text(
                        text = "Batal",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

internal data class WatermarkSizeOption(val label: String, val scale: Float)

private val WATERMARK_SIZES = listOf(
    WatermarkSizeOption("Kecil", 0.75f),
    WatermarkSizeOption("Normal", 1f),
    WatermarkSizeOption("Besar", 1.3f),
    WatermarkSizeOption("Ekstra", 1.65f)
)

private suspend fun awaitCameraProvider(context: Context): ProcessCameraProvider {
    val future = ProcessCameraProvider.getInstance(context)
    if (future.isDone) return future.get()
    return suspendCancellableCoroutine { continuation ->
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { provider -> continuation.resume(provider) }
                    .onFailure { error -> continuation.resumeWithException(error) }
            },
            ContextCompat.getMainExecutor(context)
        )
    }
}

/** File sementara hasil kamera, nanti diproses watermark & diperkecil. */
fun createLiveCaptureFile(context: Context): File {
    val dir = File(context.cacheDir, "live_camera").apply { mkdirs() }
    return File(dir, "shot_${System.currentTimeMillis()}.jpg")
}

/** Ambil gambar lalu serahkan file mentahnya ke pemanggil. */
private fun capturePhotoToFile(
    context: Context,
    capture: ImageCapture,
    onSuccess: (File) -> Unit,
    onFailure: (String) -> Unit
) {
    val target = createLiveCaptureFile(context)
    val options = ImageCapture.OutputFileOptions.Builder(target).build()
    capture.takePicture(
        options,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                onSuccess(target)
            }

            override fun onError(exception: ImageCaptureException) {
                onFailure("Gagal memotret: ${exception.message ?: "tidak diketahui"}")
            }
        }
    )
}

/**
 * Pratinjau foto yang sudah ditempeli watermark, dipakai di form report
 * supaya petugas langsung melihat hasil akhirnya (posisi, ukuran, logo).
 */
@Composable
fun WatermarkedPhotoPreview(
    photoPath: String,
    memberName: String,
    rembugName: String,
    village: String,
    address: String,
    latitude: Double?,
    longitude: Double?,
    modifier: Modifier = Modifier
) {
    val prefs by AppPrefsStore.state.collectAsStateWithLifecycle()
    var bitmap by remember(photoPath) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(
        photoPath,
        memberName,
        rembugName,
        village,
        address,
        latitude,
        longitude,
        prefs.wmPosition,
        prefs.wmScale,
        prefs.wmShowLogo,
        prefs.wmLogoPath,
        prefs.wmShowClock,
        prefs.wmClockFormat,
        prefs.wmShowCoordinates,
        prefs.wmShowAddress,
        prefs.wmShowRembug,
        prefs.wmShowFooter,
        prefs.wmFooterText,
        prefs.photoAspectRatio,
        prefs.wmTheme
    ) {
        bitmap = withContext(Dispatchers.Default) {
            try {
                val source = WatermarkRenderer.loadBitmap(photoPath, maxSide = 900)
                    ?: return@withContext null
                try {
                    WatermarkRenderer.render(
                        source = source,
                        config = prefs.toWatermarkConfig(),
                        info = WatermarkRenderer.Info(
                            memberName = memberName,
                            rembugName = rembugName,
                            village = village,
                            address = address,
                            latitude = latitude,
                            longitude = longitude,
                            capturedAtMillis = System.currentTimeMillis()
                        )
                    )
                } catch (_: Throwable) {
                    source
                }
            } catch (_: Throwable) {
                null
            }
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = "Pratinjau foto ber-watermark",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}
