package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.formatDateTime
import com.example.data.prefs.AppPrefsStore
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.update.AppReleaseInfo
import com.example.update.AppUpdateController
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateState

/**
 * Top-level dialog host and toast listener for GitHub Releases in-app updates.
 * Mount once inside MainActivity so updates work seamlessly from Login, Admin, and Akun Umum.
 */
@Composable
fun AppUpdateDialogHost() {
    val context = LocalContext.current
    val state by AppUpdateController.state.collectAsStateWithLifecycle()
    val showDialog by AppUpdateController.showDialog.collectAsStateWithLifecycle()
    var canInstall by remember { mutableStateOf(AppUpdateManager.canInstallPackages(context)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstall = AppUpdateManager.canInstallPackages(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        AppUpdateController.toastEvents.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    if (!showDialog) return

    when (val current = state) {
        is AppUpdateState.UpdateAvailable -> {
            UpdateAvailableDialog(
                currentVersion = current.currentVersion,
                release = current.release,
                onDownloadClick = { AppUpdateController.startDownload(context, current.release) },
                onLaterClick = { AppUpdateController.dismissDialog() },
                onSkipVersionClick = { AppUpdateController.skipVersion(context, current.release.versionName) },
                onOpenBrowserClick = {
                    AppUpdateManager.openReleasePageInBrowser(context, current.release.htmlUrl)
                }
            )
        }

        is AppUpdateState.Downloading -> {
            UpdateDownloadingDialog(
                release = current.release,
                downloadedBytes = current.downloadedBytes,
                totalBytes = current.totalBytes,
                progress = current.progress,
                onBackgroundClick = { AppUpdateController.dismissDialog() },
                onCancelClick = { AppUpdateController.cancelDownload() }
            )
        }

        is AppUpdateState.ReadyToInstall -> {
            UpdateReadyToInstallDialog(
                release = current.release,
                canInstall = canInstall,
                onInstallClick = {
                    if (AppUpdateManager.canInstallPackages(context)) {
                        val res = AppUpdateManager.installApk(context, current.apkFile)
                        if (res.isFailure) {
                            Toast.makeText(
                                context,
                                res.exceptionOrNull()?.message ?: "Gagal membuka pemasang APK.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        AppUpdateManager.openInstallPermissionSettings(context)
                        Toast.makeText(
                            context,
                            "Aktifkan 'Izinkan dari sumber ini' lalu kembali ke aplikasi.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onDiscardClick = { AppUpdateController.clearDownloadedAndReset(context) },
                onLaterClick = { AppUpdateController.dismissDialog() }
            )
        }

        is AppUpdateState.Error -> {
            AlertDialog(
                onDismissRequest = { AppUpdateController.dismissDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = {
                    Text(
                        text = "Gagal Memproses Update",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    if (current.retryable) {
                        Button(onClick = { AppUpdateController.checkForUpdate(context, isManual = true) }) {
                            Text("Coba Lagi")
                        }
                    } else {
                        Button(
                            onClick = {
                                AppUpdateManager.openReleasePageInBrowser(context)
                                AppUpdateController.dismissDialog()
                            }
                        ) {
                            Text("Buka GitHub")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { AppUpdateController.dismissDialog() }) {
                        Text("Tutup")
                    }
                }
            )
        }

        else -> Unit
    }
}

@Composable
private fun UpdateAvailableDialog(
    currentVersion: String,
    release: AppReleaseInfo,
    onDownloadClick: () -> Unit,
    onLaterClick: () -> Unit,
    onSkipVersionClick: () -> Unit,
    onOpenBrowserClick: () -> Unit
) {
    val sizeText = remember(release.apkSizeBytes) { AppUpdateManager.formatFileSize(release.apkSizeBytes) }
    val dateText = remember(release.publishedAt) { AppUpdateManager.formatPublishedDate(release.publishedAt) }
    val hasApk = !release.apkDownloadUrl.isNullOrBlank()

    AlertDialog(
        onDismissRequest = onLaterClick,
        shape = RoundedCornerShape(24.dp),
        icon = {
            IconOrb3D(
                baseColor = MaterialTheme.colorScheme.primaryContainer,
                size = 48.dp,
                shape = RoundedCornerShape(16.dp),
                elevation = 6.dp
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = "Pembaruan tersedia",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Pembaruan Tersedia",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "v$currentVersion → v${release.versionName}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = release.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                val metaParts = listOfNotNull(
                    dateText.takeIf { it.isNotBlank() }?.let { "Rilis $it" },
                    sizeText.takeIf { it.isNotBlank() }?.let { "Ukuran $it" }
                )
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Catatan Pembaruan:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = release.releaseNotes.ifBlank {
                                "Peningkatan performa, stabilitas, dan perbaikan bug aplikasi."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!hasApk) {
                    Text(
                        text = "Rilis ini belum melampirkan file APK langsung. Anda dapat membukanya di halaman GitHub Releases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onSkipVersionClick) {
                        Text("Lewati versi ini")
                    }
                    TextButton(onClick = onOpenBrowserClick) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GitHub")
                    }
                }
            }
        },
        confirmButton = {
            if (hasApk) {
                Button(
                    onClick = onDownloadClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("update_download_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unduh & Pasang")
                }
            } else {
                Button(
                    onClick = onOpenBrowserClick,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buka Rilis")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onLaterClick) {
                Text("Nanti")
            }
        }
    )
}

@Composable
private fun UpdateDownloadingDialog(
    release: AppReleaseInfo,
    downloadedBytes: Long,
    totalBytes: Long,
    progress: Float?,
    onBackgroundClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val downloadedText = remember(downloadedBytes) { AppUpdateManager.formatFileSize(downloadedBytes).ifBlank { "0 KB" } }
    val totalText = remember(totalBytes) { AppUpdateManager.formatFileSize(totalBytes) }
    val percentText = remember(progress) {
        if (progress != null) "${(progress * 100f).toInt()}%" else "Mengunduh..."
    }

    AlertDialog(
        onDismissRequest = onBackgroundClick,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Mengunduh Update v${release.versionName}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Harap tunggu hingga file APK selesai diunduh dari GitHub Releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (totalText.isNotBlank()) "$downloadedText / $totalText" else downloadedText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onBackgroundClick,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Latar Belakang")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelClick) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun UpdateReadyToInstallDialog(
    release: AppReleaseInfo,
    canInstall: Boolean,
    onInstallClick: () -> Unit,
    onDiscardClick: () -> Unit,
    onLaterClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLaterClick,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = if (canInstall) Icons.Filled.CheckCircle else Icons.Filled.Security,
                contentDescription = null,
                tint = if (canInstall) PaidGreen else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (canInstall) "Siap Dipasang!" else "Izin Instalasi Diperlukan",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (canInstall) {
                        "File APK versi v${release.versionName} sudah selesai diunduh. Ketuk 'Pasang Sekarang' untuk memperbarui aplikasi tanpa menghapus data lokal."
                    } else {
                        "File APK v${release.versionName} sudah siap. Aktifkan izin 'Instal aplikasi tidak dikenal' untuk Aplikasi Kramat Inget agar pembaruan dapat dipasang."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onDiscardClick) {
                    Text("Hapus file unduhan")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onInstallClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("update_install_now_button")
            ) {
                Text(if (canInstall) "Pasang Sekarang" else "Izinkan & Pasang")
            }
        },
        dismissButton = {
            TextButton(onClick = onLaterClick) {
                Text("Nanti")
            }
        }
    )
}

/**
 * Compact banner shown on HomeHubScreen only when a newer version is available,
 * downloading, or ready to install.
 */
@Composable
fun AppUpdateCompactBanner(
    modifier: Modifier = Modifier
) {
    val state by AppUpdateController.state.collectAsStateWithLifecycle()

    val bannerData = when (val current = state) {
        is AppUpdateState.UpdateAvailable -> Triple(
            "Update v${current.release.versionName} tersedia",
            "Ketuk untuk unduh & pasang via GitHub",
            null as Float?
        )
        is AppUpdateState.Downloading -> {
            val pct = current.progress?.let { "${(it * 100f).toInt()}%" } ?: "..."
            Triple(
                "Mengunduh v${current.release.versionName} ($pct)",
                "Ketuk untuk melihat progres unduhan",
                current.progress
            )
        }
        is AppUpdateState.ReadyToInstall -> Triple(
            "Update v${current.release.versionName} siap dipasang",
            "Ketuk untuk melanjutkan instalasi",
            null as Float?
        )
        else -> null
    } ?: return

    Card3D(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(18.dp),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        elevation = 6.dp,
        lipDepth = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { AppUpdateController.openDialog() }
            .testTag("home_update_banner")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = if (state is AppUpdateState.ReadyToInstall) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.SystemUpdate
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bannerData.first,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = bannerData.second,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            bannerData.third?.let { pct ->
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

/**
 * Full settings card used in Admin DatabaseScreen and Akun Umum bottom sheet.
 */
@Composable
fun AppUpdateSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AppPrefsStore.ensureLoaded(context) }
    val appPrefs by AppPrefsStore.state.collectAsStateWithLifecycle()
    val updateState by AppUpdateController.state.collectAsStateWithLifecycle()
    val currentVersion = remember { AppUpdateManager.getInstalledVersionName(context) }

    val isChecking = updateState is AppUpdateState.Checking
    var showChangelog by remember { mutableStateOf(false) }
    val lastCheckedLabel = remember(appPrefs.lastUpdateCheckAtMillis) {
        if (appPrefs.lastUpdateCheckAtMillis <= 0L) "Belum pernah diperiksa"
        else "Terakhir cek: ${formatDateTime(appPrefs.lastUpdateCheckAtMillis)}"
    }

    Card3D(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        elevation = 9.dp,
        lipDepth = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(appPrefs.themePalette.gradientStartHex),
                                    Color(appPrefs.themePalette.gradientEndHex)
                                )
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = "Pembaruan Aplikasi",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pembaruan Aplikasi",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Versi terpasang v$currentVersion • GitHub Releases",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live status banner inside card
            when (val st = updateState) {
                is AppUpdateState.UpToDate -> {
                    Surface(
                        color = PaidGreenContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = PaidGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Aplikasi sudah versi terbaru (v${st.currentVersion}).",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = PaidGreen
                            )
                        }
                    }
                }

                is AppUpdateState.UpdateAvailable -> {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Versi baru tersedia: v${st.release.versionName}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = st.release.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                is AppUpdateState.Downloading -> {
                    val pct = st.progress?.let { "${(it * 100f).toInt()}%" } ?: "..."
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Mengunduh v${st.release.versionName} ($pct)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (st.progress != null) {
                                LinearProgressIndicator(
                                    progress = { st.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                }

                is AppUpdateState.ReadyToInstall -> {
                    Surface(
                        color = PaidGreenContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "APK v${st.release.versionName} selesai diunduh dan siap dipasang.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = PaidGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                is AppUpdateState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = st.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                else -> Unit
            }

            // Auto-check toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cek Update Otomatis",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lastCheckedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = appPrefs.autoCheckUpdate,
                    onCheckedChange = { AppUpdateController.setAutoCheckEnabled(context, it) },
                    modifier = Modifier.testTag("toggle_auto_check_update")
                )
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        when (updateState) {
                            is AppUpdateState.UpdateAvailable,
                            is AppUpdateState.Downloading,
                            is AppUpdateState.ReadyToInstall -> AppUpdateController.openDialog()
                            else -> AppUpdateController.checkForUpdate(context, isManual = true)
                        }
                    },
                    enabled = !isChecking,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("check_app_update_button")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Memeriksa...")
                    } else {
                        val (btnIcon, btnLabel) = when (updateState) {
                            is AppUpdateState.UpdateAvailable -> Icons.Filled.Download to "Update"
                            is AppUpdateState.Downloading -> Icons.Filled.Download to "Lihat Progres"
                            is AppUpdateState.ReadyToInstall -> Icons.Filled.CheckCircle to "Pasang"
                            else -> Icons.Filled.Refresh to "Cek Update"
                        }
                        Icon(
                            imageVector = btnIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(btnLabel)
                    }
                }

                OutlinedButton(
                    onClick = { AppUpdateManager.openReleasePageInBrowser(context) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("open_github_releases_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("GitHub")
                }
            }

            // Riwayat perubahan dari versi-versi sebelumnya (offline)
            TextButton(
                onClick = { showChangelog = true },
                modifier = Modifier.testTag("open_changelog_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Riwayat Pembaruan")
            }
        }
    }

    if (showChangelog) {
        AppChangelogDialog(
            currentVersion = currentVersion,
            onDismiss = { showChangelog = false }
        )
    }
}
