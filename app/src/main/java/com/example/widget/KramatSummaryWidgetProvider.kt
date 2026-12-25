package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.MainActivity
import com.example.R
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.local.TagihKuDatabase
import com.example.data.model.AccountRole
import com.example.data.model.Bill
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.Rembug
import com.example.data.model.computeNextRembugMeetingMillis
import com.example.data.model.formatRupiah
import com.example.data.model.formatShortDate
import com.example.notifications.BackgroundSyncWorker
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetSummaryData(
    val activeAccountLabel: String,
    val todayCount: Int,
    val overdueCount: Int,
    val totalActiveCount: Int,
    val nextRembugName: String,
    val nextRembugSchedule: String,
    val updatedAtText: String,
    val outstandingAmountText: String = "Rp 0",
    val activeCountLabel: String = "0 aktif"
)

/**
 * Returns only active (unpaid, non-placeholder) reminders that belong to the given account.
 * When [activeAccountName] is null, no account scoping is applied (used for legacy/general tests).
 * When [activeAccountName] is blank, returns an empty list (no logged-in account).
 */
fun filterWidgetBillsForAccount(
    bills: List<Bill>,
    activeAccountName: String?,
    nowMillis: Long = System.currentTimeMillis()
): List<Bill> {
    if (activeAccountName != null && activeAccountName.isBlank()) {
        return emptyList()
    }
    val targetOwner = activeAccountName?.trim().orEmpty()
    return bills.filter { bill ->
        val isPlaceholderWaiting = bill.parsedSource == BillSource.SPREADSHEET &&
            bill.id.startsWith("gs_") &&
            bill.createdBy.isBlank() &&
            bill.amount <= 0L
        if (isPlaceholderWaiting) return@filter false
        if (bill.effectiveStatus(nowMillis) == BillStatus.PAID) return@filter false
        if (activeAccountName != null) {
            bill.createdBy.trim().equals(targetOwner, ignoreCase = true)
        } else {
            true
        }
    }.sortedBy { it.dueDateMillis }
}

fun computeWidgetSummary(
    bills: List<Bill>,
    rembugList: List<Rembug>,
    nowMillis: Long = System.currentTimeMillis(),
    activeAccountName: String? = null
): WidgetSummaryData {
    val activeBills = filterWidgetBillsForAccount(
        bills = bills,
        activeAccountName = activeAccountName,
        nowMillis = nowMillis
    )
    val todayCount = activeBills.count { it.isDueToday(nowMillis) }
    val overdueCount = activeBills.count { it.effectiveStatus(nowMillis) == BillStatus.OVERDUE }
    val outstandingAmount = activeBills.sumOf { if (it.amount > 0L) it.amount else 0L }

    val candidateRembugs = rembugList.filter { it.reminderEnabled }.ifEmpty { rembugList }
    val nearestRembug = candidateRembugs
        .map { rembug -> rembug to computeNextRembugMeetingMillis(rembug.meetingDay, rembug.meetingTime) }
        .minByOrNull { it.second }

    val rembugName = nearestRembug?.first?.let { r ->
        if (r.village.isNotBlank()) "${r.name} • Desa ${r.village}" else r.name
    } ?: "Belum ada jadwal rembug"

    val rembugSchedule = nearestRembug?.let { (r, nextMillis) ->
        val dayAndTime = listOfNotNull(
            r.meetingDay.takeIf { it.isNotBlank() },
            r.meetingTime.takeIf { it.isNotBlank() }?.let { "pukul $it" }
        ).joinToString(" ")
        val nextDate = formatShortDate(nextMillis)
        listOfNotNull(dayAndTime.takeIf { it.isNotBlank() }, nextDate.takeIf { it != "-" })
            .joinToString(" • ")
    } ?: "Tambahkan jadwal di menu Rembug"

    val timeFmt = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))
    val accountLabel = when {
        activeAccountName == null -> "Akun Aktif"
        activeAccountName.isBlank() -> "Belum login akun"
        else -> "Akun: ${activeAccountName.trim()}"
    }
    return WidgetSummaryData(
        activeAccountLabel = accountLabel,
        todayCount = todayCount,
        overdueCount = overdueCount,
        totalActiveCount = activeBills.size,
        nextRembugName = rembugName,
        nextRembugSchedule = rembugSchedule,
        updatedAtText = timeFmt.format(Date(nowMillis)),
        outstandingAmountText = formatRupiah(outstandingAmount),
        activeCountLabel = "${activeBills.size} aktif"
    )
}

object KramatWidgetUpdater {

    const val ACTION_REFRESH = "com.example.kramatinget.ACTION_WIDGET_REFRESH"
    const val EXTRA_OPEN_BILL_FILTER = "open_bill_filter"
    const val EXTRA_OPEN_REMBUG = "open_rembug_tab"
    const val EXTRA_OPEN_ADD_BILL = "open_add_bill"

