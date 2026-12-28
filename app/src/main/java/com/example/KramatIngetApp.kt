package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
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
    override fun onCreate() {
        super.onCreate()
        FcmTopicManager.ensureFirebaseInitialized(this)
        ReminderScheduler.ensureNotificationChannels(this)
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
