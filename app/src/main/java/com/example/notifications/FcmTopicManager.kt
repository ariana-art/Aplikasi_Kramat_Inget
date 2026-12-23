package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.data.model.AccountRole
import com.example.data.model.LocalAccount
import com.example.data.prefs.AppPrefsStore
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import java.util.Locale

/**
 * Manages per-account Firebase Cloud Messaging (FCM) topic subscriptions and token tracking:
 * - Admin subscribes to: admin_kramat, tim_kramat, and petugas_<slug>
 * - Akun Umum subscribes to: tim_kramat and petugas_<slug> (unsubscribes from admin_kramat)
 * - On sign out / account switch: unsubscribes from admin_kramat and previous petugas topic
 */
object FcmTopicManager {
    private const val TAG = "FcmTopicManager"
    const val TOPIC_ADMIN = "admin_kramat"
    const val TOPIC_TEAM = "tim_kramat"
    private const val PREF_NAME = "kramat_inget_fcm_topics"
    private const val KEY_LAST_PERSONAL_TOPIC = "last_personal_topic"

    private fun readStringResource(context: Context, name: String): String {
        val res = context.resources
        val idByPkg = res.getIdentifier(name, "string", context.packageName)
        if (idByPkg != 0) {
            return runCatching { res.getString(idByPkg).trim() }.getOrDefault("")
        }
        val idByNamespace = res.getIdentifier(name, "string", "com.example")
        if (idByNamespace != 0) {
            return runCatching { res.getString(idByNamespace).trim() }.getOrDefault("")
        }
        return ""
    }

    /**
     * Ensures the default [FirebaseApp] is initialized in the current process even when
     * `FirebaseInitProvider` did not run automatically (e.g., some OEM ROMs or secondary starts).
     */
    fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
        val appCtx = context.applicationContext ?: context
        runCatching { FirebaseApp.getApps(appCtx) }
            .getOrNull()
            ?.firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
            ?.let { return it }

        val autoInit = runCatching { FirebaseApp.initializeApp(appCtx) }
            .onFailure { Log.w(TAG, "FirebaseApp.initializeApp(context) failed", it) }
            .getOrNull()
        if (autoInit != null) return autoInit

        val fromRes = runCatching { FirebaseOptions.fromResource(appCtx) }.getOrNull()
        if (fromRes != null) {
            val initFromRes = runCatching { FirebaseApp.initializeApp(appCtx, fromRes) }
                .onFailure { Log.w(TAG, "FirebaseApp.initializeApp(fromResource) failed", it) }
                .getOrNull()
            if (initFromRes != null) return initFromRes
        }

        val appId = readStringResource(appCtx, "google_app_id")
        val apiKey = readStringResource(appCtx, "google_api_key")
        val projectId = readStringResource(appCtx, "project_id")
        val senderId = readStringResource(appCtx, "gcm_defaultSenderId")
        val bucket = readStringResource(appCtx, "google_storage_bucket")
        if (appId.isNotBlank() && apiKey.isNotBlank() && projectId.isNotBlank()) {
            val builder = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
            if (senderId.isNotBlank()) builder.setGcmSenderId(senderId)
            if (bucket.isNotBlank()) builder.setStorageBucket(bucket)
            return runCatching { FirebaseApp.initializeApp(appCtx, builder.build()) }
                .onFailure { Log.w(TAG, "FirebaseApp.initializeApp(builder) failed", it) }
                .getOrNull()
        }

