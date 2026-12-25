package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.prefs.AppPrefsStore
import com.example.ui.components.ExternalPickerGuard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Metadata for a single GitHub Release fetched from the GitHub Releases API.
 */
data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val publishedAt: String,
    val htmlUrl: String
)

/**
 * Reactive UI state for automatic and manual in-app update checks.
 */
sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String
    ) : AppUpdateState

    data class UpdateAvailable(
        val currentVersion: String,
        val release: AppReleaseInfo
    ) : AppUpdateState

    data class Downloading(
        val release: AppReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float?
    ) : AppUpdateState

    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFile: File
    ) : AppUpdateState

    data class Error(
        val message: String,
        val retryable: Boolean = true
    ) : AppUpdateState
}

/**
 * Pure helper utilities and Android download/install implementation for GitHub Releases updates.
 */
object AppUpdateManager {
    const val DEFAULT_GITHUB_REPO = "ariana-art/Aplikasi_Kramat_Inget"
    const val AUTO_CHECK_INTERVAL_MILLIS = 5L * 60L * 1000L // 5 menit: cek tiap kali aplikasi dibuka
    private const val UPDATE_CACHE_SUBDIR = "updates"
    private const val DOWNLOAD_BUFFER_SIZE = 16 * 1024

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun latestReleaseApiUrl(repo: String = DEFAULT_GITHUB_REPO): String =
        "https://api.github.com/repos/$repo/releases/latest"

    fun latestReleasePageUrl(repo: String = DEFAULT_GITHUB_REPO): String =
        "https://github.com/$repo/releases"

