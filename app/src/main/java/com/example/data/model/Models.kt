package com.example.data.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AccountRole(val label: String) {
    ADMIN("Admin"),
    UMUM("Akun Umum");

    companion object {
        fun fromRaw(raw: String?): AccountRole =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: UMUM
    }
}

enum class BillStatus(val label: String) {
    PENDING("Menunggu"),
    OVERDUE("Lewat Tempo"),
    PAID("Lunas");

    companion object {
        fun fromRaw(raw: String?): BillStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

enum class BillPurpose(val label: String) {
    TAGIHAN("Tagihan"),
    KUNJUNGAN("Kunjungan");

    companion object {
        fun fromRaw(raw: String?): BillPurpose =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TAGIHAN
    }
}

enum class BillSource(val label: String) {
    MANUAL("Manual"),
    SPREADSHEET("Spreadsheet");

    companion object {
        fun fromRaw(raw: String?): BillSource =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MANUAL
    }
}

enum class SyncSourceType(val label: String) {
    CSV_FILE("File CSV"),
    SHEETS_URL("Google Sheets"),
    CSV_PASTE("Tempel Data"),
    CSV_EXPORT("Ekspor CSV"),
    JSON_BACKUP("File Database Admin"),
    LOCAL_REFRESH("Sinkron Lokal");

    companion object {
        fun fromRaw(raw: String?): SyncSourceType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CSV_FILE
    }
}

enum class SyncStatus(val label: String) {
    SUCCESS("Berhasil"),
    FAILED("Gagal");

    companion object {
        fun fromRaw(raw: String?): SyncStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SUCCESS
    }
}

data class LocalAccount(
    val id: String,
    val username: String,
    val displayName: String,
    val role: AccountRole,
    val hasPin: Boolean,
    val rembugFilter: String = "",
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val remindDaysBefore: Int = 1,
    val dailySummaryEnabled: Boolean = true,
    val createdAtMillis: Long = 0L
)

data class Rembug(
    val id: String,
    val code: String,
    val name: String,
    val village: String = "",
    val meetingDay: String,
    val meetingTime: String,
    val location: String,
    val leaderName: String,
    val notes: String,
    val reminderEnabled: Boolean = true,
    val updatedAtMillis: Long = 0L
)

data class Member(
    val id: String,
    val memberCode: String,
    val fullName: String,
    val phone: String,
    val village: String = "",
    val rembugId: String,
    val rembugName: String,
    val address: String,
    val notes: String,
    val updatedAtMillis: Long = 0L
)

data class Bill(
    val id: String,
    val memberId: String,
    val memberCode: String,
    val memberName: String,
    val memberPhone: String,
    val village: String = "",
    val groupName: String, // rembug name
    val purpose: String = BillPurpose.TAGIHAN.name,
    val title: String,
    val amount: Long,
    val dueDateMillis: Long,
    val reminderTimeMillis: Long,
    val status: String = BillStatus.PENDING.name,
    val source: String = BillSource.MANUAL.name,
    val reminderEnabled: Boolean = true,
    val notes: String = "",
    val paidAtMillis: Long? = null,
    val createdBy: String = "",
    val syncPending: Boolean = false,
    val updatedAtMillis: Long = 0L
) {
    val parsedStatus: BillStatus
        get() = BillStatus.fromRaw(status)

    val parsedSource: BillSource
        get() = BillSource.fromRaw(source)

    val parsedPurpose: BillPurpose
        get() = BillPurpose.fromRaw(purpose)

    fun effectiveStatus(nowMillis: Long = System.currentTimeMillis()): BillStatus {
        val raw = parsedStatus
        if (raw == BillStatus.PAID) return BillStatus.PAID
        if (dueDateMillis > 0L && dueDateMillis < nowMillis && startOfDayMillis(dueDateMillis) < startOfDayMillis(nowMillis)) {
            return BillStatus.OVERDUE
        }
        return raw
    }

    fun isDueToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (parsedStatus == BillStatus.PAID || dueDateMillis <= 0L) return false
        return startOfDayMillis(dueDateMillis) == startOfDayMillis(nowMillis)
    }

    fun daysUntilDue(nowMillis: Long = System.currentTimeMillis()): Long {
        if (dueDateMillis <= 0L) return 0L
        val diff = startOfDayMillis(dueDateMillis) - startOfDayMillis(nowMillis)
        return TimeUnit.MILLISECONDS.toDays(diff)
    }
}

data class SyncLog(
    val id: String,
    val sourceType: SyncSourceType,
    val sourceName: String,
    val addedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int,
    val status: SyncStatus,
    val summary: String,
    val createdAtMillis: Long
)

data class SyncConfig(
    val spreadsheetId: String = "149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U",
    val appsScriptUrl: String = "https://script.google.com/macros/s/AKfycbxNUcZXC79kfvXK8p0rA6w3arb9ZeqatoOb9-kgRxJ3KJbiXR_R3c94la58f1C6LbFX/exec",
    val autoSyncEnabled: Boolean = true,
    val spreadsheetUrl: String = "",
    val lastSyncAtMillis: Long = 0L,
    val lastSyncSummary: String = "",
    val activeAccountId: String? = null
)

data class TeamChatMessage(
    val id: String,
    val senderName: String,
    val senderRole: AccountRole,
    val message: String,
    val createdAtMillis: Long,
    val syncPending: Boolean = false
)

data class SpreadsheetRowInput(
    val memberCode: String,
    val fullName: String,
    val phone: String,
    val village: String = "",
    val rembugName: String,
    val rembugDay: String = "",
    val rembugTime: String = "",
    val rembugLocation: String = "",
    val rembugLeader: String = "",
    val address: String,
    val billTitle: String,
    val amount: Long,
    val dueDateMillis: Long,
    val status: BillStatus,
    val notes: String
)

data class SpreadsheetParseResult(
    val rows: List<SpreadsheetRowInput>,
    val skippedLines: Int,
    val errors: List<String>
)

data class ImportPreviewState(
    val sourceType: SyncSourceType,
    val sourceName: String,
    val parseResult: SpreadsheetParseResult
)

data class DatabaseBackupPackage(
    val exportedAtMillis: Long,
    val exportedBy: String,
    val rembugList: List<Rembug>,
    val members: List<Member>,
    val bills: List<Bill>
)

val INDONESIAN_DAYS = listOf(
    "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"
)

fun formatRupiah(amount: Long): String {
    val localeId = Locale.forLanguageTag("id-ID")
    val format = NumberFormat.getNumberInstance(localeId)
    return "Rp ${format.format(amount)}"
}

fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "-"
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
    return sdf.format(Date(millis))
}

