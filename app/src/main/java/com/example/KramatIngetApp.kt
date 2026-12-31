package com.example

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.notifications.BackgroundSyncWorker
import com.example.notifications.FcmTopicManager
import com.example.notifications.ReminderScheduler
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Ensures FirebaseApp and notification channels are initialized at process startup
 * before any Activity, FCM Service, or BroadcastReceiver executes.
 * Also configures a cross-device compatible Coil [ImageLoader] for Drive & local photos.
 */
class KramatIngetApp : Application(), ImageLoaderFactory {

    // Terakhir kali pemicu sinkronisasi dari perubahan jaringan dijalankan,
    // agar callback yang beruntun tidak mengantre pekerjaan berkali-kali.
    @Volatile
    private var lastNetworkSyncTriggerAtMillis = 0L

    override fun onCreate() {
        super.onCreate()
        FcmTopicManager.ensureFirebaseInitialized(this)
        ReminderScheduler.ensureNotificationChannels(this)
        registerNetworkSyncTrigger()
    }

    /**
     * Semi-online: begitu jaringan dengan internet yang benar-benar terhubung
     * (tervalidasi sistem) muncul — misalnya petugas berpindah ke area sinyal
     * lebih baik — antrean data langsung disinkronkan tanpa menunggu jadwal
     * berkala dan tanpa tombol manual. Saat aplikasi tertutup, constraint
     * jaringan WorkManager yang mengambil alih peran ini.
     */
    private fun registerNetworkSyncTrigger() {
        val connectivityManager =
            getSystemService(ConnectivityManager::class.java) ?: return
        // NET_CAPABILITY_VALIDATED tidak boleh diminta di NetworkRequest,
        // jadi validasi internet dicek manual di callback.
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        val capabilities =
                            connectivityManager.getNetworkCapabilities(network)
                        if (capabilities?.hasCapability(
                                NetworkCapabilities.NET_CAPABILITY_VALIDATED
                            ) == true
                        ) {
                            triggerSyncFromNetwork()
                        }
                    }

                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities
                    ) {
                        if (networkCapabilities.hasCapability(
                                NetworkCapabilities.NET_CAPABILITY_VALIDATED
                            )
                        ) {
                            triggerSyncFromNetwork()
                        }
                    }
                }
            )
        }
    }

    private fun triggerSyncFromNetwork() {
        val now = System.currentTimeMillis()
        if (now - lastNetworkSyncTriggerAtMillis < NETWORK_SYNC_DEBOUNCE_MILLIS) return
        lastNetworkSyncTriggerAtMillis = now
        BackgroundSyncWorker.enqueueImmediateSync(this)
        BackgroundSyncWorker.schedulePeriodicSync(this)
    }

    companion object {
        private const val NETWORK_SYNC_DEBOUNCE_MILLIS = 30_000L
    }

    override fun newImageLoader(): ImageLoader {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 (KHTML, like Gecko) Mobile Safari/537.36"
                    )
                    .build()
                chain.proceed(request)
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .allowHardware(false)
            .crossfade(true)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024)
                    .build()
            }
            .build()
    }
}
