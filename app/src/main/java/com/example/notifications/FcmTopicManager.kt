package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.data.model.AccountRole
import com.example.data.model.LocalAccount
import com.example.data.prefs.AppPrefsStore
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
        val appCtx = context.applicationContext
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
            runCatching { messaging.subscribeToTopic(nextPersonal) }
        }

        runCatching { messaging.subscribeToTopic(TOPIC_TEAM) }
        if (isAdmin) {
            runCatching { messaging.subscribeToTopic(TOPIC_ADMIN) }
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
        val appCtx = context.applicationContext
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