    /**
     * Normalizes version tags like "v1.2.3", "V2.0", "1.0.1+build5" -> "1.2.3", "2.0", "1.0.1".
     */
    fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("+")
            .trim()
    }

    /**
     * Compares two semantic/dotted versions.
     * Returns > 0 if [v1] > [v2], < 0 if [v1] < [v2], 0 if equivalent.
     * Pre-release suffixes (e.g. "1.1-beta") sort lower than final release ("1.1").
     */
    fun compareVersions(v1: String, v2: String): Int {
        val clean1 = normalizeVersion(v1)
        val clean2 = normalizeVersion(v2)
        if (clean1.equals(clean2, ignoreCase = true)) return 0

        val core1 = clean1.substringBefore("-")
        val core2 = clean2.substringBefore("-")
        val pre1 = clean1.substringAfter("-", missingDelimiterValue = "")
        val pre2 = clean2.substringAfter("-", missingDelimiterValue = "")

        val parts1 = core1.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val parts2 = core2.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(parts1.size, parts2.size)

        for (i in 0 until maxLen) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }
            if (p1 != p2) return p1.compareTo(p2)
        }

        // Same numeric core: final release > pre-release
        return when {
            pre1.isEmpty() && pre2.isNotEmpty() -> 1
            pre1.isNotEmpty() && pre2.isEmpty() -> -1
            else -> pre1.compareTo(pre2, ignoreCase = true)
        }
    }

    fun isNewerVersion(currentVersion: String, remoteTag: String): Boolean {
        val normalizedRemote = normalizeVersion(remoteTag)
        if (normalizedRemote.isBlank()) return false
        return compareVersions(normalizedRemote, currentVersion) > 0
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = 1024.0
        val mb = kb * 1024.0
        val idLocale = Locale.forLanguageTag("id-ID")
        return when {
            bytes >= mb -> String.format(idLocale, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(idLocale, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatPublishedDate(rawIso: String): String {
        val trimmed = rawIso.trim()
        if (trimmed.isBlank()) return ""
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = parser.parse(trimmed) ?: return@runCatching trimmed.take(10)
            val formatter = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
            formatter.format(parsed)
        }.getOrDefault(trimmed.take(10))
    }

    /**
     * Parses a GitHub `/releases/latest` JSON payload into [AppReleaseInfo].
     * Returns null when JSON is invalid, draft, or missing tag_name.
     */
    fun parseLatestReleaseJson(
        jsonBody: String,
        fallbackRepo: String = DEFAULT_GITHUB_REPO
    ): AppReleaseInfo? {
        val trimmed = jsonBody.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)
            if (obj.optBoolean("draft", false)) return@runCatching null
            val tagName = obj.optString("tag_name", "").trim()
            if (tagName.isBlank()) return@runCatching null

            val versionName = normalizeVersion(tagName).ifBlank { tagName }
            val title = obj.optString("name", "").trim().ifBlank { "Versi $versionName" }
            val body = obj.optString("body", "").trim()
            val publishedAt = obj.optString("published_at", "").trim()
            val htmlUrl = obj.optString("html_url", "").trim()
                .ifBlank { latestReleasePageUrl(fallbackRepo) }

            var chosenUrl: String? = null
            var chosenName: String? = null
            var chosenSize = 0L
            var chosenScore = -1

            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "").trim()
                    val url = asset.optString("browser_download_url", "").trim()
                    if (!name.lowercase(Locale.ROOT).endsWith(".apk") || url.isBlank()) continue

                    val lower = name.lowercase(Locale.ROOT)
                    // Prefer release APK over debug APK if both exist; otherwise pick any .apk
                    val score = when {
                        "release" in lower && "unsigned" !in lower -> 3
                        "universal" in lower -> 2
                        "unsigned" !in lower -> 1
                        else -> 0
                    }
                    if (score > chosenScore) {
                        chosenScore = score
                        chosenUrl = url
                        chosenName = name
                        chosenSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                    }
                }
            }

            AppReleaseInfo(
                tagName = tagName,
                versionName = versionName,
                title = title,
                releaseNotes = body,
                apkDownloadUrl = chosenUrl,
                apkFileName = chosenName,
                apkSizeBytes = chosenSize,
                publishedAt = publishedAt,
                htmlUrl = htmlUrl
            )
        }.getOrNull()
    }

    fun sanitizeApkFileName(rawName: String?, versionName: String): String {
        val fallback = "Aplikasi-Kramat-Inget-v${versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.apk"
        if (rawName.isNullOrBlank()) return fallback
        val base = rawName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
        return when {
            base.isBlank() -> fallback
            base.lowercase(Locale.ROOT).endsWith(".apk") -> base
            else -> "$base.apk"
        }
    }

    fun getInstalledVersionName(context: Context): String {
        return runCatching {
            @Suppress("DEPRECATION")
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
        }.getOrDefault(BuildConfig.VERSION_NAME)
    }

    fun getUpdatesCacheDir(context: Context): File {
        return File(context.cacheDir, UPDATE_CACHE_SUBDIR).apply { mkdirs() }
    }

    fun clearCachedUpdates(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, UPDATE_CACHE_SUBDIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    suspend fun fetchLatestRelease(
        currentVersion: String,
        repo: String = DEFAULT_GITHUB_REPO
    ): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(latestReleaseApiUrl(repo))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Aplikasi-Kramat-Inget/$currentVersion")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> {
                        val body = response.body?.string().orEmpty()
                        parseLatestReleaseJson(body, repo)
                    }
                    404 -> null // Belum ada rilis yang dipublikasikan di GitHub Releases
                    403, 429 -> error("Batas permintaan GitHub tercapai. Silakan coba lagi nanti.")
                    else -> error("Gagal memeriksa pembaruan (HTTP ${response.code}).")
                }
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long, progress: Float?) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val downloadUrl = release.apkDownloadUrl
            ?: return@withContext Result.failure(
                IllegalStateException("File APK belum tersedia pada rilis ${release.tagName}.")
            )

        val updatesDir = getUpdatesCacheDir(context)
        val fileName = sanitizeApkFileName(release.apkFileName, release.versionName)
        val targetFile = File(updatesDir, fileName)
        val tempFile = File(updatesDir, "$fileName.download")

        try {
            // Remove older cached APK files to keep cache usage lean
            updatesDir.listFiles()?.forEach { existing ->
                if (existing.absolutePath != tempFile.absolutePath) {
                    existing.delete()
                }
            }

            val request = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "Aplikasi-Kramat-Inget/${getInstalledVersionName(context)}")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Gagal mengunduh APK (HTTP ${response.code}).")
                }
                val body = response.body ?: error("Respons unduhan kosong.")
                val totalBytes = when {
                    body.contentLength() > 0L -> body.contentLength()
                    release.apkSizeBytes > 0L -> release.apkSizeBytes
                    else -> -1L
                }

                var downloadedBytes = 0L
                var lastEmitAt = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmitAt >= 120L || (totalBytes > 0L && downloadedBytes >= totalBytes)) {
                                lastEmitAt = now
                                val progress = if (totalBytes > 0L) {
                                    (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    null
                                }
                                onProgress(downloadedBytes, totalBytes, progress)
                            }
                        }
                        output.flush()
                    }
                }

                if (downloadedBytes <= 0L || !tempFile.exists() || tempFile.length() <= 0L) {
                    tempFile.delete()
                    error("File APK hasil unduhan kosong atau rusak.")
                }

                if (totalBytes > 0L && tempFile.length() < totalBytes) {
                    tempFile.delete()
                    error("Unduhan tidak lengkap. Periksa koneksi internet lalu coba lagi.")
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
            }

            Result.success(targetFile)
        } catch (ce: CancellationException) {
            tempFile.delete()
            throw ce
        } catch (t: Throwable) {
            tempFile.delete()
            Result.failure(t)
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context): Result<Unit> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ExternalPickerGuard.markLaunched()
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun installApk(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0L) {
            "File APK tidak ditemukan. Silakan unduh ulang pembaruan."
        }
        ExternalPickerGuard.markLaunched()
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openReleasePageInBrowser(context: Context, url: String = latestReleasePageUrl()): Result<Unit> =
        runCatching {
            ExternalPickerGuard.markLaunched()
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
}

