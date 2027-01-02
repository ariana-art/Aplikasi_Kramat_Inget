package com.example.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemePalette(
    val displayName: String,
    val subtitle: String,
    val seedHex: Long,
    val gradientStartHex: Long,
    val gradientMidHex: Long,
    val gradientEndHex: Long,
    /** Mode yang disarankan saat palet dipilih (null = ikut setelan pengguna). */
    val preferredMode: ThemeMode? = null
) {
    MINT_TEAL(
        displayName = "Hijau Kramat",
        subtitle = "Rekomendasi utama, hijau tua dan emas",
        seedHex = 0xFF14532D,
        gradientStartHex = 0xFF0B7A5A,
        gradientMidHex = 0xFF0E9F6E,
        gradientEndHex = 0xFF34D399
    ),
    OCEAN_BLUE(
        displayName = "Biru Samudra",
        subtitle = "Biru dalam yang tenang",
        seedHex = 0xFF1D4E6B,
        gradientStartHex = 0xFF0369A1,
        gradientMidHex = 0xFF0284C7,
        gradientEndHex = 0xFF06B6D4
    ),
    ROYAL_INDIGO(
        displayName = "Ungu Anggur",
        subtitle = "Ungu tua yang teduh",
        seedHex = 0xFF553C7B,
        gradientStartHex = 0xFF3730A3,
        gradientMidHex = 0xFF4F46E5,
        gradientEndHex = 0xFF7C3AED
    ),
    SUNSET_CORAL(
        displayName = "Oranye Bakar",
        subtitle = "Oranye tua yang hangat",
        seedHex = 0xFF9A4A12,
        gradientStartHex = 0xFFC2410C,
        gradientMidHex = 0xFFEA580C,
        gradientEndHex = 0xFFF59E0B
    ),
    BERRY_ROSE(
        displayName = "Merah Bata",
        subtitle = "Merah tanah yang tegas",
        seedHex = 0xFF9B2C2C,
        gradientStartHex = 0xFFBE123C,
        gradientMidHex = 0xFFE11D48,
        gradientEndHex = 0xFFDB2777
    ),
    FOREST_LIME(
        displayName = "Abu Grafit",
        subtitle = "Netral, fokus ke isi",
        seedHex = 0xFF3F4A4A,
        gradientStartHex = 0xFF15803D,
        gradientMidHex = 0xFF16A34A,
        gradientEndHex = 0xFF0D9488
    ),
    MOCHA_CREAM(
        displayName = "Coklat Tanah",
        subtitle = "Coklat hangat yang membumi",
        seedHex = 0xFF7C4A2D,
        gradientStartHex = 0xFFC0502A,
        gradientMidHex = 0xFFA47864,
        gradientEndHex = 0xFFE0B9A0,
    ),
    DIGITAL_LAVENDER(
        displayName = "Ungu Anggur",
        subtitle = "Ungu tua yang teduh",
        seedHex = 0xFF553C7B,
        gradientStartHex = 0xFF7B5CFF,
        gradientMidHex = 0xFFFF7EB3,
        gradientEndHex = 0xFFC9BDFF,
    ),
    ACID_LIME(
        displayName = "Hijau Kramat",
        subtitle = "Rekomendasi utama, hijau tua dan emas",
        seedHex = 0xFF14532D,
        gradientStartHex = 0xFFC8FF4D,
        gradientMidHex = 0xFF2DE2C4,
        gradientEndHex = 0xFF1C2420,
    ),
    MOLTEN_AMBER(
        displayName = "Coklat Tanah",
        subtitle = "Coklat hangat yang membumi",
        seedHex = 0xFF7C4A2D,
        gradientStartHex = 0xFFFFB23F,
        gradientMidHex = 0xFFFF5A36,
        gradientEndHex = 0xFF7A3A12,
    ),
    VELVET_ORCHID(
        displayName = "Ungu Anggur",
        subtitle = "Ungu tua yang teduh",
        seedHex = 0xFF553C7B,
        gradientStartHex = 0xFF9D4EFF,
        gradientMidHex = 0xFFE07FC0,
        gradientEndHex = 0xFF3A1E63,
    ),
    CUSTOM(
        displayName = "Warna Sendiri",
        subtitle = "Pilih warna, kontras dijaga otomatis",
        seedHex = 0xFF14532D,
        gradientStartHex = 0xFF14532D,
        gradientMidHex = 0xFF14532D,
        gradientEndHex = 0xFF14532D
    );

    companion object {
        /** Palet rekomendasi yang ditampilkan ke pengguna, sudah terkurasi. */
        val recommended: List<AppThemePalette> = listOf(
            MINT_TEAL, OCEAN_BLUE, MOCHA_CREAM, BERRY_ROSE, ROYAL_INDIGO, FOREST_LIME
        )

        fun fromRaw(raw: String?): AppThemePalette =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MINT_TEAL
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("Otomatis"),
    LIGHT("Terang"),
    DARK("Gelap");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

/** Gaya permukaan aplikasi: Full Glass (kaca transparan) atau Klasik 3D. */
enum class AppThemeStyle(
    val label: String,
    val subtitle: String
) {
    FULL_GLASS("Solid", "Permukaan solid Hijau Kramat"),
    CLASSIC_3D("Solid", "Permukaan solid Hijau Kramat");

    companion object {
        fun fromRaw(raw: String?): AppThemeStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FULL_GLASS
    }
}

enum class AppFontOption(
    val label: String,
    val subtitle: String
) {
    PLUS_JAKARTA("Plus Jakarta", "Modern & nyaman dibaca"),
    OUTFIT("Outfit", "Bulat & ramah"),
    MONO("JetBrains Mono", "Monospace, rapi untuk angka"),
    SYSTEM_SANS("Sistem Sans", "Font bawaan HP"),
    SYSTEM_SERIF("Sistem Serif", "Klasik & tegas");

    companion object {
        fun fromRaw(raw: String?): AppFontOption =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLUS_JAKARTA
    }
}

/** Gaya widget layar utama, dipilih petugas di menu Akun. */
enum class WidgetStyle(
    val label: String,
    val subtitle: String
) {
    HIJAU_KRAMAT("Hijau Kramat", "Hijau tua solid, terbaca di wallpaper gelap"),
    KERTAS_TERANG("Kertas Terang", "Krem seperti buku kas, enak di wallpaper terang");

    companion object {
        fun fromRaw(raw: String?): WidgetStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HIJAU_KRAMAT
    }
}

/** Gaya latar kartu sapaan Beranda, disetel Admin agar semua akun seragam. */
enum class HomeCardStyle(
    val label: String,
    val startHex: Long,
    val midHex: Long,
    val endHex: Long
) {
    AUTO("Ikut Tema", 0L, 0L, 0L),
    EMERALD("Emerald", 0xFF0B7A5A, 0xFF0E9F6E, 0xFF34D399),
    OCEAN("Ocean", 0xFF075985, 0xFF0284C7, 0xFF22D3EE),
    SUNSET("Sunset", 0xFF9A3412, 0xFFEA580C, 0xFFF59E0B),
    MIDNIGHT("Midnight", 0xFF111827, 0xFF1F2937, 0xFF374151),
    MOCHA("Mocha", 0xFF4A2A1B, 0xFF8A5A3C, 0xFFC0502A),
    LAVENDER("Lavender", 0xFF4A32B8, 0xFF7B5CFF, 0xFFFF7EB3),
    LIME("Acid Lime", 0xFF131A16, 0xFF3F5F17, 0xFF8FD42C),
    AMBER("Molten", 0xFF4A1B12, 0xFFB45309, 0xFFFFB23F),
    ORCHID("Orchid", 0xFF2E1065, 0xFF7E22CE, 0xFFE07FC0),
    ROSE("Rose", 0xFF7F1D3A, 0xFFE11D48, 0xFFFB7185),
    SLATE("Slate", 0xFF0F172A, 0xFF334155, 0xFF64748B);

    companion object {
        fun fromRaw(raw: String?): HomeCardStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Ukuran foto yang disimpan aplikasi. Foto kamera HP bisa 5-10 MB, jadi
 * ukurannya diperkecil dulu agar hemat ruang dan cepat dikirim.
 */
enum class PhotoSizePreset(
    val label: String,
    val subtitle: String,
    val maxSide: Int,
    val jpegQuality: Int
) {
    KECIL("Kecil", "Sekitar 0,3 MB • hemat ruang", 900, 72),
    SEDANG("Sedang", "Sekitar 0,6 MB • seimbang", 1280, 80),
    BESAR("Besar", "Sekitar 1,2 MB • detail tinggi", 1600, 88),
    MAKSIMAL("Maksimal", "Sekitar 2 MB • kualitas terbaik", 2400, 92);

    /** Perkiraan ukuran file untuk ditampilkan di pilihan setelan. */
    val sizeLabel: String
        get() = subtitle.substringBefore('•').trim()

    companion object {
        fun fromRaw(raw: String?): PhotoSizePreset =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SEDANG
    }
}

/** Rasio foto hasil akhir; PENUH = tanpa potong. */
enum class PhotoAspectRatio(val label: String, val ratio: Float) {
    PENUH("Penuh", 0f),
    R34("3:4", 3f / 4f),
    R43("4:3", 4f / 3f),
    R11("1:1", 1f),
    R169("16:9", 16f / 9f);

    companion object {
        fun fromRaw(raw: String?): PhotoAspectRatio =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: R34
    }
}

enum class WhatsAppAppOption(val label: String, val packageName: String?) {    AUTO("Otomatis", null),
    WHATSAPP("WhatsApp", "com.whatsapp"),
    WHATSAPP_BUSINESS("WA Business", "com.whatsapp.w4b");

    companion object {
        fun fromRaw(raw: String?): WhatsAppAppOption =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

object WhatsAppTemplateDefaults {
    const val DEFAULT_TEMPLATE =
        "Halo {nama}, kami dari tim {petugas} (Aplikasi Kramat Inget) mengingatkan jadwal {keperluan} " +
            "({rembug}{desa_info}) pada {tanggal} pukul {jam}{nominal_info}. {catatan_info}Terima kasih."

    val PLACEHOLDERS = listOf(
        "{nama}" to "Nama Anggota",
        "{keperluan}" to "Tagihan / Kunjungan",
        "{rembug}" to "Nama Rembug",
        "{desa}" to "Nama Desa",
        "{tanggal}" to "Tanggal Jadwal",
        "{jam}" to "Jam Jadwal",
        "{nominal}" to "Nominal Rp",
        "{catatan}" to "Catatan",
        "{status}" to "Status",
        "{petugas}" to "Nama Petugas"
    )
}

/** Nama kop bawaan hasil cetak rekap, dipakai bila petugas belum menggantinya. */
const val DEFAULT_PRINT_HEADER_NAME = "Koperasi Kramat Inget"

data class AppPrefs(
    val themePalette: AppThemePalette = AppThemePalette.MINT_TEAL,
    /** Warna pilihan sendiri (ARGB) untuk palet CUSTOM. */
    val customThemeColorHex: Long = 0xFF14532D,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeStyle: AppThemeStyle = AppThemeStyle.CLASSIC_3D,
    val fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA,
    val homeCardStyle: HomeCardStyle = HomeCardStyle.AUTO,
    val waTemplate: String = WhatsAppTemplateDefaults.DEFAULT_TEMPLATE,
    val waCountryCode: String = "62",
    val waAppOption: WhatsAppAppOption = WhatsAppAppOption.AUTO,
    val waTeamName: String = "Kramat Inget",
    val waTestPhone: String = "",
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val appLockPinSalt: String = "",
    val bgSyncIntervalMinutes: Long = 15L,
    val lastBgSyncAtMillis: Long = 0L,
    val lastBgSyncSummary: String = "",
    val fcmToken: String = "",
    val fcmStatusText: String = "Menunggu registrasi...",
    val fcmTopicsText: String = "",
    val onboardingCompleted: Boolean = false,
    val autoCheckUpdate: Boolean = true,
    val lastUpdateCheckAtMillis: Long = 0L,
    val skippedUpdateVersion: String = "",
    val adminBroadcastEnabled: Boolean = false,
    val adminBroadcastMessage: String = "",
    val adminBroadcastIntervalHours: Long = 3L,
    val adminBroadcastLastSentAtMillis: Long = 0L,
    val broadcastHaditsEnabled: Boolean = false,
    val broadcastAdzanEnabled: Boolean = false,
    val broadcastSahurEnabled: Boolean = false,
    val broadcastJatuhTempoEnabled: Boolean = false,
    /** Jam kirim harian tiap pesan otomatis, menit sejak tengah malam waktu HP. */
    val broadcastHaditsTimeMinutes: Int = 5 * 60 + 30,
    val broadcastAdzanTimeMinutes: Int = 11 * 60 + 45,
    val broadcastSahurTimeMinutes: Int = 3 * 60 + 30,
    val broadcastJatuhTempoTimeMinutes: Int = 7 * 60,
    // --- Watermark Report Anggota (disetel Admin, berlaku semua akun di HP ini) ---
    val wmShowLogo: Boolean = true,
    val wmLogoPath: String = "",
    val wmShowClock: Boolean = true,
    val wmClockFormat: String = "dd MMM yyyy • HH:mm",
    val wmShowCoordinates: Boolean = true,
    val wmShowAddress: Boolean = true,
    val wmShowRembug: Boolean = true,
    val wmShowFooter: Boolean = true,
    val wmFooterText: String = "Kramat Inget",
    val wmPosition: String = "BAWAH",
    /** Perbesaran watermark: 0,6 = kecil, 1,0 = normal, 1,8 = sangat besar. */
    val wmScale: Float = 1f,
    val wmTheme: String = "KLASIK",
    // --- Ukuran foto yang disimpan (berlaku untuk foto report & bukti transfer) ---
    val photoSizePreset: PhotoSizePreset = PhotoSizePreset.SEDANG,
    val photoAspectRatio: PhotoAspectRatio = PhotoAspectRatio.R34,
    /** Mode Lapangan: teks lebih besar untuk di bawah matahari. */
    val lapanganMode: Boolean = false,
    /** Nama kop di hasil cetak rekap transfer dan rekap foto anggota. */
    val printHeaderName: String = DEFAULT_PRINT_HEADER_NAME,
    /** Gaya widget layar utama: Hijau Kramat atau Kertas Terang. */
    val widgetStyle: WidgetStyle = WidgetStyle.HIJAU_KRAMAT
)

object AppPrefsStore {
    private const val PREF_NAME = "kramat_inget_app_prefs"
    private const val KEY_THEME_PALETTE = "theme_palette"
    private const val KEY_CUSTOM_THEME_COLOR = "custom_theme_color"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_THEME_STYLE = "theme_style"
    private const val KEY_FONT_OPTION = "app_font_option"
    private const val KEY_HOME_CARD_STYLE = "home_card_style"
    private const val KEY_WA_TEMPLATE = "wa_template"
    private const val KEY_WA_COUNTRY_CODE = "wa_country_code"
    private const val KEY_WA_APP_OPTION = "wa_app_option"
    private const val KEY_WA_TEAM_NAME = "wa_team_name"
    private const val KEY_WA_TEST_PHONE = "wa_test_phone"
    private const val KEY_APP_LOCK_ENABLED = "admin_app_lock_enabled"
    private const val KEY_APP_LOCK_HASH = "admin_app_lock_hash"
    private const val KEY_APP_LOCK_SALT = "admin_app_lock_salt"
    private const val KEY_BG_SYNC_INTERVAL_MIN = "bg_sync_interval_minutes"
    private const val KEY_LAST_BG_SYNC_MS = "last_bg_sync_at_ms"
    private const val KEY_LAST_BG_SYNC_SUMMARY = "last_bg_sync_summary"
    private const val KEY_FCM_TOKEN = "fcm_device_token"
    private const val KEY_FCM_STATUS = "fcm_status_text"
    private const val KEY_FCM_TOPICS = "fcm_topics_text"
    private const val KEY_ONBOARDING_COMPLETED = "initial_onboarding_completed"
    private const val KEY_AUTO_CHECK_UPDATE = "auto_check_update_enabled"
    private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_at_ms"
    private const val KEY_SKIPPED_UPDATE_VERSION = "skipped_update_version"
    private const val KEY_ADMIN_BROADCAST_ENABLED = "admin_broadcast_enabled"
    private const val KEY_ADMIN_BROADCAST_MESSAGE = "admin_broadcast_message"
    private const val KEY_ADMIN_BROADCAST_INTERVAL_HOURS = "admin_broadcast_interval_hours"
    private const val KEY_ADMIN_BROADCAST_LAST_SENT_MS = "admin_broadcast_last_sent_ms"
    private const val KEY_BROADCAST_HADITS = "broadcast_hadits_enabled"
    private const val KEY_BROADCAST_ADZAN = "broadcast_adzan_enabled"
    private const val KEY_BROADCAST_SAHUR = "broadcast_sahur_enabled"
    private const val KEY_BROADCAST_JATUH_TEMPO = "broadcast_jatuh_tempo_enabled"
    private const val KEY_BROADCAST_HADITS_TIME = "broadcast_hadits_time_minutes"
    private const val KEY_BROADCAST_ADZAN_TIME = "broadcast_adzan_time_minutes"
    private const val KEY_BROADCAST_SAHUR_TIME = "broadcast_sahur_time_minutes"
    private const val KEY_BROADCAST_JATUH_TEMPO_TIME = "broadcast_jatuh_tempo_time_minutes"
    private const val KEY_WM_SHOW_LOGO = "wm_show_logo"
    private const val KEY_WM_LOGO_PATH = "wm_logo_path"
    private const val KEY_WM_SHOW_CLOCK = "wm_show_clock"
    private const val KEY_WM_CLOCK_FORMAT = "wm_clock_format"
    private const val KEY_WM_SHOW_COORDINATES = "wm_show_coordinates"
    private const val KEY_WM_SHOW_ADDRESS = "wm_show_address"
    private const val KEY_WM_SHOW_REMBUG = "wm_show_rembug"
    private const val KEY_WM_SHOW_FOOTER = "wm_show_footer"
    private const val KEY_WM_FOOTER_TEXT = "wm_footer_text"
    private const val KEY_WM_POSITION = "wm_position"
    private const val KEY_WM_SCALE = "wm_scale"
    private const val KEY_WM_THEME = "wm_theme"
    private const val KEY_PHOTO_SIZE_PRESET = "photo_size_preset"
    private const val KEY_PHOTO_ASPECT_RATIO = "photo_aspect_ratio"
    private const val KEY_LAPANGAN_MODE = "lapangan_mode"
    private const val KEY_PRINT_HEADER_NAME = "print_header_name"
    private const val KEY_WIDGET_STYLE = "widget_style"
    private const val KEY_VISUAL_V231 = "visual_mockup_v231_applied"
    private const val KEY_VISUAL_V236 = "visual_referensi_v236_applied"

    private val _state = MutableStateFlow(AppPrefs())
    val state: StateFlow<AppPrefs> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context): AppPrefs {
        if (!loaded) {
            val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val savedTemplate = sp.getString(KEY_WA_TEMPLATE, null)
            val prefs = AppPrefs(
                themePalette = AppThemePalette.fromRaw(sp.getString(KEY_THEME_PALETTE, null)),
                customThemeColorHex = sp.getLong(KEY_CUSTOM_THEME_COLOR, 0xFF14532D),
                themeMode = ThemeMode.fromRaw(sp.getString(KEY_THEME_MODE, null)),
                themeStyle = AppThemeStyle.fromRaw(sp.getString(KEY_THEME_STYLE, null)),
                fontOption = AppFontOption.fromRaw(sp.getString(KEY_FONT_OPTION, null)),
                homeCardStyle = HomeCardStyle.fromRaw(sp.getString(KEY_HOME_CARD_STYLE, null)),
                waTemplate = if (savedTemplate.isNullOrBlank()) WhatsAppTemplateDefaults.DEFAULT_TEMPLATE else savedTemplate,
                waCountryCode = sp.getString(KEY_WA_COUNTRY_CODE, "62").orEmpty().filter(Char::isDigit).ifBlank { "62" },
                waAppOption = WhatsAppAppOption.fromRaw(sp.getString(KEY_WA_APP_OPTION, null)),
                waTeamName = sp.getString(KEY_WA_TEAM_NAME, "Kramat Inget").orEmpty().ifBlank { "Kramat Inget" },
                waTestPhone = sp.getString(KEY_WA_TEST_PHONE, "").orEmpty(),
                appLockEnabled = sp.getBoolean(KEY_APP_LOCK_ENABLED, false),
                appLockPinHash = sp.getString(KEY_APP_LOCK_HASH, "").orEmpty(),
                appLockPinSalt = sp.getString(KEY_APP_LOCK_SALT, "").orEmpty(),
                bgSyncIntervalMinutes = sp.getLong(KEY_BG_SYNC_INTERVAL_MIN, 15L).coerceIn(15L, 120L),
                lastBgSyncAtMillis = sp.getLong(KEY_LAST_BG_SYNC_MS, 0L),
                lastBgSyncSummary = sp.getString(KEY_LAST_BG_SYNC_SUMMARY, "").orEmpty(),
                fcmToken = sp.getString(KEY_FCM_TOKEN, "").orEmpty(),
                fcmStatusText = sp.getString(KEY_FCM_STATUS, "Menunggu registrasi...").orEmpty().ifBlank { "Menunggu registrasi..." },
                fcmTopicsText = sp.getString(KEY_FCM_TOPICS, "").orEmpty(),
                onboardingCompleted = sp.getBoolean(KEY_ONBOARDING_COMPLETED, false),
                autoCheckUpdate = sp.getBoolean(KEY_AUTO_CHECK_UPDATE, true),
                lastUpdateCheckAtMillis = sp.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L),
                skippedUpdateVersion = sp.getString(KEY_SKIPPED_UPDATE_VERSION, "").orEmpty(),
                adminBroadcastEnabled = sp.getBoolean(KEY_ADMIN_BROADCAST_ENABLED, false),
                adminBroadcastMessage = sp.getString(KEY_ADMIN_BROADCAST_MESSAGE, "").orEmpty(),
                adminBroadcastIntervalHours = sp.getLong(KEY_ADMIN_BROADCAST_INTERVAL_HOURS, 3L).coerceIn(1L, 24L),
                adminBroadcastLastSentAtMillis = sp.getLong(KEY_ADMIN_BROADCAST_LAST_SENT_MS, 0L),
                broadcastHaditsEnabled = sp.getBoolean(KEY_BROADCAST_HADITS, false),
                broadcastAdzanEnabled = sp.getBoolean(KEY_BROADCAST_ADZAN, false),
                broadcastSahurEnabled = sp.getBoolean(KEY_BROADCAST_SAHUR, false),
                broadcastJatuhTempoEnabled = sp.getBoolean(KEY_BROADCAST_JATUH_TEMPO, false),
                broadcastHaditsTimeMinutes = sp.getInt(KEY_BROADCAST_HADITS_TIME, 5 * 60 + 30).coerceIn(0, 1439),
                broadcastAdzanTimeMinutes = sp.getInt(KEY_BROADCAST_ADZAN_TIME, 11 * 60 + 45).coerceIn(0, 1439),
                broadcastSahurTimeMinutes = sp.getInt(KEY_BROADCAST_SAHUR_TIME, 3 * 60 + 30).coerceIn(0, 1439),
                broadcastJatuhTempoTimeMinutes = sp.getInt(KEY_BROADCAST_JATUH_TEMPO_TIME, 7 * 60).coerceIn(0, 1439),
                wmShowLogo = sp.getBoolean(KEY_WM_SHOW_LOGO, true),
                wmLogoPath = sp.getString(KEY_WM_LOGO_PATH, "").orEmpty(),
                wmShowClock = sp.getBoolean(KEY_WM_SHOW_CLOCK, true),
                wmClockFormat = sp.getString(KEY_WM_CLOCK_FORMAT, "dd MMM yyyy • HH:mm").orEmpty().ifBlank { "dd MMM yyyy • HH:mm" },
                wmShowCoordinates = sp.getBoolean(KEY_WM_SHOW_COORDINATES, true),
                wmShowAddress = sp.getBoolean(KEY_WM_SHOW_ADDRESS, true),
                wmShowRembug = sp.getBoolean(KEY_WM_SHOW_REMBUG, true),
                wmShowFooter = sp.getBoolean(KEY_WM_SHOW_FOOTER, true),
                wmFooterText = sp.getString(KEY_WM_FOOTER_TEXT, "Kramat Inget").orEmpty(),
                wmPosition = sp.getString(KEY_WM_POSITION, "BAWAH").orEmpty().ifBlank { "BAWAH" },
                wmScale = sp.getFloat(KEY_WM_SCALE, 1f).coerceIn(0.6f, 1.8f),
                wmTheme = sp.getString(KEY_WM_THEME, "KLASIK").orEmpty().ifBlank { "KLASIK" },
                photoSizePreset = PhotoSizePreset.fromRaw(sp.getString(KEY_PHOTO_SIZE_PRESET, null)),
                photoAspectRatio = PhotoAspectRatio.fromRaw(sp.getString(KEY_PHOTO_ASPECT_RATIO, null)),
                lapanganMode = sp.getBoolean(KEY_LAPANGAN_MODE, false),
                printHeaderName = sp.getString(KEY_PRINT_HEADER_NAME, DEFAULT_PRINT_HEADER_NAME)
                    .orEmpty().trim().ifBlank { DEFAULT_PRINT_HEADER_NAME },
                widgetStyle = WidgetStyle.fromRaw(sp.getString(KEY_WIDGET_STYLE, null))
            )
            // Migrasi visual v2.31.0 (sekali jalan): terapkan identitas
            // mockup Hijau Kramat + emas dan font Plus Jakarta. Pengguna
            // tetap bisa mengganti tema/font lagi sesudahnya di Setelan.
            val finalPrefs = if (!sp.getBoolean(KEY_VISUAL_V231, false)) {
                sp.edit()
                    .putBoolean(KEY_VISUAL_V231, true)
                    .putString(KEY_THEME_PALETTE, AppThemePalette.MINT_TEAL.name)
                    .putString(KEY_FONT_OPTION, AppFontOption.PLUS_JAKARTA.name)
                    .putString(KEY_HOME_CARD_STYLE, HomeCardStyle.EMERALD.name)
                    .apply()
                prefs.copy(
                    themePalette = AppThemePalette.MINT_TEAL,
                    fontOption = AppFontOption.PLUS_JAKARTA,
                    homeCardStyle = HomeCardStyle.EMERALD
                )
            } else prefs
            // Migrasi visual v2.36.0 (sekali jalan): gaya referensi
            // terang pastel. Pengguna bisa mengganti lagi di Setelan.
            val finalPrefs2 = if (!sp.getBoolean(KEY_VISUAL_V236, false)) {
                sp.edit()
                    .putBoolean(KEY_VISUAL_V236, true)
                    .putString(KEY_THEME_MODE, ThemeMode.LIGHT.name)
                    .putString(KEY_THEME_PALETTE, AppThemePalette.MINT_TEAL.name)
                    .putString(KEY_FONT_OPTION, AppFontOption.PLUS_JAKARTA.name)
                    .apply()
                finalPrefs.copy(
                    themeMode = ThemeMode.LIGHT,
                    themePalette = AppThemePalette.MINT_TEAL,
                    fontOption = AppFontOption.PLUS_JAKARTA
                )
            } else finalPrefs
            _state.value = finalPrefs2
            loaded = true
        }
        return _state.value
    }

    fun update(context: Context, transform: (AppPrefs) -> AppPrefs): AppPrefs {
        val updated = transform(ensureLoaded(context))
        val cleanCountry = updated.waCountryCode.filter(Char::isDigit).ifBlank { "62" }
        val cleanTemplate = updated.waTemplate.ifBlank { WhatsAppTemplateDefaults.DEFAULT_TEMPLATE }
        val normalized = updated.copy(
            waCountryCode = cleanCountry,
            waTemplate = cleanTemplate,
            bgSyncIntervalMinutes = updated.bgSyncIntervalMinutes.coerceIn(15L, 120L),
            adminBroadcastIntervalHours = updated.adminBroadcastIntervalHours.coerceIn(1L, 24L),
            broadcastHaditsTimeMinutes = updated.broadcastHaditsTimeMinutes.coerceIn(0, 1439),
            broadcastAdzanTimeMinutes = updated.broadcastAdzanTimeMinutes.coerceIn(0, 1439),
            broadcastSahurTimeMinutes = updated.broadcastSahurTimeMinutes.coerceIn(0, 1439),
            broadcastJatuhTempoTimeMinutes = updated.broadcastJatuhTempoTimeMinutes.coerceIn(0, 1439),
            wmScale = updated.wmScale.coerceIn(0.6f, 1.8f),
            printHeaderName = updated.printHeaderName.trim()
                .ifBlank { DEFAULT_PRINT_HEADER_NAME }
        )
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putString(KEY_THEME_PALETTE, normalized.themePalette.name)
            .putLong(KEY_CUSTOM_THEME_COLOR, normalized.customThemeColorHex)
            .putString(KEY_THEME_MODE, normalized.themeMode.name)
            .putString(KEY_THEME_STYLE, normalized.themeStyle.name)
            .putString(KEY_FONT_OPTION, normalized.fontOption.name)
            .putString(KEY_HOME_CARD_STYLE, normalized.homeCardStyle.name)
            .putString(KEY_WA_TEMPLATE, normalized.waTemplate)
            .putString(KEY_WA_COUNTRY_CODE, normalized.waCountryCode)
            .putString(KEY_WA_APP_OPTION, normalized.waAppOption.name)
            .putString(KEY_WA_TEAM_NAME, normalized.waTeamName)
            .putString(KEY_WA_TEST_PHONE, normalized.waTestPhone)
            .putBoolean(KEY_APP_LOCK_ENABLED, normalized.appLockEnabled)
            .putString(KEY_APP_LOCK_HASH, normalized.appLockPinHash)
            .putString(KEY_APP_LOCK_SALT, normalized.appLockPinSalt)
            .putLong(KEY_BG_SYNC_INTERVAL_MIN, normalized.bgSyncIntervalMinutes)
            .putLong(KEY_LAST_BG_SYNC_MS, normalized.lastBgSyncAtMillis)
            .putString(KEY_LAST_BG_SYNC_SUMMARY, normalized.lastBgSyncSummary)
            .putString(KEY_FCM_TOKEN, normalized.fcmToken)
            .putString(KEY_FCM_STATUS, normalized.fcmStatusText)
            .putString(KEY_FCM_TOPICS, normalized.fcmTopicsText)
            .putBoolean(KEY_ONBOARDING_COMPLETED, normalized.onboardingCompleted)
            .putBoolean(KEY_AUTO_CHECK_UPDATE, normalized.autoCheckUpdate)
            .putLong(KEY_LAST_UPDATE_CHECK_MS, normalized.lastUpdateCheckAtMillis)
            .putString(KEY_SKIPPED_UPDATE_VERSION, normalized.skippedUpdateVersion)
            .putBoolean(KEY_ADMIN_BROADCAST_ENABLED, normalized.adminBroadcastEnabled)
            .putString(KEY_ADMIN_BROADCAST_MESSAGE, normalized.adminBroadcastMessage)
            .putLong(KEY_ADMIN_BROADCAST_INTERVAL_HOURS, normalized.adminBroadcastIntervalHours)
            .putLong(KEY_ADMIN_BROADCAST_LAST_SENT_MS, normalized.adminBroadcastLastSentAtMillis)
            .putBoolean(KEY_BROADCAST_HADITS, normalized.broadcastHaditsEnabled)
            .putBoolean(KEY_BROADCAST_ADZAN, normalized.broadcastAdzanEnabled)
            .putBoolean(KEY_BROADCAST_SAHUR, normalized.broadcastSahurEnabled)
            .putBoolean(KEY_BROADCAST_JATUH_TEMPO, normalized.broadcastJatuhTempoEnabled)
            .putInt(KEY_BROADCAST_HADITS_TIME, normalized.broadcastHaditsTimeMinutes)
            .putInt(KEY_BROADCAST_ADZAN_TIME, normalized.broadcastAdzanTimeMinutes)
            .putInt(KEY_BROADCAST_SAHUR_TIME, normalized.broadcastSahurTimeMinutes)
            .putInt(KEY_BROADCAST_JATUH_TEMPO_TIME, normalized.broadcastJatuhTempoTimeMinutes)
            .putBoolean(KEY_WM_SHOW_LOGO, normalized.wmShowLogo)
            .putString(KEY_WM_LOGO_PATH, normalized.wmLogoPath)
            .putBoolean(KEY_WM_SHOW_CLOCK, normalized.wmShowClock)
            .putString(KEY_WM_CLOCK_FORMAT, normalized.wmClockFormat)
            .putBoolean(KEY_WM_SHOW_COORDINATES, normalized.wmShowCoordinates)
            .putBoolean(KEY_WM_SHOW_ADDRESS, normalized.wmShowAddress)
            .putBoolean(KEY_WM_SHOW_REMBUG, normalized.wmShowRembug)
            .putBoolean(KEY_WM_SHOW_FOOTER, normalized.wmShowFooter)
            .putString(KEY_WM_FOOTER_TEXT, normalized.wmFooterText)
            .putString(KEY_WM_POSITION, normalized.wmPosition)
            .putFloat(KEY_WM_SCALE, normalized.wmScale)
            .putString(KEY_WM_THEME, normalized.wmTheme)
            .putString(KEY_PHOTO_SIZE_PRESET, normalized.photoSizePreset.name)
            .putString(KEY_PHOTO_ASPECT_RATIO, normalized.photoAspectRatio.name)
            .putBoolean(KEY_LAPANGAN_MODE, normalized.lapanganMode)
            .putString(KEY_PRINT_HEADER_NAME, normalized.printHeaderName)
            .putString(KEY_WIDGET_STYLE, normalized.widgetStyle.name)
            .apply()
        _state.value = normalized
        return normalized
    }

    // --- Unread Chat Read & Notified Timestamps (per local account) ---
    private const val KEY_CHAT_READ_PREFIX = "last_read_chat_ts_"
    private const val KEY_CHAT_NOTIFIED_PREFIX = "last_notified_chat_ts_"
    private val _chatReadTimestamps = MutableStateFlow<Map<String, Long>>(emptyMap())
    val chatReadTimestamps: StateFlow<Map<String, Long>> = _chatReadTimestamps.asStateFlow()

    fun getLastReadChatMillis(context: Context, accountId: String): Long {
        if (accountId.isBlank()) return 0L
        val current = _chatReadTimestamps.value[accountId]
        if (current != null) return current
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val saved = sp.getLong(KEY_CHAT_READ_PREFIX + accountId, 0L)
        _chatReadTimestamps.value = _chatReadTimestamps.value + (accountId to saved)
        return saved
    }

    fun setLastReadChatMillis(context: Context, accountId: String, timestampMillis: Long) {
        if (accountId.isBlank()) return
        val prev = getLastReadChatMillis(context, accountId)
        val next = maxOf(prev, timestampMillis)
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val prevNotified = sp.getLong(KEY_CHAT_NOTIFIED_PREFIX + accountId, 0L)
        if (next == prev && prevNotified >= next && _chatReadTimestamps.value.containsKey(accountId)) return
        val editor = sp.edit().putLong(KEY_CHAT_READ_PREFIX + accountId, next)
        if (next > prevNotified) {
            editor.putLong(KEY_CHAT_NOTIFIED_PREFIX + accountId, next)
        }
        editor.apply()
        _chatReadTimestamps.value = _chatReadTimestamps.value + (accountId to next)
    }

    fun getLastNotifiedChatMillis(context: Context, accountId: String): Long {
        if (accountId.isBlank()) return 0L
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getLong(KEY_CHAT_NOTIFIED_PREFIX + accountId, 0L)
    }

    fun setLastNotifiedChatMillis(context: Context, accountId: String, timestampMillis: Long) {
        if (accountId.isBlank()) return
        val prev = getLastNotifiedChatMillis(context, accountId)
        val next = maxOf(prev, timestampMillis)
        if (next == prev) return
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit().putLong(KEY_CHAT_NOTIFIED_PREFIX + accountId, next).apply()
    }

    // --- Admin Incoming Bill Baseline Tracking ---
    private const val KEY_ADMIN_SEEN_BILLS_INIT = "admin_seen_bills_initialized"
    private const val KEY_ADMIN_SEEN_BILLS_SET = "admin_seen_bill_ids"

    fun isAdminSeenBillsInitialized(context: Context): Boolean {
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getBoolean(KEY_ADMIN_SEEN_BILLS_INIT, false)
    }

    fun getAdminSeenBillIds(context: Context): Set<String> {
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getStringSet(KEY_ADMIN_SEEN_BILLS_SET, emptySet()).orEmpty().toSet()
    }

    fun saveAdminSeenBillIds(context: Context, ids: Set<String>) {
        // Keep bounded to avoid unbounded SharedPreferences growth
        val bounded = if (ids.size > 1500) ids.toList().takeLast(1500).toSet() else ids
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putBoolean(KEY_ADMIN_SEEN_BILLS_INIT, true)
            .putStringSet(KEY_ADMIN_SEEN_BILLS_SET, bounded)
            .apply()
    }

    // --- One-time opt-in reset for rembug reminders (bundled rembugs previously defaulted to true) ---
    private const val KEY_REMBUG_REMINDER_OPTIN_MIGRATED = "rembug_reminder_optin_migrated_v1"

    fun isRembugReminderOptInMigrated(context: Context): Boolean {
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getBoolean(KEY_REMBUG_REMINDER_OPTIN_MIGRATED, false)
    }

    fun markRembugReminderOptInMigrated(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit().putBoolean(KEY_REMBUG_REMINDER_OPTIN_MIGRATED, true).apply()
    }
}
