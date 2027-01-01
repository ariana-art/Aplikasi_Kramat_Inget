package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.Rembug
import com.example.data.model.TeamChatMessage
import com.example.data.model.WhatsAppSituation
import com.example.data.model.computeNextRembugMeetingMillis
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.data.model.formatTimeHM
import com.example.data.model.isDailyRembug
import com.example.data.prefs.AppPrefsStore
import com.example.data.prefs.WhatsAppAppOption
import com.example.data.prefs.WhatsAppTemplateDefaults
import java.net.URLEncoder
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_BILLS_ID = "kramat_inget_bill_reminders"
    const val CHANNEL_SUMMARY_ID = "kramat_inget_daily_summary"
    const val CHANNEL_REMBUG_ID = "kramat_inget_rembug_reminders"
    const val CHANNEL_ADMIN_INCOMING_ID = "kramat_inget_admin_incoming"
    const val CHANNEL_ADMIN_ADVANCE_ID = "kramat_inget_admin_advance"
    const val CHANNEL_CHAT_ID = "kramat_inget_team_chat"
    const val CHANNEL_ADMIN_BROADCAST_ID = "kramat_inget_admin_broadcast"
    private const val ADMIN_BROADCAST_NOTIFICATION_ID = 9_100_001

    const val ACTION_MARK_DONE = "com.example.kramatinget.ACTION_MARK_DONE"
    const val ACTION_SNOOZE = "com.example.kramatinget.ACTION_SNOOZE"

    const val EXTRA_TYPE = "extra_notif_type"
    const val TYPE_BILL = "bill"
    const val TYPE_SUMMARY = "summary"
    const val TYPE_REMBUG = "rembug"
    const val TYPE_ADMIN_INCOMING = "admin_incoming"
    const val TYPE_ADMIN_ADVANCE = "admin_advance"
    const val TYPE_CHAT = "team_chat"

    const val EXTRA_BILL_ID = "extra_bill_id"
    const val EXTRA_REMBUG_ID = "extra_rembug_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"
    const val EXTRA_PHONE = "extra_phone"
    const val EXTRA_OPEN_BILL_ID = "open_bill_id"
    const val EXTRA_OPEN_CHAT = "open_team_chat"
    const val EXTRA_NOTIF_ID = "extra_notif_id"
    const val EXTRA_IS_PRE_REMINDER = "extra_is_pre_reminder"

    private const val DAILY_SUMMARY_REQUEST_CODE = 900_001
    private const val BACKGROUND_SYNC_REQUEST_CODE = 900_002
    private const val DAILY_SUMMARY_PRE15_REQUEST_CODE = 900_003
    const val PRE_REMINDER_OFFSET_MS = 15L * 60_000L
    private const val ADMIN_ADVANCE_OFFSET_MS = 30L * 60_000L
    private const val TAG = "ReminderScheduler"
    private const val ALARM_PREFS_NAME = "kramat_inget_alarm_registry"
    private const val KEY_BILL_CODES = "bill_request_codes"
    private const val KEY_BILL_PRE15_CODES = "bill_pre15_request_codes"
    private const val KEY_REMBUG_CODES = "rembug_request_codes"
    private const val KEY_REMBUG_PRE15_CODES = "rembug_pre15_request_codes"
    private const val KEY_ADMIN_ADVANCE_CODES = "admin_advance_request_codes"
    private const val KEY_ORPHAN_CLEANUP_DONE_V1 = "orphan_alarm_cleanup_v1"

    private const val MAX_BILL_ALARMS = 60
    private const val MAX_REMBUG_ALARMS = 30
    private const val MAX_ADMIN_ADVANCE_ALARMS = 40

    private val scheduledBillSignatures = mutableMapOf<Int, String>()
    private val scheduledBillPre15Signatures = mutableMapOf<Int, String>()
    private val scheduledRembugSignatures = mutableMapOf<Int, String>()
    private val scheduledRembugPre15Signatures = mutableMapOf<Int, String>()
    private val scheduledAdminAdvanceSignatures = mutableMapOf<Int, String>()
    private val alarmLock = Any()

    private fun alarmPrefs(context: Context) =
        context.applicationContext.getSharedPreferences(ALARM_PREFS_NAME, Context.MODE_PRIVATE)

    private fun readCodeSet(context: Context, key: String): MutableSet<Int> {
        val raw = alarmPrefs(context).getStringSet(key, emptySet()).orEmpty()
        return raw.mapNotNull { it.toIntOrNull() }.toMutableSet()
    }

    private fun writeCodeSet(context: Context, key: String, codes: Set<Int>) {
        alarmPrefs(context).edit()
            .putStringSet(key, codes.map { it.toString() }.toSet())
            .apply()
    }

    private fun resetOrphanedAlarmsOnceIfNeeded(context: Context, alarmManager: AlarmManager) {
        val prefs = alarmPrefs(context)
        if (prefs.getBoolean(KEY_ORPHAN_CLEANUP_DONE_V1, false)) return
        synchronized(alarmLock) {
            if (prefs.getBoolean(KEY_ORPHAN_CLEANUP_DONE_V1, false)) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching { alarmManager.cancelAll() }
                    .onFailure { Log.w(TAG, "Failed one-time cancelAll cleanup", it) }
            }
            scheduledBillSignatures.clear()
            scheduledRembugSignatures.clear()
            prefs.edit()
                .putBoolean(KEY_ORPHAN_CLEANUP_DONE_V1, true)
                .remove(KEY_BILL_CODES)
                .remove(KEY_REMBUG_CODES)
                .apply()
        }
    }

    private fun cancelByRequestCode(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int
    ) {
        val intent = Intent(context, BillReminderReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            runCatching {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }

    fun resolveDynamicChannelId(baseChannelId: String, prefs: NotificationPrefs): String {
        if (baseChannelId == CHANNEL_SUMMARY_ID) return CHANNEL_SUMMARY_ID
        val soundKey = when (prefs.soundMode) {
            NotificationSoundMode.CUSTOM -> "custom_${prefs.customSoundUri.hashCode() and 0xFFFF}"
            else -> prefs.soundMode.name.lowercase()
        }
        val vibKey = if (prefs.vibrateEnabled) "v" else "nv"
        val prioKey = if (prefs.headsUpEnabled || prefs.displayStyle == NotificationDisplayStyle.FULL_SCREEN) "hi" else "def"
        return "${baseChannelId}_${soundKey}_${vibKey}_$prioKey"
    }

    /**
     * Notifikasi "Pesan Admin" yang tampil untuk semua akun di perangkat ini.
     * Dipakai oleh setelan Admin: pesan manual atau pengingat berkala.
     */
    fun showAdminBroadcastNotification(context: Context, message: String, title: String = "Pesan Admin • Kramat Inget", notificationId: Int = ADMIN_BROADCAST_NOTIFICATION_ID): Boolean {
        val cleanMessage = message.trim()
        if (cleanMessage.isBlank()) return false
        if (!hasNotificationPermission(context)) return false

        ensureNotificationChannels(context)
        val prefs = NotificationPrefsStore.ensureLoaded(context)
        val channelId = resolveDynamicChannelId(CHANNEL_ADMIN_BROADCAST_ID, prefs)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            ADMIN_BROADCAST_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_bell)
            .setContentTitle(title)
            .setContentText(cleanMessage)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanMessage))
            .setTicker(cleanMessage)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setVisibility(
                if (prefs.showOnLockScreen) NotificationCompat.VISIBILITY_PUBLIC
                else NotificationCompat.VISIBILITY_PRIVATE
            )
            .setContentIntent(contentIntent)

        return try {
            NotificationManagerCompat.from(context)
                .notify(notificationId, builder.build())
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission missing for admin broadcast", e)
            false
        }
    }

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val prefs = NotificationPrefsStore.ensureLoaded(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Summary channel
            val summaryChannel = NotificationChannel(
                CHANNEL_SUMMARY_ID,
                context.getString(R.string.notif_channel_summary_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_summary_desc)
                enableVibration(prefs.vibrateEnabled)
            }
            manager.createNotificationChannel(summaryChannel)

            // Dynamic bill & rembug channels reflecting current sound/vibrate/heads-up options
            createConfiguredChannel(
                context = context,
                manager = manager,
                channelId = resolveDynamicChannelId(CHANNEL_BILLS_ID, prefs),
                channelName = context.getString(R.string.notif_channel_bills_name) + " (${prefs.soundMode.label})",
                channelDesc = context.getString(R.string.notif_channel_bills_desc),
                prefs = prefs
            )
            createConfiguredChannel(
                context = context,
                manager = manager,
                channelId = resolveDynamicChannelId(CHANNEL_REMBUG_ID, prefs),
                channelName = context.getString(R.string.notif_channel_rembug_name) + " (${prefs.soundMode.label})",
                channelDesc = context.getString(R.string.notif_channel_rembug_desc),
                prefs = prefs
            )
            // High-importance Admin-only channels
            createConfiguredChannel(
                context = context,
                manager = manager,
                channelId = resolveDynamicChannelId(CHANNEL_ADMIN_INCOMING_ID, prefs),
                channelName = context.getString(R.string.notif_channel_admin_incoming_name),
                channelDesc = context.getString(R.string.notif_channel_admin_incoming_desc),
                prefs = prefs.copy(headsUpEnabled = true)
            )
            createConfiguredChannel(
                context = context,
                manager = manager,
                channelId = resolveDynamicChannelId(CHANNEL_ADMIN_ADVANCE_ID, prefs),
                channelName = context.getString(R.string.notif_channel_admin_advance_name),
                channelDesc = context.getString(R.string.notif_channel_admin_advance_desc),
                prefs = prefs.copy(headsUpEnabled = true)
            )
            // Team Chat notification channel
            createConfiguredChannel(
                context = context,
                manager = manager,
                channelId = resolveDynamicChannelId(CHANNEL_CHAT_ID, prefs),
                channelName = context.getString(R.string.notif_channel_chat_name),
                channelDesc = context.getString(R.string.notif_channel_chat_desc),
                prefs = prefs.copy(headsUpEnabled = true)
            )
            // Admin broadcast message to all accounts
            createConfiguredChannel(
                context = context,
                manager = manager,
                channelId = resolveDynamicChannelId(CHANNEL_ADMIN_BROADCAST_ID, prefs),
                channelName = context.getString(R.string.notif_channel_admin_broadcast_name),
                channelDesc = context.getString(R.string.notif_channel_admin_broadcast_desc),
                prefs = prefs.copy(headsUpEnabled = true)
            )
        }
    }

    private fun createConfiguredChannel(
        context: Context,
        manager: NotificationManager,
        channelId: String,
        channelName: String,
        channelDesc: String,
        prefs: NotificationPrefs
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = if (prefs.headsUpEnabled || prefs.displayStyle == NotificationDisplayStyle.FULL_SCREEN) {
                NotificationManager.IMPORTANCE_HIGH
            } else {
                NotificationManager.IMPORTANCE_DEFAULT
            }
            val channel = NotificationChannel(channelId, channelName, importance).apply {
                description = channelDesc
                enableVibration(prefs.vibrateEnabled)
                if (prefs.vibrateEnabled) {
                    vibrationPattern = longArrayOf(0L, 280L, 180L, 280L)
                }
                val soundUri = NotificationPrefsStore.resolveSoundUri(context, prefs)
                if (soundUri == null) {
                    setSound(null, null)
                } else {
                    val usage = if (prefs.soundMode == NotificationSoundMode.ALARM) {
                        AudioAttributes.USAGE_ALARM
                    } else {
                        AudioAttributes.USAGE_NOTIFICATION
                    }
                    setSound(
                        soundUri,
                        AudioAttributes.Builder()
                            .setUsage(usage)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                lockscreenVisibility = if (prefs.showOnLockScreen) {
                    NotificationCompat.VISIBILITY_PUBLIC
                } else {
                    NotificationCompat.VISIBILITY_PRIVATE
                }
                enableLights(true)
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasRuntimeNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeOk = hasRuntimeNotificationPermission(context)
        val systemEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
        return runtimeOk && systemEnabled
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        } else {
            true
        }
    }

    fun canScheduleExactAlarmsCompat(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            openAppNotificationSettings(context)
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }.onFailure {
                openAppNotificationSettings(context)
            }
        }
    }

    internal fun computePreReminderTriggerMillis(
        targetMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (targetMillis <= 0L) return null
        val preTrigger = targetMillis - PRE_REMINDER_OFFSET_MS
        return if (preTrigger > nowMillis) preTrigger else null
    }

    internal fun billPre15RequestCode(billId: String): Int =
        ("pre15_bill_$billId").hashCode() and 0x7FFFFFFF

    internal fun rembugPre15RequestCode(rembugId: String): Int =
        ("pre15_rmb_$rembugId").hashCode() and 0x7FFFFFFF

    internal fun buildBillPreReminderContent(bill: Bill): Pair<String, String> {
        val purposeLabel = bill.parsedPurpose.label
        val amountPart = if (bill.amount > 0L) " • ${formatRupiah(bill.amount)}" else ""
        val villagePart = if (bill.village.isNotBlank()) " (${bill.village})" else ""
        val cal = Calendar.getInstance().apply { timeInMillis = bill.reminderTimeMillis }
        val timeText = formatTimeHM(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        val title = "15 Menit Lagi ($purposeLabel): ${bill.memberName}"
        val message = "${bill.groupName}$villagePart$amountPart • Pukul $timeText (${formatShortDate(bill.dueDateMillis)})"
        return title to message
    }

    fun scheduleBillReminder(context: Context, bill: Bill, ensureChannels: Boolean = true) {
        if (ensureChannels) ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = bill.id.hashCode() and 0x7FFFFFFF

        if (!bill.reminderEnabled || bill.parsedStatus == BillStatus.PAID || bill.reminderTimeMillis <= 0L) {
            cancelBillReminder(context, bill.id)
            return
        }

        val now = System.currentTimeMillis()
        if (bill.reminderTimeMillis <= now) {
            cancelBillReminder(context, bill.id)
            return
        }

        val purposeLabel = bill.parsedPurpose.label
        val amountPart = if (bill.amount > 0L) " • ${formatRupiah(bill.amount)}" else ""
        val villagePart = if (bill.village.isNotBlank()) " (${bill.village})" else ""
        val title = "Pengingat $purposeLabel: ${bill.memberName}"
        val message = "${bill.groupName}$villagePart$amountPart • Jadwal ${formatShortDate(bill.dueDateMillis)}"
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_BILL)
            putExtra(EXTRA_BILL_ID, bill.id)
            putExtra(EXTRA_PHONE, bill.memberPhone)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_IS_PRE_REMINDER, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (scheduleCompat(alarmManager, bill.reminderTimeMillis, pendingIntent)) {
            synchronized(alarmLock) {
                scheduledBillSignatures[requestCode] = "${bill.reminderTimeMillis}|${title.hashCode()}|${message.hashCode()}"
                val tracked = readCodeSet(context, KEY_BILL_CODES)
                if (tracked.add(requestCode)) writeCodeSet(context, KEY_BILL_CODES, tracked)
            }
        }

        // 15-minute pre-reminder
        val preCode = billPre15RequestCode(bill.id)
        val preTrigger = computePreReminderTriggerMillis(bill.reminderTimeMillis, now)
        if (preTrigger != null) {
            val (preTitle, preMessage) = buildBillPreReminderContent(bill)
            val preIntent = Intent(context, BillReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_BILL)
                putExtra(EXTRA_BILL_ID, bill.id)
                putExtra(EXTRA_PHONE, bill.memberPhone)
                putExtra(EXTRA_TITLE, preTitle)
                putExtra(EXTRA_MESSAGE, preMessage)
                putExtra(EXTRA_IS_PRE_REMINDER, true)
            }
            val prePendingIntent = PendingIntent.getBroadcast(
                context,
                preCode,
                preIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (scheduleCompat(alarmManager, preTrigger, prePendingIntent)) {
                synchronized(alarmLock) {
                    scheduledBillPre15Signatures[preCode] = "$preTrigger|${preTitle.hashCode()}|${preMessage.hashCode()}"
                    val trackedPre = readCodeSet(context, KEY_BILL_PRE15_CODES)
                    if (trackedPre.add(preCode)) writeCodeSet(context, KEY_BILL_PRE15_CODES, trackedPre)
                }
            }
        } else {
            cancelByRequestCode(context, alarmManager, preCode)
            synchronized(alarmLock) {
                scheduledBillPre15Signatures.remove(preCode)
                val trackedPre = readCodeSet(context, KEY_BILL_PRE15_CODES)
                if (trackedPre.remove(preCode)) writeCodeSet(context, KEY_BILL_PRE15_CODES, trackedPre)
            }
        }
    }

    fun scheduleSnoozeReminder(
        context: Context,
        billId: String?,
        type: String,
        title: String,
        message: String,
        delayMinutes: Int,
        phone: String = ""
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + (delayMinutes.coerceIn(1, 120) * 60_000L)
        val requestCode = ("snooze_${billId ?: title}").hashCode() and 0x7FFFFFFF
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, type)
            if (!billId.isNullOrBlank()) putExtra(EXTRA_BILL_ID, billId)
            if (phone.isNotBlank()) putExtra(EXTRA_PHONE, phone)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleCompat(alarmManager, triggerAt, pendingIntent)
    }

    fun cancelBillReminder(context: Context, billId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = billId.hashCode() and 0x7FFFFFFF
        val preCode = billPre15RequestCode(billId)
        cancelByRequestCode(context, alarmManager, requestCode)
        cancelByRequestCode(context, alarmManager, preCode)
        synchronized(alarmLock) {
            scheduledBillSignatures.remove(requestCode)
            scheduledBillPre15Signatures.remove(preCode)
            val tracked = readCodeSet(context, KEY_BILL_CODES)
            if (tracked.remove(requestCode)) writeCodeSet(context, KEY_BILL_CODES, tracked)
            val trackedPre = readCodeSet(context, KEY_BILL_PRE15_CODES)
            if (trackedPre.remove(preCode)) writeCodeSet(context, KEY_BILL_PRE15_CODES, trackedPre)
        }
    }

    fun syncUpcomingBillAlarms(context: Context, bills: List<Bill>) {
        ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        resetOrphanedAlarmsOnceIfNeeded(context, alarmManager)

        val now = System.currentTimeMillis()
        val desiredBills = bills
            .filter { it.reminderEnabled && it.parsedStatus != BillStatus.PAID && it.reminderTimeMillis > now }
            .sortedBy { it.reminderTimeMillis }
            .take(MAX_BILL_ALARMS)
        val desiredCodes = desiredBills.map { it.id.hashCode() and 0x7FFFFFFF }.toSet()
        val desiredPreItems = desiredBills.mapNotNull { bill ->
            val preTrigger = computePreReminderTriggerMillis(bill.reminderTimeMillis, now)
            if (preTrigger != null) Triple(bill, billPre15RequestCode(bill.id), preTrigger) else null
        }
        val desiredPreCodes = desiredPreItems.map { it.second }.toSet()

        val previousTracked = readCodeSet(context, KEY_BILL_CODES)
        val staleCodes = previousTracked - desiredCodes
        staleCodes.forEach { code ->
            cancelByRequestCode(context, alarmManager, code)
            synchronized(alarmLock) { scheduledBillSignatures.remove(code) }
        }
        val previousPreTracked = readCodeSet(context, KEY_BILL_PRE15_CODES)
        val stalePreCodes = previousPreTracked - desiredPreCodes
        stalePreCodes.forEach { code ->
            cancelByRequestCode(context, alarmManager, code)
            synchronized(alarmLock) { scheduledBillPre15Signatures.remove(code) }
        }
        bills.forEach { bill ->
            val code = bill.id.hashCode() and 0x7FFFFFFF
            if (code !in desiredCodes && code !in staleCodes) {
                cancelByRequestCode(context, alarmManager, code)
                synchronized(alarmLock) { scheduledBillSignatures.remove(code) }
            }
            val preCode = billPre15RequestCode(bill.id)
            if (preCode !in desiredPreCodes && preCode !in stalePreCodes) {
                cancelByRequestCode(context, alarmManager, preCode)
                synchronized(alarmLock) { scheduledBillPre15Signatures.remove(preCode) }
            }
        }

        val activeCodes = mutableSetOf<Int>()
        for (bill in desiredBills) {
            val code = bill.id.hashCode() and 0x7FFFFFFF
            val purposeLabel = bill.parsedPurpose.label
            val amountPart = if (bill.amount > 0L) " • ${formatRupiah(bill.amount)}" else ""
            val villagePart = if (bill.village.isNotBlank()) " (${bill.village})" else ""
            val title = "Pengingat $purposeLabel: ${bill.memberName}"
            val message = "${bill.groupName}$villagePart$amountPart • Jadwal ${formatShortDate(bill.dueDateMillis)}"
            val sig = "${bill.reminderTimeMillis}|${title.hashCode()}|${message.hashCode()}"
            val unchanged = synchronized(alarmLock) { scheduledBillSignatures[code] == sig }
            if (unchanged) {
                activeCodes.add(code)
                continue
            }
            val intent = Intent(context, BillReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_BILL)
                putExtra(EXTRA_BILL_ID, bill.id)
                putExtra(EXTRA_PHONE, bill.memberPhone)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_MESSAGE, message)
                putExtra(EXTRA_IS_PRE_REMINDER, false)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (scheduleCompat(alarmManager, bill.reminderTimeMillis, pendingIntent)) {
                activeCodes.add(code)
                synchronized(alarmLock) { scheduledBillSignatures[code] = sig }
            } else {
                // Stop trying further alarms if OS alarm limit is already saturated
                break
            }
        }
        writeCodeSet(context, KEY_BILL_CODES, activeCodes)

        val activePreCodes = mutableSetOf<Int>()
        for ((bill, preCode, preTrigger) in desiredPreItems) {
            val (preTitle, preMessage) = buildBillPreReminderContent(bill)
            val preSig = "$preTrigger|${preTitle.hashCode()}|${preMessage.hashCode()}"
            val unchanged = synchronized(alarmLock) { scheduledBillPre15Signatures[preCode] == preSig }
            if (unchanged) {
                activePreCodes.add(preCode)
                continue
            }
            val preIntent = Intent(context, BillReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_BILL)
                putExtra(EXTRA_BILL_ID, bill.id)
                putExtra(EXTRA_PHONE, bill.memberPhone)
                putExtra(EXTRA_TITLE, preTitle)
                putExtra(EXTRA_MESSAGE, preMessage)
                putExtra(EXTRA_IS_PRE_REMINDER, true)
            }
            val prePendingIntent = PendingIntent.getBroadcast(
                context,
                preCode,
                preIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (scheduleCompat(alarmManager, preTrigger, prePendingIntent)) {
                activePreCodes.add(preCode)
                synchronized(alarmLock) { scheduledBillPre15Signatures[preCode] = preSig }
            } else {
                break
            }
        }
        writeCodeSet(context, KEY_BILL_PRE15_CODES, activePreCodes)
    }

    /**
     * Schedules Admin-only 30-minute advance reminder alarms so Admin can follow up
     * and remind team members beforehand. Strictly capped at MAX_ADMIN_ADVANCE_ALARMS
     * and automatically cleared when switching to a non-Admin account.
     */
    fun syncAdminAdvanceBillAlarms(context: Context, bills: List<Bill>, isAdmin: Boolean) {
        if (!isAdmin) {
            clearAllAdminAdvanceAlarms(context, bills)
            return
        }
        ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        resetOrphanedAlarmsOnceIfNeeded(context, alarmManager)

        val now = System.currentTimeMillis()
        val desiredItems = bills
            .filter { it.reminderEnabled && it.parsedStatus != BillStatus.PAID }
            .mapNotNull { bill ->
                val baseTime = if (bill.reminderTimeMillis > 0L) bill.reminderTimeMillis else bill.dueDateMillis
                val advanceTrigger = baseTime - ADMIN_ADVANCE_OFFSET_MS
                if (advanceTrigger > now) {
                    val code = ("adv30_${bill.id}").hashCode() and 0x7FFFFFFF
                    Triple(bill, code, advanceTrigger)
                } else {
                    null
                }
            }
            .sortedBy { it.third }
            .take(MAX_ADMIN_ADVANCE_ALARMS)
        val desiredCodes = desiredItems.map { it.second }.toSet()

        val previousTracked = readCodeSet(context, KEY_ADMIN_ADVANCE_CODES)
        val staleCodes = previousTracked - desiredCodes
        staleCodes.forEach { code ->
            cancelByRequestCode(context, alarmManager, code)
            synchronized(alarmLock) { scheduledAdminAdvanceSignatures.remove(code) }
        }
        bills.forEach { bill ->
            val code = ("adv30_${bill.id}").hashCode() and 0x7FFFFFFF
            if (code !in desiredCodes && code !in staleCodes) {
                cancelByRequestCode(context, alarmManager, code)
                synchronized(alarmLock) { scheduledAdminAdvanceSignatures.remove(code) }
            }
        }

        val activeCodes = mutableSetOf<Int>()
        for ((bill, code, triggerAt) in desiredItems) {
            val purposeLabel = bill.parsedPurpose.label
            val amountPart = if (bill.amount > 0L) " • ${formatRupiah(bill.amount)}" else ""
            val villagePart = if (bill.village.isNotBlank()) " (${bill.village})" else ""
            val creatorPart = if (bill.createdBy.isNotBlank()) " • Petugas: ${bill.createdBy}" else ""
            val title = "30 Menit Lagi ($purposeLabel): ${bill.memberName}"
            val message = "Segera ingatkan terlebih dahulu • ${bill.groupName}$villagePart$amountPart$creatorPart"
            val sig = "$triggerAt|${title.hashCode()}|${message.hashCode()}"
            val unchanged = synchronized(alarmLock) { scheduledAdminAdvanceSignatures[code] == sig }
            if (unchanged) {
                activeCodes.add(code)
                continue
            }
            val intent = Intent(context, BillReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_ADMIN_ADVANCE)
                putExtra(EXTRA_BILL_ID, bill.id)
                putExtra(EXTRA_PHONE, bill.memberPhone)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_MESSAGE, message)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (scheduleCompat(alarmManager, triggerAt, pendingIntent)) {
                activeCodes.add(code)
                synchronized(alarmLock) { scheduledAdminAdvanceSignatures[code] = sig }
            } else {
                break
            }
        }
        writeCodeSet(context, KEY_ADMIN_ADVANCE_CODES, activeCodes)
    }

    fun clearAllAdminAdvanceAlarms(context: Context, bills: List<Bill> = emptyList()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val tracked = readCodeSet(context, KEY_ADMIN_ADVANCE_CODES)
        tracked.forEach { code -> cancelByRequestCode(context, alarmManager, code) }
        bills.forEach { bill ->
            val code = ("adv30_${bill.id}").hashCode() and 0x7FFFFFFF
            cancelByRequestCode(context, alarmManager, code)
        }
        synchronized(alarmLock) {
            scheduledAdminAdvanceSignatures.clear()
        }
        writeCodeSet(context, KEY_ADMIN_ADVANCE_CODES, emptySet())
    }

    fun clearAllBillAlarms(context: Context, bills: List<Bill> = emptyList()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val tracked = readCodeSet(context, KEY_BILL_CODES)
        tracked.forEach { code -> cancelByRequestCode(context, alarmManager, code) }
        val trackedPre = readCodeSet(context, KEY_BILL_PRE15_CODES)
        trackedPre.forEach { code -> cancelByRequestCode(context, alarmManager, code) }
        bills.forEach { bill ->
            val code = bill.id.hashCode() and 0x7FFFFFFF
            cancelByRequestCode(context, alarmManager, code)
            cancelByRequestCode(context, alarmManager, billPre15RequestCode(bill.id))
        }
        synchronized(alarmLock) {
            scheduledBillSignatures.clear()
            scheduledBillPre15Signatures.clear()
        }
        writeCodeSet(context, KEY_BILL_CODES, emptySet())
        writeCodeSet(context, KEY_BILL_PRE15_CODES, emptySet())
    }

    fun clearAllAccountNotificationsAndAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        clearAllBillAlarms(context)
        clearAllAdminAdvanceAlarms(context)
        clearAllRembugAlarms(context)
        cancelByRequestCode(context, alarmManager, DAILY_SUMMARY_REQUEST_CODE)
        cancelByRequestCode(context, alarmManager, DAILY_SUMMARY_PRE15_REQUEST_CODE)
        runCatching { NotificationManagerCompat.from(context).cancelAll() }
    }

    /**
     * Schedules battery-friendly, network-constrained, Doze-resilient background sync
     * (DATA JADWAL & DATA CHAT) via Jetpack WorkManager.
     * Also clears any leftover legacy AlarmManager sync alarm on upgraded installs.
     */
    fun scheduleNextBackgroundSync(context: Context, delayMinutes: Long? = null) {
        cancelLegacyBackgroundSyncAlarm(context)
        val chosenMinutes = delayMinutes ?: AppPrefsStore.ensureLoaded(context).bgSyncIntervalMinutes
        if (chosenMinutes in 1L..14L) {
            // Short one-off delay (e.g. post-boot catch-up) + keep periodic WorkManager alive
            BackgroundSyncWorker.enqueueImmediateSync(context, initialDelayMinutes = chosenMinutes)
            BackgroundSyncWorker.schedulePeriodicSync(context)
        } else {
            BackgroundSyncWorker.schedulePeriodicSync(context, chosenMinutes)
        }
    }

    fun cancelBackgroundSync(context: Context) {
        cancelLegacyBackgroundSyncAlarm(context)
        BackgroundSyncWorker.cancelAllSyncWork(context)
    }

    internal fun cancelLegacyBackgroundSyncAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BackgroundSyncReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            context,
            BACKGROUND_SYNC_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            runCatching {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }

    private fun buildRembugNotificationContent(rembug: Rembug): Pair<String, String> {
        val locationPart = if (rembug.location.isNotBlank()) " di ${rembug.location}" else ""
        val title = "Pengingat Rembug: ${rembug.name}"
        val message = if (isDailyRembug(rembug.meetingDay)) {
            "Pengingat harian pukul ${rembug.meetingTime}$locationPart. Pastikan jadwal & tagihan anggota sudah siap."
        } else {
            "Hari ${rembug.meetingDay} pukul ${rembug.meetingTime}$locationPart. Pastikan tagihan anggota sudah siap."
        }
        return title to message
    }

    internal fun buildRembugPreReminderContent(rembug: Rembug): Pair<String, String> {
        val locationPart = if (rembug.location.isNotBlank()) " di ${rembug.location}" else ""
        val title = "15 Menit Lagi (Rembug): ${rembug.name}"
        val message = if (isDailyRembug(rembug.meetingDay)) {
            "Pengingat harian pukul ${rembug.meetingTime}$locationPart dalam 15 menit. Pastikan jadwal & tagihan anggota sudah siap."
        } else {
            "Hari ${rembug.meetingDay} pukul ${rembug.meetingTime}$locationPart dalam 15 menit. Pastikan tagihan anggota sudah siap."
        }
        return title to message
    }

    internal fun buildDailySummaryPreReminderContent(
        hour: Int,
        minute: Int,
        pendingCount: Int,
        overdueCount: Int
    ): Pair<String, String> {
        val timeText = formatTimeHM(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        val title = "15 Menit Lagi: Ringkasan Harian Kramat Inget"
        val message = "Ringkasan harian pukul $timeText: ada $pendingCount pengingat aktif ($overdueCount lewat tempo)."
        return title to message
    }

    fun scheduleRembugReminder(context: Context, rembug: Rembug, ensureChannels: Boolean = true) {
        if (ensureChannels) ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = ("rmb_${rembug.id}").hashCode() and 0x7FFFFFFF
        if (!rembug.reminderEnabled) {
            cancelRembugReminder(context, rembug.id)
            return
        }
        val triggerMillis = computeNextRembugMeetingMillis(rembug.meetingDay, rembug.meetingTime)
        val (title, message) = buildRembugNotificationContent(rembug)
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_REMBUG)
            putExtra(EXTRA_REMBUG_ID, rembug.id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_IS_PRE_REMINDER, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (scheduleCompat(alarmManager, triggerMillis, pendingIntent)) {
            synchronized(alarmLock) {
                scheduledRembugSignatures[requestCode] = "$triggerMillis|${title.hashCode()}|${message.hashCode()}"
                val tracked = readCodeSet(context, KEY_REMBUG_CODES)
                if (tracked.add(requestCode)) writeCodeSet(context, KEY_REMBUG_CODES, tracked)
            }
        }

        // 15-minute pre-reminder
        val preCode = rembugPre15RequestCode(rembug.id)
        val preTrigger = computePreReminderTriggerMillis(triggerMillis)
        if (preTrigger != null) {
            val (preTitle, preMessage) = buildRembugPreReminderContent(rembug)
            val preIntent = Intent(context, BillReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_REMBUG)
                putExtra(EXTRA_REMBUG_ID, rembug.id)
                putExtra(EXTRA_TITLE, preTitle)
                putExtra(EXTRA_MESSAGE, preMessage)
                putExtra(EXTRA_IS_PRE_REMINDER, true)
            }
            val prePendingIntent = PendingIntent.getBroadcast(
                context,
                preCode,
                preIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (scheduleCompat(alarmManager, preTrigger, prePendingIntent)) {
                synchronized(alarmLock) {
                    scheduledRembugPre15Signatures[preCode] = "$preTrigger|${preTitle.hashCode()}|${preMessage.hashCode()}"
                    val trackedPre = readCodeSet(context, KEY_REMBUG_PRE15_CODES)
                    if (trackedPre.add(preCode)) writeCodeSet(context, KEY_REMBUG_PRE15_CODES, trackedPre)
                }
            }
        } else {
            cancelByRequestCode(context, alarmManager, preCode)
            synchronized(alarmLock) {
                scheduledRembugPre15Signatures.remove(preCode)
                val trackedPre = readCodeSet(context, KEY_REMBUG_PRE15_CODES)
                if (trackedPre.remove(preCode)) writeCodeSet(context, KEY_REMBUG_PRE15_CODES, trackedPre)
            }
        }
    }

    fun cancelRembugReminder(context: Context, rembugId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = ("rmb_$rembugId").hashCode() and 0x7FFFFFFF
        val preCode = rembugPre15RequestCode(rembugId)
        cancelByRequestCode(context, alarmManager, requestCode)
        cancelByRequestCode(context, alarmManager, preCode)
        synchronized(alarmLock) {
            scheduledRembugSignatures.remove(requestCode)
            scheduledRembugPre15Signatures.remove(preCode)
            val tracked = readCodeSet(context, KEY_REMBUG_CODES)
            if (tracked.remove(requestCode)) writeCodeSet(context, KEY_REMBUG_CODES, tracked)
            val trackedPre = readCodeSet(context, KEY_REMBUG_PRE15_CODES)
            if (trackedPre.remove(preCode)) writeCodeSet(context, KEY_REMBUG_PRE15_CODES, trackedPre)
        }
    }

    fun syncRembugAlarms(context: Context, rembugList: List<Rembug>) {
        ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        resetOrphanedAlarmsOnceIfNeeded(context, alarmManager)

        val now = System.currentTimeMillis()
        val desiredItems = rembugList
            .filter { it.reminderEnabled }
            .map { rembug ->
                val triggerMillis = computeNextRembugMeetingMillis(rembug.meetingDay, rembug.meetingTime, now)
                Triple(rembug, ("rmb_${rembug.id}").hashCode() and 0x7FFFFFFF, triggerMillis)
            }
            .sortedBy { it.third }
            .take(MAX_REMBUG_ALARMS)
        val desiredCodes = desiredItems.map { it.second }.toSet()
        val desiredPreItems = desiredItems.mapNotNull { (rembug, _, triggerMillis) ->
            val preTrigger = computePreReminderTriggerMillis(triggerMillis, now)
            if (preTrigger != null) Triple(rembug, rembugPre15RequestCode(rembug.id), preTrigger) else null
        }
        val desiredPreCodes = desiredPreItems.map { it.second }.toSet()

        val previousTracked = readCodeSet(context, KEY_REMBUG_CODES)
        val staleCodes = previousTracked - desiredCodes
        staleCodes.forEach { code ->
            cancelByRequestCode(context, alarmManager, code)
            synchronized(alarmLock) { scheduledRembugSignatures.remove(code) }
        }
        val previousPreTracked = readCodeSet(context, KEY_REMBUG_PRE15_CODES)
        val stalePreCodes = previousPreTracked - desiredPreCodes
        stalePreCodes.forEach { code ->
            cancelByRequestCode(context, alarmManager, code)
            synchronized(alarmLock) { scheduledRembugPre15Signatures.remove(code) }
        }
        rembugList.forEach { rembug ->
            val code = ("rmb_${rembug.id}").hashCode() and 0x7FFFFFFF
            if (code !in desiredCodes && code !in staleCodes) {
                cancelByRequestCode(context, alarmManager, code)
                synchronized(alarmLock) { scheduledRembugSignatures.remove(code) }
            }
            val preCode = rembugPre15RequestCode(rembug.id)
            if (preCode !in desiredPreCodes && preCode !in stalePreCodes) {
                cancelByRequestCode(context, alarmManager, preCode)
                synchronized(alarmLock) { scheduledRembugPre15Signatures.remove(preCode) }
            }
        }

        val activeCodes = mutableSetOf<Int>()
        for ((rembug, code, triggerMillis) in desiredItems) {
            val (title, message) = buildRembugNotificationContent(rembug)
            val sig = "$triggerMillis|${title.hashCode()}|${message.hashCode()}"
            val unchanged = synchronized(alarmLock) { scheduledRembugSignatures[code] == sig }
            if (unchanged) {
                activeCodes.add(code)
                continue
            }
            val intent = Intent(context, BillReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_REMBUG)
                putExtra(EXTRA_REMBUG_ID, rembug.id)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_MESSAGE, message)
                putExtra(EXTRA_IS_PRE_REMINDER, false)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (scheduleCompat(alarmManager, triggerMillis, pendingIntent)) {
                activeCodes.add(code)
                synchronized(alarmLock) { scheduledRembugSignatures[code] = sig }
            } else {
                // Stop trying further alarms if OS alarm limit is already saturated
                break
            }
        }
        writeCodeSet(context, KEY_REMBUG_CODES, activeCodes)

        val activePreCodes = mutableSetOf<Int>()
        for ((rembug, preCode, preTrigger) in desiredPreItems) {
            val (preTitle, preMessage) = buildRembugPreReminderContent(rembug)
            val preSig = "$preTrigger|${preTitle.hashCode()}|${preMessage.hashCode()}"
            val unchanged = synchronized(alarmLock) { scheduledRembugPre15Signatures[preCode] == preSig }
            if (unchanged) {
                activePreCodes.add(preCode)
                continue
            }
            val preIntent = Intent(context, BillReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_REMBUG)
                putExtra(EXTRA_REMBUG_ID, rembug.id)
                putExtra(EXTRA_TITLE, preTitle)
                putExtra(EXTRA_MESSAGE, preMessage)
                putExtra(EXTRA_IS_PRE_REMINDER, true)
            }
            val prePendingIntent = PendingIntent.getBroadcast(
                context,
                preCode,
                preIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (scheduleCompat(alarmManager, preTrigger, prePendingIntent)) {
                activePreCodes.add(preCode)
                synchronized(alarmLock) { scheduledRembugPre15Signatures[preCode] = preSig }
            } else {
                break
            }
        }
        writeCodeSet(context, KEY_REMBUG_PRE15_CODES, activePreCodes)
    }

    fun clearAllRembugAlarms(context: Context, rembugList: List<Rembug> = emptyList()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val tracked = readCodeSet(context, KEY_REMBUG_CODES)
        tracked.forEach { code -> cancelByRequestCode(context, alarmManager, code) }
        val trackedPre = readCodeSet(context, KEY_REMBUG_PRE15_CODES)
        trackedPre.forEach { code -> cancelByRequestCode(context, alarmManager, code) }
        rembugList.forEach { r ->
            val code = ("rmb_${r.id}").hashCode() and 0x7FFFFFFF
            cancelByRequestCode(context, alarmManager, code)
            cancelByRequestCode(context, alarmManager, rembugPre15RequestCode(r.id))
        }
        synchronized(alarmLock) {
            scheduledRembugSignatures.clear()
            scheduledRembugPre15Signatures.clear()
        }
        writeCodeSet(context, KEY_REMBUG_CODES, emptySet())
        writeCodeSet(context, KEY_REMBUG_PRE15_CODES, emptySet())
    }

    fun scheduleDailySummary(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        pendingCount: Int,
        overdueCount: Int
    ) {
        ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_SUMMARY)
            putExtra(EXTRA_TITLE, "Ringkasan Harian Kramat Inget")
            putExtra(
                EXTRA_MESSAGE,
                "Ada $pendingCount pengingat aktif ($overdueCount lewat tempo) yang siap ditindaklanjuti hari ini."
            )
            putExtra(EXTRA_IS_PRE_REMINDER, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_SUMMARY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (preTitle, preMessage) = buildDailySummaryPreReminderContent(hour, minute, pendingCount, overdueCount)
        val preIntent = Intent(context, BillReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_SUMMARY)
            putExtra(EXTRA_TITLE, preTitle)
            putExtra(EXTRA_MESSAGE, preMessage)
            putExtra(EXTRA_IS_PRE_REMINDER, true)
        }
        val prePendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_SUMMARY_PRE15_REQUEST_CODE,
            preIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            alarmManager.cancel(prePendingIntent)
            return
        }

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed to schedule daily summary alarm", err)
        }

        val preCal = Calendar.getInstance().apply {
            timeInMillis = cal.timeInMillis - PRE_REMINDER_OFFSET_MS
            while (timeInMillis <= now) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                preCal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                prePendingIntent
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed to schedule daily summary pre-15 alarm", err)
        }
    }

    private fun scheduleCompat(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied, falling back to setAndAllowWhileIdle", e)
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                true
            } catch (e2: IllegalStateException) {
                Log.w(TAG, "Concurrent alarm limit reached during fallback", e2)
                false
            }
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Concurrent alarm limit reached", e)
            false
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        message: String,
        openBillId: String? = null,
        type: String = TYPE_BILL,
        forceStyle: NotificationDisplayStyle? = null,
        phone: String = ""
    ): Boolean {
        val prefs = NotificationPrefsStore.ensureLoaded(context)
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) return false

        val style = forceStyle ?: prefs.displayStyle
        val resolvedChannelId = resolveDynamicChannelId(channelId, prefs)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!openBillId.isNullOrBlank()) {
                putExtra(EXTRA_OPEN_BILL_ID, openBillId)
            }
            if (type == TYPE_CHAT) {
                putExtra(EXTRA_OPEN_CHAT, true)
            }
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isUrgentPush = type == TYPE_ADMIN_INCOMING || type == TYPE_CHAT || type == TYPE_ADMIN_ADVANCE
        val priority = when {
            style == NotificationDisplayStyle.FULL_SCREEN -> NotificationCompat.PRIORITY_MAX
            isUrgentPush -> NotificationCompat.PRIORITY_HIGH
            channelId == CHANNEL_SUMMARY_ID -> NotificationCompat.PRIORITY_DEFAULT
            prefs.headsUpEnabled -> NotificationCompat.PRIORITY_HIGH
            else -> NotificationCompat.PRIORITY_DEFAULT
        }
        val category = when {
            style == NotificationDisplayStyle.FULL_SCREEN -> NotificationCompat.CATEGORY_ALARM
            type == TYPE_CHAT -> NotificationCompat.CATEGORY_MESSAGE
            type == TYPE_ADMIN_INCOMING || type == TYPE_ADMIN_ADVANCE -> NotificationCompat.CATEGORY_EVENT
            else -> NotificationCompat.CATEGORY_REMINDER
        }
        val nowMs = System.currentTimeMillis()

        val builder = NotificationCompat.Builder(context, resolvedChannelId)
            .setSmallIcon(R.drawable.ic_notif_bell)
            .setContentTitle(title)
            .setContentText(message)
            .setTicker(title)
            .setWhen(nowMs)
            .setShowWhen(true)
            .setOnlyAlertOnce(false)
            .setCategory(category)
            .setPriority(priority)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setVisibility(
                if (prefs.showOnLockScreen) NotificationCompat.VISIBILITY_PUBLIC
                else NotificationCompat.VISIBILITY_PRIVATE
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)

        // Sound compatibility for pre-Oreo devices (Oreo+ uses NotificationChannel)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            val uri = NotificationPrefsStore.resolveSoundUri(context, prefs)
            builder.setSound(uri)
            if (prefs.vibrateEnabled) {
                builder.setVibrate(longArrayOf(0L, 280L, 180L, 280L))
            }
        }

        when (style) {
            NotificationDisplayStyle.SHORT -> {
                builder.setSubText("Kramat Inget")
            }
            NotificationDisplayStyle.DETAILED -> {
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(message))
                if (type != TYPE_CHAT) {
                    addQuickActions(context, builder, notificationId, openBillId, type, title, message, prefs)
                }
            }
            NotificationDisplayStyle.FULL_SCREEN -> {
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(message))
                if (type != TYPE_CHAT) {
                    addQuickActions(context, builder, notificationId, openBillId, type, title, message, prefs)
                }
                if (NotificationPrefsStore.canUseFullScreenIntent(context)) {
                    val fullIntent = Intent(context, FullScreenReminderActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
                        putExtra(FullScreenReminderActivity.EXTRA_NOTIF_ID, notificationId)
                        putExtra(FullScreenReminderActivity.EXTRA_PHONE, phone)
                        putExtra(EXTRA_TYPE, type)
                        putExtra(EXTRA_TITLE, title)
                        putExtra(EXTRA_MESSAGE, message)
                        if (!openBillId.isNullOrBlank()) putExtra(EXTRA_BILL_ID, openBillId)
                    }
                    val fullPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 10_000,
                        fullIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.setFullScreenIntent(fullPendingIntent, true)
                }
            }
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission missing", e)
            false
        }
    }

    private fun addQuickActions(
        context: Context,
        builder: NotificationCompat.Builder,
        notificationId: Int,
        billId: String?,
        type: String,
        title: String,
        message: String,
        prefs: NotificationPrefs
    ) {
        val snoozeIntent = Intent(context, BillReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_NOTIF_ID, notificationId)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            if (!billId.isNullOrBlank()) putExtra(EXTRA_BILL_ID, billId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notificationId + 20_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(R.drawable.ic_notif_bell, "Tunda ${prefs.snoozeMinutes} mnt", snoozePending)

        if (!billId.isNullOrBlank()) {
            val doneIntent = Intent(context, BillReminderReceiver::class.java).apply {
                action = ACTION_MARK_DONE
                putExtra(EXTRA_NOTIF_ID, notificationId)
                putExtra(EXTRA_BILL_ID, billId)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                notificationId + 30_000,
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_notif_bell, "Selesai", donePending)
        }
    }

    fun launchFullScreenPreview(context: Context, title: String = "Uji Coba Pengingat Full Layar") {
        val intent = Intent(context, FullScreenReminderActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(FullScreenReminderActivity.EXTRA_NOTIF_ID, 800_999)
            putExtra(FullScreenReminderActivity.EXTRA_IS_PREVIEW, true)
            putExtra(EXTRA_TYPE, TYPE_BILL)
            putExtra(EXTRA_TITLE, title)
            putExtra(
                EXTRA_MESSAGE,
                "Ini contoh tampilan notifikasi full layar Aplikasi Kramat Inget lengkap dengan suara, getar, dan tombol Tunda."
            )
        }
        runCatching { context.startActivity(intent) }
    }

    fun showTestNotification(context: Context, pendingCount: Int, rembugCount: Int): Boolean {
        val message = "Notifikasi aktif! Memantau $pendingCount pengingat aktif dan $rembugCount jadwal rembug."
        return showNotification(
            context = context,
            notificationId = 800_001,
            channelId = CHANNEL_BILLS_ID,
            title = "Uji Coba Aplikasi Kramat Inget",
            message = message,
            type = TYPE_BILL
        )
    }

    fun showTestKunjunganNotification(context: Context): Boolean {
        return showNotification(
            context = context,
            notificationId = 800_002,
            channelId = CHANNEL_BILLS_ID,
            title = "Uji Coba Kunjungan Anggota",
            message = "Contoh pengingat kunjungan ke anggota rembug siap muncul sesuai tanggal dan jam yang dipilih.",
            type = TYPE_BILL
        )
    }

    fun showTestRembugNotification(context: Context, rembugName: String = "032.A/STRAWBERRY"): Boolean {
        return showNotification(
            context = context,
            notificationId = 800_003,
            channelId = CHANNEL_REMBUG_ID,
            title = "Uji Coba Jadwal Rembug",
            message = "Pengingat 1 jam sebelum pertemuan rembug $rembugName aktif dan siap berbunyi.",
            type = TYPE_REMBUG
        )
    }

    /**
     * Immediately notifies Admin when new Tagihan or Kunjungan entries arrive from
     * another account/team via DATA JADWAL sync.
     */
    fun showAdminIncomingDataNotification(context: Context, newBills: List<Bill>): Boolean {
        if (newBills.isEmpty()) return false
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) return false
        return if (newBills.size <= 2) {
            var anyShown = false
            newBills.forEach { bill ->
                val purposeLabel = bill.parsedPurpose.label
                val amountPart = if (bill.amount > 0L) " • ${formatRupiah(bill.amount)}" else ""
                val senderPart = bill.createdBy.takeIf { it.isNotBlank() }?.let { "Oleh: $it • " }.orEmpty()
                val title = "$purposeLabel Baru Masuk: ${bill.memberName}"
                val message = "$senderPart${bill.groupName}$amountPart • Jadwal ${formatShortDate(bill.dueDateMillis)}"
                val notifId = ("incoming_${bill.id}").hashCode() and 0x7FFFFFFF
                val shown = showNotification(
                    context = context,
                    notificationId = notifId,
                    channelId = CHANNEL_ADMIN_INCOMING_ID,
                    title = title,
                    message = message,
                    openBillId = bill.id,
                    type = TYPE_ADMIN_INCOMING,
                    forceStyle = NotificationDisplayStyle.DETAILED,
                    phone = bill.memberPhone
                )
                if (shown) anyShown = true
            }
            anyShown
        } else {
            val tagihanCount = newBills.count { it.parsedPurpose == com.example.data.model.BillPurpose.TAGIHAN }
            val kunjunganCount = newBills.count { it.parsedPurpose == com.example.data.model.BillPurpose.KUNJUNGAN }
            val breakdown = listOfNotNull(
                if (tagihanCount > 0) "$tagihanCount Tagihan" else null,
                if (kunjunganCount > 0) "$kunjunganCount Kunjungan" else null
            ).joinToString(" & ").ifBlank { "${newBills.size} Data" }
            val senders = newBills.mapNotNull { it.createdBy.takeIf(String::isNotBlank) }.distinct().take(3)
            val senderInfo = if (senders.isNotEmpty()) "Dari: ${senders.joinToString(", ")}. " else ""
            showNotification(
                context = context,
                notificationId = 801_001,
                channelId = CHANNEL_ADMIN_INCOMING_ID,
                title = "${newBills.size} Data Baru Masuk ($breakdown)",
                message = "${senderInfo}Ketuk untuk memeriksa daftar pengingat terbaru.",
                type = TYPE_ADMIN_INCOMING,
                forceStyle = NotificationDisplayStyle.DETAILED
            )
        }
    }

    /**
     * Notifies the currently active account when new Team Chat messages arrive
     * while the app is closed or running in the background.
     */
    fun showTeamChatNotification(context: Context, unreadMessages: List<TeamChatMessage>): Boolean {
        if (unreadMessages.isEmpty()) return false
        ensureNotificationChannels(context)
        if (!hasNotificationPermission(context)) return false
        val latest = unreadMessages.maxByOrNull { it.createdAtMillis } ?: return false
        val title = if (unreadMessages.size == 1) {
            "Chat Tim • ${latest.senderName}"
        } else {
            "Chat Tim (${unreadMessages.size} pesan baru)"
        }
        val preview = latest.message.replace("\n", " ").trim().take(160)
        val message = if (unreadMessages.size == 1) preview else "${latest.senderName}: $preview"
        return showNotification(
            context = context,
            notificationId = 802_001,
            channelId = CHANNEL_CHAT_ID,
            title = title,
            message = message,
            type = TYPE_CHAT,
            forceStyle = NotificationDisplayStyle.DETAILED
        )
    }

    fun formatWhatsAppPreview(
        template: String = WhatsAppTemplateDefaults.DEFAULT_TEMPLATE,
        petugasName: String = "Kramat Inget"
    ): String {
        val sampleCal = Calendar.getInstance()
        return renderWhatsAppTemplate(
            template = template,
            memberName = "Ibu Siti Aminah",
            purposeLabel = "Tagihan",
            rembugName = "032.A/STRAWBERRY",
            village = "Kramat",
            dateText = formatShortDate(sampleCal.timeInMillis),
            timeText = formatTimeHM(9, 0),
            amount = 150_000L,
            notes = "Mohon disiapkan saat rembug",
            statusText = "menunggu jatuh tempo",
            petugasName = petugasName
        )
    }

    private fun renderWhatsAppTemplate(
        template: String,
        memberName: String,
        purposeLabel: String,
        rembugName: String,
        village: String,
        dateText: String,
        timeText: String,
        amount: Long,
        notes: String,
        statusText: String,
        petugasName: String
    ): String {
        val nominalPlain = if (amount > 0L) formatRupiah(amount) else "-"
        val nominalInfo = if (amount > 0L) " sebesar ${formatRupiah(amount)}" else ""
        val desaInfo = if (village.isNotBlank()) " - Desa $village" else ""
        val catatanInfo = if (notes.isNotBlank()) "Catatan: ${notes.trim()}. " else ""
        return template
            .replace("{nama}", memberName.ifBlank { "Anggota" })
            .replace("{keperluan}", purposeLabel.ifBlank { "Tagihan" })
            .replace("{rembug}", rembugName.ifBlank { "-" })
            .replace("{desa}", village.ifBlank { "-" })
            .replace("{desa_info}", desaInfo)
            .replace("{tanggal}", dateText.ifBlank { "-" })
            .replace("{jam}", timeText.ifBlank { "-" })
            .replace("{nominal}", nominalPlain)
            .replace("{nominal_info}", nominalInfo)
            .replace("{catatan}", notes.ifBlank { "-" })
            .replace("{catatan_info}", catatanInfo)
            .replace("{status}", statusText)
            .replace("{petugas}", petugasName.ifBlank { "Kramat Inget" })
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    fun formatPhoneWithCountryCode(phone: String, countryCode: String): String {
        val cc = countryCode.filter(Char::isDigit).ifBlank { "62" }
        val digits = phone.filter(Char::isDigit)
        return when {
            digits.isEmpty() -> ""
            digits.startsWith("0") -> cc + digits.drop(1)
            digits.startsWith(cc) -> digits
            digits.startsWith("8") -> cc + digits
            else -> digits
        }
    }

    fun pickDefaultWhatsAppSituation(bill: Bill): WhatsAppSituation {
        val status = bill.effectiveStatus()
        return when {
            status == BillStatus.PAID -> WhatsAppSituation.LUNAS
            bill.promiseCount > 0 && bill.promiseDateMillis != null -> WhatsAppSituation.JANJI_BAYAR
            status == BillStatus.OVERDUE -> WhatsAppSituation.LEWAT_TEMPO
            bill.isDueToday() -> WhatsAppSituation.HARI_INI
            else -> WhatsAppSituation.RAMAH
        }
    }

    fun formatWhatsAppForSituation(
        context: Context,
        bill: Bill,
        situation: WhatsAppSituation,
        petugasName: String = ""
    ): String {
        val appPrefs = AppPrefsStore.ensureLoaded(context)
        val cal = Calendar.getInstance().apply { timeInMillis = bill.dueDateMillis }
        val statusText = when (bill.effectiveStatus()) {
            BillStatus.OVERDUE -> "melewati jatuh tempo"
            BillStatus.PENDING -> "dijadwalkan"
            BillStatus.PAID -> "telah selesai"
        }
        val sender = petugasName.ifBlank {
            bill.createdBy.ifBlank { appPrefs.waTeamName }
        }
        val resolvedNotes = if (situation == WhatsAppSituation.JANJI_BAYAR && bill.promiseNote.isNotBlank()) {
            bill.promiseNote
        } else {
            bill.notes
        }
        return renderWhatsAppTemplate(
            template = situation.defaultTemplate,
            memberName = bill.memberName,
            purposeLabel = bill.parsedPurpose.label,
            rembugName = bill.groupName,
            village = bill.village,
            dateText = formatShortDate(bill.dueDateMillis),
            timeText = formatTimeHM(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)),
            amount = bill.amount,
            notes = resolvedNotes,
            statusText = statusText,
            petugasName = sender
        )
    }

    fun openWhatsAppForSituation(
        context: Context,
        bill: Bill,
        situation: WhatsAppSituation,
        petugasName: String = ""
    ): Boolean {
        val message = formatWhatsAppForSituation(context, bill, situation, petugasName)
        return openWhatsAppDirect(context, bill.memberPhone, message)
    }

    fun openWhatsAppReminder(
        context: Context,
        bill: Bill,
        petugasName: String = ""
    ): Boolean {
        val appPrefs = AppPrefsStore.ensureLoaded(context)
        val cal = Calendar.getInstance().apply { timeInMillis = bill.dueDateMillis }
        val statusText = when (bill.effectiveStatus()) {
            BillStatus.OVERDUE -> "melewati jatuh tempo"
            BillStatus.PENDING -> "dijadwalkan"
            BillStatus.PAID -> "telah selesai"
        }
        val sender = petugasName.ifBlank {
            bill.createdBy.ifBlank { appPrefs.waTeamName }
        }
        val message = renderWhatsAppTemplate(
            template = appPrefs.waTemplate,
            memberName = bill.memberName,
            purposeLabel = bill.parsedPurpose.label,
            rembugName = bill.groupName,
            village = bill.village,
            dateText = formatShortDate(bill.dueDateMillis),
            timeText = formatTimeHM(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)),
            amount = bill.amount,
            notes = bill.notes,
            statusText = statusText,
            petugasName = sender
        )
        return openWhatsAppDirect(context, bill.memberPhone, message)
    }

    fun openWhatsAppDirect(context: Context, phone: String, message: String): Boolean {
        val appPrefs = AppPrefsStore.ensureLoaded(context)
        val waPhone = formatPhoneWithCountryCode(phone, appPrefs.waCountryCode)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (waPhone.length >= 8) {
            Uri.parse("https://wa.me/$waPhone?text=$encoded")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encoded")
        }
        val targetPackage = when (appPrefs.waAppOption) {
            WhatsAppAppOption.WHATSAPP -> appPrefs.waAppOption.packageName
            WhatsAppAppOption.WHATSAPP_BUSINESS -> appPrefs.waAppOption.packageName
            WhatsAppAppOption.AUTO -> null
        }

        if (targetPackage != null) {
            val targetedIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(targetPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(targetedIntent); true }.getOrDefault(false)) {
                return true
            }
        }

        val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallbackIntent); true }.getOrDefault(false)
    }

    fun dialMember(context: Context, phone: String) {
        val digits = phone.filter { it.isDigit() || it == '+' }
        if (digits.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