        Log.w(TAG, "Firebase resources missing: google_app_id=${appId.isNotBlank()}, api_key=${apiKey.isNotBlank()}, project_id=${projectId.isNotBlank()}")
        return null
    }

    fun sanitizeTopicSuffix(raw: String): String {
        val clean = raw.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\-_.~%]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
        return clean.take(60)
    }

    fun buildPersonalTopic(displayName: String): String {
        val suffix = sanitizeTopicSuffix(displayName)
        return if (suffix.isBlank()) "" else "petugas_$suffix"
    }

    fun syncForAccount(context: Context, account: LocalAccount) {
        val appCtx = context.applicationContext ?: context
        val firebaseApp = ensureFirebaseInitialized(appCtx)
        if (firebaseApp == null) {
            val hasGoogleAppId = readStringResource(appCtx, "google_app_id").isNotBlank()
            val message = if (!hasGoogleAppId) {
                "FCM belum siap: konfigurasi Firebase (google-services.json) tidak terbaca di APK ini. Instal ulang APK versi terbaru."
            } else {
                "FCM belum siap: FirebaseApp gagal diinisialisasi di HP ini. Tutup lalu buka ulang aplikasi dan tekan Daftar Ulang."
            }
            AppPrefsStore.update(appCtx) {
                it.copy(fcmStatusText = message)
            }
            return
        }

        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrElse { err ->
            Log.w(TAG, "FCM unavailable", err)
            AppPrefsStore.update(appCtx) {
                it.copy(fcmStatusText = "FCM belum siap: ${err.localizedMessage ?: "cek google-services.json"}")
            }
            return
        }

        val sp = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val prevPersonal = sp.getString(KEY_LAST_PERSONAL_TOPIC, "").orEmpty()
        val nextPersonal = buildPersonalTopic(account.displayName)
        val isAdmin = account.role == AccountRole.ADMIN

        val activeTopics = mutableListOf(TOPIC_TEAM)
        if (isAdmin) activeTopics.add(TOPIC_ADMIN)
        if (nextPersonal.isNotBlank()) activeTopics.add(nextPersonal)

        if (prevPersonal.isNotBlank() && prevPersonal != nextPersonal) {
            runCatching { messaging.unsubscribeFromTopic(prevPersonal) }
        }
        if (nextPersonal.isNotBlank()) {
            sp.edit().putString(KEY_LAST_PERSONAL_TOPIC, nextPersonal).apply()
            runCatching {
                messaging.subscribeToTopic(nextPersonal).addOnFailureListener {
                    Log.w(TAG, "Failed to subscribe $nextPersonal", it)
                }
            }
        }

        runCatching {
            messaging.subscribeToTopic(TOPIC_TEAM).addOnFailureListener {
                Log.w(TAG, "Failed to subscribe $TOPIC_TEAM", it)
            }
        }
        if (isAdmin) {
            runCatching {
                messaging.subscribeToTopic(TOPIC_ADMIN).addOnFailureListener {
                    Log.w(TAG, "Failed to subscribe $TOPIC_ADMIN", it)
                }
            }
        } else {
            runCatching { messaging.unsubscribeFromTopic(TOPIC_ADMIN) }
        }

        messaging.token
            .addOnSuccessListener { token ->
                AppPrefsStore.update(appCtx) {
                    it.copy(
                        fcmToken = token.orEmpty(),
                        fcmStatusText = "FCM Aktif & Terdaftar",
                        fcmTopicsText = activeTopics.joinToString(", ")
                    )
                }
            }
            .addOnFailureListener { err ->
                Log.w(TAG, "Failed to fetch FCM token", err)
                AppPrefsStore.update(appCtx) {
                    it.copy(
                        fcmStatusText = "Gagal daftar FCM: ${err.localizedMessage ?: "cek koneksi / Play Services"}",
                        fcmTopicsText = activeTopics.joinToString(", ")
                    )
                }
            }
    }

    fun clearOnSignOut(context: Context) {
        val appCtx = context.applicationContext ?: context
        if (ensureFirebaseInitialized(appCtx) == null) return
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull() ?: return
        val sp = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val prevPersonal = sp.getString(KEY_LAST_PERSONAL_TOPIC, "").orEmpty()
        runCatching { messaging.unsubscribeFromTopic(TOPIC_ADMIN) }
        runCatching { messaging.unsubscribeFromTopic(TOPIC_TEAM) }
        if (prevPersonal.isNotBlank()) {
            runCatching { messaging.unsubscribeFromTopic(prevPersonal) }
            sp.edit().remove(KEY_LAST_PERSONAL_TOPIC).apply()
        }
        AppPrefsStore.update(appCtx) {
            it.copy(fcmTopicsText = "")
        }
    }
}
