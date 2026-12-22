package com.example.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NotificationDisplayStyle(val label: String, val shortLabel: String, val description: String) {
    SHORT(
        label = "Notifikasi Singkat",
        shortLabel = "Singkat",
        description = "Banner ringkas 1 baris tanpa tombol berlebih."
    ),
    DETAILED(
        label = "Notifikasi Lengkap",
        shortLabel = "Lengkap",
        description = "Teks lengkap dengan tombol cepat Selesai & Tunda."
    ),
    FULL_SCREEN(
        label = "Notifikasi Full Layar",
        shortLabel = "Full Layar",
        description = "Tampilan alarm layar penuh lengkap dengan suara & getar."
    );

    companion object {
        fun fromRaw(raw: String?): NotificationDisplayStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DETAILED
    }
}

enum class NotificationSoundMode(val label: String, val description: String) {
    DEFAULT("Bawaan", "Suara notifikasi standar HP"),
    ALARM("Alarm", "Suara alarm keras & jelas"),
    RINGTONE("Nada Dering", "Nada dering telepon HP"),
    CUSTOM("Pilih di HP", "Gunakan nada pilihan sendiri"),
    SILENT("Hening", "Tanpa suara (getar/visual saja)");

    companion object {
        fun fromRaw(raw: String?): NotificationSoundMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEFAULT
    }
}

data class NotificationPrefs(
    val displayStyle: NotificationDisplayStyle = NotificationDisplayStyle.DETAILED,
    val soundMode: NotificationSoundMode = NotificationSoundMode.DEFAULT,
    val customSoundUri: String = "",
    val customSoundName: String = "",
    val vibrateEnabled: Boolean = true,
    val headsUpEnabled: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val snoozeMinutes: Int = 10,
    val loopSoundInFullScreen: Boolean = true,
    val fullScreenDurationSeconds: Int = 30,
    val autoCloseFullScreen: Boolean = true
)

object NotificationPrefsStore {
    private const val PREF_NAME = "kramat_inget_notif_prefs"
    private const val KEY_DISPLAY_STYLE = "display_style"
    private const val KEY_SOUND_MODE = "sound_mode"
    private const val KEY_CUSTOM_SOUND_URI = "custom_sound_uri"
    private const val KEY_CUSTOM_SOUND_NAME = "custom_sound_name"
    private const val KEY_VIBRATE = "vibrate_enabled"
    private const val KEY_HEADS_UP = "heads_up_enabled"
    private const val KEY_LOCK_SCREEN = "show_on_lock_screen"
    private const val KEY_SNOOZE_MIN = "snooze_minutes"
    private const val KEY_LOOP_FULLSCREEN = "loop_sound_fullscreen"
    private const val KEY_FULLSCREEN_DURATION_SEC = "fullscreen_duration_sec"
    private const val KEY_AUTO_CLOSE_FULLSCREEN = "auto_close_fullscreen"

    val FULL_SCREEN_DURATION_OPTIONS = listOf(15, 30, 45, 60, 90, 120)

    private val _state = MutableStateFlow(NotificationPrefs())
    val state: StateFlow<NotificationPrefs> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    private var previewRingtone: Ringtone? = null

    fun ensureLoaded(context: Context): NotificationPrefs {
        if (!loaded) {
            val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val prefs = NotificationPrefs(
                displayStyle = NotificationDisplayStyle.fromRaw(sp.getString(KEY_DISPLAY_STYLE, null)),
                soundMode = NotificationSoundMode.fromRaw(sp.getString(KEY_SOUND_MODE, null)),
                customSoundUri = sp.getString(KEY_CUSTOM_SOUND_URI, "").orEmpty(),
                customSoundName = sp.getString(KEY_CUSTOM_SOUND_NAME, "").orEmpty(),
                vibrateEnabled = sp.getBoolean(KEY_VIBRATE, true),
                headsUpEnabled = sp.getBoolean(KEY_HEADS_UP, true),
                showOnLockScreen = sp.getBoolean(KEY_LOCK_SCREEN, true),
                snoozeMinutes = sp.getInt(KEY_SNOOZE_MIN, 10).coerceIn(1, 120),
                loopSoundInFullScreen = sp.getBoolean(KEY_LOOP_FULLSCREEN, true),
                fullScreenDurationSeconds = sp.getInt(KEY_FULLSCREEN_DURATION_SEC, 30).coerceIn(5, 300),
                autoCloseFullScreen = sp.getBoolean(KEY_AUTO_CLOSE_FULLSCREEN, true)
            )
            _state.value = prefs
            loaded = true
        }
        return _state.value
    }

    fun update(context: Context, transform: (NotificationPrefs) -> NotificationPrefs): NotificationPrefs {
        val updated = transform(ensureLoaded(context))
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putString(KEY_DISPLAY_STYLE, updated.displayStyle.name)
            .putString(KEY_SOUND_MODE, updated.soundMode.name)
            .putString(KEY_CUSTOM_SOUND_URI, updated.customSoundUri)
            .putString(KEY_CUSTOM_SOUND_NAME, updated.customSoundName)
            .putBoolean(KEY_VIBRATE, updated.vibrateEnabled)
            .putBoolean(KEY_HEADS_UP, updated.headsUpEnabled)
            .putBoolean(KEY_LOCK_SCREEN, updated.showOnLockScreen)
            .putInt(KEY_SNOOZE_MIN, updated.snoozeMinutes)
            .putBoolean(KEY_LOOP_FULLSCREEN, updated.loopSoundInFullScreen)
            .putInt(KEY_FULLSCREEN_DURATION_SEC, updated.fullScreenDurationSeconds.coerceIn(5, 300))
            .putBoolean(KEY_AUTO_CLOSE_FULLSCREEN, updated.autoCloseFullScreen)
            .apply()
        _state.value = updated
        ReminderScheduler.ensureNotificationChannels(context)
        return updated
    }

    fun resolveSoundUri(context: Context, prefs: NotificationPrefs): Uri? {
        return when (prefs.soundMode) {
            NotificationSoundMode.SILENT -> null
            NotificationSoundMode.DEFAULT ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            NotificationSoundMode.ALARM ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            NotificationSoundMode.RINGTONE ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            NotificationSoundMode.CUSTOM -> {
                val raw = prefs.customSoundUri.trim()
                if (raw.isNotEmpty()) Uri.parse(raw)
                else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
        }
    }

    fun resolveRingtoneTitle(context: Context, uri: Uri?): String {
        if (uri == null) return "Hening"
        return runCatching {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context).orEmpty()
        }.getOrDefault("").ifBlank { "Nada Pilihan" }
    }

    fun playPreview(context: Context, prefs: NotificationPrefs): Boolean {
        stopPreview()
        val uri = resolveSoundUri(context, prefs) ?: return false
        return runCatching {
            val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri) ?: return false
            previewRingtone = ringtone
            ringtone.play()
            true
        }.getOrDefault(false)
    }

    fun stopPreview() {
        runCatching { previewRingtone?.stop() }
        previewRingtone = null
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.canUseFullScreenIntent()
        } else {
            true
        }
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
