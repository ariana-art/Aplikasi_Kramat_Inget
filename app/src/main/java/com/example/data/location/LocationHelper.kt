package com.example.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Pembaca lokasi perangkat tanpa dependensi tambahan.
 * Dipakai untuk mengisi koordinat & alamat otomatis pada watermark report.
 */
object LocationHelper {

    fun hasPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun locationManager(context: Context): LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    /** Lokasi terakhir yang diketahui, kalau ada. */
    fun lastKnown(context: Context): Location? {
        if (!hasPermission(context)) return null
        val manager = locationManager(context) ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        return runCatching {
            providers
                .mapNotNull { provider ->
                    if (manager.isProviderEnabled(provider)) {
                        manager.getLastKnownLocation(provider)
                    } else {
                        null
                    }
                }
                .maxByOrNull { it.time }
        }.getOrNull()
    }

    /**
     * Minta satu pembacaan lokasi terbaru. Mengembalikan null jika izin tidak ada
     * atau provider lokasi mati.
     */
    suspend fun currentLocation(context: Context, timeoutMillis: Long = 12_000L): Location? {
        if (!hasPermission(context)) return null
        val manager = locationManager(context) ?: return null
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return lastKnown(context)
        }

        val fresh = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            suspendCancellableCoroutine { continuation ->
                val cancellationSignal = android.os.CancellationSignal()
                continuation.invokeOnCancellation { cancellationSignal.cancel() }
                runCatching {
                    manager.getCurrentLocation(
                        provider,
                        cancellationSignal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->
                        if (continuation.isActive) continuation.resume(location)
                    }
                }.onFailure {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        } else {
            suspendCancellableCoroutine { continuation ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (continuation.isActive) continuation.resume(location)
                    }

                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }
                runCatching {
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                }.onFailure {
                    if (continuation.isActive) continuation.resume(null)
                }
                continuation.invokeOnCancellation {
                    runCatching { manager.removeUpdates(listener) }
                }
            }
        }

        return fresh ?: lastKnown(context)
    }

    /** Ubah koordinat menjadi alamat yang mudah dibaca (best effort). */
    suspend fun reverseGeocode(context: Context, latitude: Double, longitude: Double): String =
        withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale("id", "ID"))
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocation(latitude, longitude, 1)
                val address = results?.firstOrNull() ?: return@runCatching ""
                val parts = listOfNotNull(
                    address.thoroughfare?.takeIf { it.isNotBlank() },
                    address.subLocality?.takeIf { it.isNotBlank() },
                    address.locality?.takeIf { it.isNotBlank() },
                    address.subAdminArea?.takeIf { it.isNotBlank() },
                    address.adminArea?.takeIf { it.isNotBlank() }
                ).distinct()
                if (parts.isEmpty()) {
                    address.getAddressLine(0).orEmpty()
                } else {
                    parts.joinToString(", ")
                }
            }.getOrDefault("")
        }
}