    fun requestUpdate(context: Context) {
        val appCtx = context.applicationContext
        val manager = AppWidgetManager.getInstance(appCtx)
        val component = ComponentName(appCtx, KramatSummaryWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return
        CoroutineScope(Dispatchers.IO).launch {
            updateAllWidgets(appCtx, manager, ids)
        }
    }

    suspend fun updateAllWidgets(
        context: Context,
        manager: AppWidgetManager = AppWidgetManager.getInstance(context),
        widgetIds: IntArray = manager.getAppWidgetIds(
            ComponentName(context, KramatSummaryWidgetProvider::class.java)
        )
    ) {
        if (widgetIds.isEmpty()) return
        val appCtx = context.applicationContext
        val summary = runCatching {
            val dao = TagihKuDatabase.getInstance(appCtx).dao()
            val repo = OfflineTagihKuRepository(dao)
            val activeAccount = repo.getActiveAccountDomainOnce()
            val bills = repo.getAllBillsDomainOnce()
            val allRembug = repo.getAllRembugDomainOnce()
            val scopedRembug = if (
                activeAccount != null &&
                activeAccount.role == AccountRole.UMUM &&
                activeAccount.rembugFilter.isNotBlank()
            ) {
                val filter = activeAccount.rembugFilter.trim()
                allRembug.filter { it.name.equals(filter, ignoreCase = true) }.ifEmpty { allRembug }
            } else {
                allRembug
            }
            computeWidgetSummary(
                bills = bills,
                rembugList = scopedRembug,
                activeAccountName = activeAccount?.displayName.orEmpty()
            )
        }.getOrElse {
            WidgetSummaryData(
                activeAccountLabel = "Buka aplikasi untuk memuat",
                todayCount = 0,
                overdueCount = 0,
                totalActiveCount = 0,
                nextRembugName = "Buka aplikasi untuk memuat data",
                nextRembugSchedule = "-",
                updatedAtText = "--:--"
            )
        }

        widgetIds.forEach { widgetId ->
            val views = buildRemoteViews(appCtx, widgetId, summary)
            runCatching { manager.updateAppWidget(widgetId, views) }
        }
        runCatching {
            manager.notifyAppWidgetViewDataChanged(widgetIds, R.id.widget_reminder_list)
        }
    }

    private fun buildRemoteViews(
        context: Context,
        widgetId: Int,
        summary: WidgetSummaryData
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_kramat_summary)
        views.setTextViewText(R.id.widget_account_label, summary.activeAccountLabel)
        views.setTextViewText(R.id.widget_count_today, summary.todayCount.toString())
        views.setTextViewText(R.id.widget_count_overdue, summary.overdueCount.toString())
        views.setTextViewText(R.id.widget_outstanding_amount, summary.outstandingAmountText)
        views.setTextViewText(R.id.widget_outstanding_meta, summary.activeCountLabel)
        views.setTextViewText(R.id.widget_rembug_name, summary.nextRembugName)
        views.setTextViewText(R.id.widget_rembug_schedule, summary.nextRembugSchedule)
        views.setTextViewText(R.id.widget_updated_at, summary.updatedAtText)

        // Attach scrollable ListView adapter backed by KramatWidgetReminderService
        val serviceIntent = Intent(context, KramatWidgetReminderService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        views.setRemoteAdapter(R.id.widget_reminder_list, serviceIntent)
        views.setEmptyView(R.id.widget_reminder_list, R.id.widget_reminder_empty)

        // Explicit mutable template PendingIntent so clicking any row in ListView opens the app
        val itemTemplateIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val itemTemplatePending = PendingIntent.getActivity(
            context,
            700_100 + widgetId,
            itemTemplateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        views.setPendingIntentTemplate(R.id.widget_reminder_list, itemTemplatePending)

        views.setOnClickPendingIntent(
            R.id.widget_header,
            openAppPendingIntent(context, requestCode = 700_001)
        )
        views.setOnClickPendingIntent(
            R.id.widget_amount_box,
            openAppPendingIntent(context, requestCode = 700_006, billFilter = "ALL")
        )
        views.setOnClickPendingIntent(
            R.id.widget_tile_today,
            openAppPendingIntent(context, requestCode = 700_002, billFilter = "TODAY")
        )
        views.setOnClickPendingIntent(
            R.id.widget_tile_overdue,
            openAppPendingIntent(context, requestCode = 700_003, billFilter = "OVERDUE")
        )
        views.setOnClickPendingIntent(
            R.id.widget_rembug_box,
            openAppPendingIntent(context, requestCode = 700_004, openRembug = true)
        )
        views.setOnClickPendingIntent(
            R.id.widget_action_add,
            openAppPendingIntent(context, requestCode = 700_007, addBill = true)
        )
        views.setOnClickPendingIntent(
            R.id.widget_action_chat,
            openAppPendingIntent(context, requestCode = 700_008, openChat = true)
        )
        views.setOnClickPendingIntent(
            R.id.widget_action_rembug,
            openAppPendingIntent(context, requestCode = 700_009, openRembug = true)
        )
        views.setOnClickPendingIntent(
            R.id.widget_action_open,
            openAppPendingIntent(context, requestCode = 700_010)
        )

        val refreshIntent = Intent(context, KramatSummaryWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            700_005,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)
        return views
    }

    private fun openAppPendingIntent(
        context: Context,
        requestCode: Int,
        billFilter: String? = null,
        openRembug: Boolean = false,
        openChat: Boolean = false,
        addBill: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!billFilter.isNullOrBlank()) putExtra(EXTRA_OPEN_BILL_FILTER, billFilter)
            if (openRembug) putExtra(EXTRA_OPEN_REMBUG, true)
            if (openChat) putExtra(ReminderScheduler.EXTRA_OPEN_CHAT, true)
            if (addBill) putExtra(EXTRA_OPEN_ADD_BILL, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class KramatWidgetReminderService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return KramatWidgetReminderFactory(applicationContext)
    }
}

private class KramatWidgetReminderFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var reminders: List<Bill> = emptyList()
    private val dateTimeFmt = SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id-ID"))

    override fun onCreate() {
        // Loaded in onDataSetChanged
    }

    override fun onDataSetChanged() {
        reminders = runCatching {
            runBlocking(Dispatchers.IO) {
                val dao = TagihKuDatabase.getInstance(context.applicationContext).dao()
                val repo = OfflineTagihKuRepository(dao)
                val activeAccount = repo.getActiveAccountDomainOnce()
                val bills = repo.getAllBillsDomainOnce()
                filterWidgetBillsForAccount(
                    bills = bills,
                    activeAccountName = activeAccount?.displayName.orEmpty()
                )
            }
        }.getOrDefault(emptyList())
    }

    override fun onDestroy() {
        reminders = emptyList()
    }

    override fun getCount(): Int = reminders.size

    override fun getViewAt(position: Int): RemoteViews? {
        if (position !in reminders.indices) return null
        val bill = reminders[position]
        val now = System.currentTimeMillis()
        val effectiveStatus = bill.effectiveStatus(now)
        val isToday = bill.isDueToday(now)

        val views = RemoteViews(context.packageName, R.layout.widget_reminder_item)
        views.setTextViewText(R.id.widget_item_member, bill.memberName.ifBlank { bill.title })
        val meta = listOfNotNull(
            if (bill.amount > 0L) formatRupiah(bill.amount) else null,
            bill.parsedPurpose.label,
            bill.groupName.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        views.setTextViewText(R.id.widget_item_meta, meta)

        val dateText = if (bill.dueDateMillis > 0L) dateTimeFmt.format(Date(bill.dueDateMillis)) else "-"
        views.setTextViewText(R.id.widget_item_date, dateText)

        when {
            effectiveStatus == BillStatus.OVERDUE -> {
                views.setTextViewText(R.id.widget_item_status, "Lewat")
                views.setTextColor(R.id.widget_item_status, Color.parseColor("#FEE2E2"))
                views.setInt(R.id.widget_item_status, "setBackgroundResource", R.drawable.widget_badge_overdue)
            }
            isToday -> {
                views.setTextViewText(R.id.widget_item_status, "Hari Ini")
                views.setTextColor(R.id.widget_item_status, Color.parseColor("#FDE68A"))
                views.setInt(R.id.widget_item_status, "setBackgroundResource", R.drawable.widget_badge_today)
            }
            else -> {
                views.setTextViewText(R.id.widget_item_status, "Aktif")
                views.setTextColor(R.id.widget_item_status, Color.parseColor("#99F6E4"))
                views.setInt(R.id.widget_item_status, "setBackgroundResource", R.drawable.widget_badge_upcoming)
            }
        }

        // Tapping any part of the row (including the chevron) opens that bill straight away
        val fillInIntent = Intent().apply {
            putExtra(ReminderScheduler.EXTRA_OPEN_BILL_ID, bill.id)
        }
        views.setOnClickFillInIntent(R.id.widget_item_root, fillInIntent)
        views.setOnClickFillInIntent(R.id.widget_item_chevron, Intent().apply {
            putExtra(ReminderScheduler.EXTRA_OPEN_BILL_ID, bill.id)
        })
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long =
        reminders.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}

class KramatSummaryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                KramatWidgetUpdater.updateAllWidgets(appCtx, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == KramatWidgetUpdater.ACTION_REFRESH) {
            val appCtx = context.applicationContext
            // Immediately redraw from local DB, and queue a network-constrained WorkManager sync
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    KramatWidgetUpdater.updateAllWidgets(appCtx)
                    BackgroundSyncWorker.enqueueImmediateSync(appCtx)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