/**
 * Process-scoped state controller so automatic check, background download progress,
 * and install dialogs stay intact across tab switches and configuration changes.
 */
object AppUpdateController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    private val _showDialog = MutableStateFlow(false)
    val showDialog: StateFlow<Boolean> = _showDialog.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var checkJob: Job? = null
    private var downloadJob: Job? = null
    @Volatile
    private var lastKnownCurrentVersion: String = BuildConfig.VERSION_NAME

    fun checkForUpdate(context: Context, isManual: Boolean) {
        val appContext = context.applicationContext
        val prefs = AppPrefsStore.ensureLoaded(appContext)
        val currentState = _state.value

        if (currentState is AppUpdateState.Downloading) {
            if (isManual) _showDialog.value = true
            return
        }
        if (currentState is AppUpdateState.ReadyToInstall && currentState.apkFile.exists()) {
            if (isManual) _showDialog.value = true
            return
        }
        if (checkJob?.isActive == true) {
            return
        }

        if (!isManual) {
            if (!prefs.autoCheckUpdate) return
            val elapsed = System.currentTimeMillis() - prefs.lastUpdateCheckAtMillis
            if (prefs.lastUpdateCheckAtMillis > 0L && elapsed in 0L until AppUpdateManager.AUTO_CHECK_INTERVAL_MILLIS) {
                return
            }
        }

        val currentVersion = AppUpdateManager.getInstalledVersionName(appContext)
        lastKnownCurrentVersion = currentVersion
        _state.value = AppUpdateState.Checking

        checkJob = scope.launch {
            val result = AppUpdateManager.fetchLatestRelease(currentVersion)
            val now = System.currentTimeMillis()

            result.fold(
                onSuccess = { release ->
                    AppPrefsStore.update(appContext) {
                        it.copy(lastUpdateCheckAtMillis = now)
                    }
                    if (release == null) {
                        _state.value = AppUpdateState.UpToDate(
                            currentVersion = currentVersion,
                            latestVersion = currentVersion
                        )
                        if (isManual) {
                            _toastEvents.tryEmit("Belum ada rilis di GitHub Releases. Versi saat ini: v$currentVersion")
                        }
                    } else if (AppUpdateManager.isNewerVersion(currentVersion, release.tagName)) {
                        _state.value = AppUpdateState.UpdateAvailable(
                            currentVersion = currentVersion,
                            release = release
                        )
                        val skippedVersion = AppPrefsStore.ensureLoaded(appContext).skippedUpdateVersion
                        val shouldPop = isManual || !skippedVersion.equals(release.versionName, ignoreCase = true)
                        if (shouldPop) {
                            _showDialog.value = true
                        }
                    } else {
                        _state.value = AppUpdateState.UpToDate(
                            currentVersion = currentVersion,
                            latestVersion = release.versionName
                        )
                        if (isManual) {
                            _toastEvents.tryEmit("Aplikasi sudah versi terbaru (v$currentVersion).")
                        }
                    }
                },
                onFailure = { err ->
                    val message = err.message?.takeIf { it.isNotBlank() }
                        ?: "Tidak dapat terhubung ke GitHub Releases."
                    _state.value = AppUpdateState.Error(message = message)
                    if (isManual) {
                        _toastEvents.tryEmit(message)
                    }
                }
            )
        }
    }

    fun startDownload(context: Context, release: AppReleaseInfo) {
        val appContext = context.applicationContext
        if (downloadJob?.isActive == true) return
        if (release.apkDownloadUrl.isNullOrBlank()) {
            _state.value = AppUpdateState.Error(
                message = "Rilis ${release.tagName} belum menyertakan file APK. Buka halaman GitHub Releases untuk informasi lebih lanjut.",
                retryable = false
            )
            _showDialog.value = true
            return
        }

        _showDialog.value = true
        _state.value = AppUpdateState.Downloading(
            release = release,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes.takeIf { it > 0L } ?: -1L,
            progress = 0f
        )

        downloadJob = scope.launch {
            val result = AppUpdateManager.downloadApk(appContext, release) { downloaded, total, progress ->
                _state.value = AppUpdateState.Downloading(
                    release = release,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    progress = progress
                )
            }
            result.fold(
                onSuccess = { apkFile ->
                    _state.value = AppUpdateState.ReadyToInstall(release = release, apkFile = apkFile)
                    _showDialog.value = true
                    if (AppUpdateManager.canInstallPackages(appContext)) {
                        val installRes = AppUpdateManager.installApk(appContext, apkFile)
                        if (installRes.isFailure) {
                            _toastEvents.tryEmit("File APK siap dipasang. Ketuk 'Pasang Sekarang'.")
                        }
                    } else {
                        _toastEvents.tryEmit("Izinkan instalasi aplikasi untuk menyelesaikan update.")
                    }
                },
                onFailure = { err ->
                    val msg = err.message?.takeIf { it.isNotBlank() } ?: "Gagal mengunduh file APK."
                    _state.value = AppUpdateState.Error(message = msg)
                    _showDialog.value = true
                }
            )
        }
    }

    fun cancelDownload() {
        val current = _state.value
        downloadJob?.cancel()
        downloadJob = null
        if (current is AppUpdateState.Downloading) {
            _state.value = AppUpdateState.UpdateAvailable(
                currentVersion = lastKnownCurrentVersion,
                release = current.release
            )
        }
    }

    fun clearDownloadedAndReset(context: Context) {
        AppUpdateManager.clearCachedUpdates(context)
        val current = _state.value
        if (current is AppUpdateState.ReadyToInstall) {
            _state.value = AppUpdateState.UpdateAvailable(
                currentVersion = AppUpdateManager.getInstalledVersionName(context),
                release = current.release
            )
        }
        _showDialog.value = false
    }

    fun openDialog() {
        _showDialog.value = true
    }

    fun dismissDialog() {
        _showDialog.value = false
    }

    fun skipVersion(context: Context, versionName: String) {
        AppPrefsStore.update(context) {
            it.copy(skippedUpdateVersion = AppUpdateManager.normalizeVersion(versionName))
        }
        _showDialog.value = false
    }

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        AppPrefsStore.update(context) {
            it.copy(autoCheckUpdate = enabled)
        }
    }
}