fun formatDateTime(millis: Long): String {
    if (millis <= 0L) return "Belum pernah"
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
    return sdf.format(Date(millis))
}

fun formatTimeHM(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

fun startOfDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun computeReminderTimeMillis(
    dueDateMillis: Long,
    daysBefore: Int,
    hour: Int,
    minute: Int
): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = dueDateMillis
        add(Calendar.DAY_OF_YEAR, -daysBefore.coerceIn(0, 30))
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun computeNextRembugMeetingMillis(dayName: String, timeStr: String): Long {
    val targetDayOfWeek = when (dayName.trim().lowercase(Locale.ROOT)) {
        "minggu", "ahad", "sunday" -> Calendar.SUNDAY
        "senin", "monday" -> Calendar.MONDAY
        "selasa", "tuesday" -> Calendar.TUESDAY
        "rabu", "wednesday" -> Calendar.WEDNESDAY
        "kamis", "thursday" -> Calendar.THURSDAY
        "jumat", "jum'at", "friday" -> Calendar.FRIDAY
        "sabtu", "saturday" -> Calendar.SATURDAY
        else -> Calendar.MONDAY
    }
    val parts = timeStr.trim().split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    var guard = 0
    while ((cal.get(Calendar.DAY_OF_WEEK) != targetDayOfWeek || cal.timeInMillis <= now.timeInMillis) && guard < 8) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
        guard++
    }
    return cal.timeInMillis
}

fun sanitizeDocId(raw: String, fallbackPrefix: String = "doc"): String {
    val cleaned = raw
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9_\\-]"), "_")
        .replace(Regex("_+"), "_")
        .trim('_')
    val base = if (cleaned.isNotEmpty()) cleaned else "${fallbackPrefix}_${System.currentTimeMillis()}"
    return base.take(100)
}

fun sanitizePhoneForWhatsApp(phone: String): String {
    val digits = phone.filter { it.isDigit() }
    return when {
        digits.startsWith("0") -> "62${digits.drop(1)}"
        digits.startsWith("62") -> digits
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
}
