package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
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
import com.example.data.model.formatShortDate
import com.example.notifications.BackgroundSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetSummaryData(
    val todayCount: Int,
    val overdueCount: Int,
    val nextRembugName: String,
    val nextRembugSchedule: String,
    val updatedAtText: String
)

fun computeWidgetSummary(
    bills: List<Bill>,
    rembugList: List<Rembug>,
    nowMillis: Long = System.currentTimeMillis()
): WidgetSummaryData {
    val activeBills = bills.filter { bill ->
        val isPlaceholderWaiting = bill.parsedSource == BillSource.SPREADSHEET &&
            bill.id.startsWith("gs_") &&
            bill.createdBy.isBlank() &&
            bill.amount <= 0L
        !isPlaceholderWaiting && bill.effectiveStatus(nowMillis) != BillStatus.PAID
    }
    val todayCount = activeBills.count { it.isDueToday(nowMillis) }
    val overdueCount = activeBills.count { it.effectiveStatus(nowMillis) == BillStatus.OVERDUE }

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
    return WidgetSummaryData(
        todayCount = todayCount,
        overdueCount = overdueCount,
        nextRembugName = rembugName,
        nextRembugSchedule = rembugSchedule,
        updatedAtText = timeFmt.format(Date(nowMillis))
    )
}

object KramatWidgetUpdater {

    const val ACTION_REFRESH = "com.example.kramatinget.ACTION_WIDGET_REFRESH"
    const val EXTRA_OPEN_BILL_FILTER = "open_bill_filter"
    const val EXTRA_OPEN_REMBUG = "open_rembug_tab"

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
        val summary = runCatching {
            val dao = TagihKuDatabase.getInstance(context.applicationContext).dao()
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
            computeWidgetSummary(bills = bills, rembugList = scopedRembug)
        }.getOrElse {
            WidgetSummaryData(
                todayCount = 0,
                overdueCount = 0,
                nextRembugName = "Buka aplikasi untuk memuat data",
                nextRembugSchedule = "-",
                updatedAtText = "--:--"
            )
        }

        val views = buildRemoteViews(context.applicationContext, summary)
        widgetIds.forEach { widgetId ->
            runCatching { manager.updateAppWidget(widgetId, views) }
        }
    }

    private fun buildRemoteViews(context: Context, summary: WidgetSummaryData): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_kramat_summary)
        views.setTextViewText(R.id.widget_count_today, summary.todayCount.toString())
        views.setTextViewText(R.id.widget_count_overdue, summary.overdueCount.toString())
        views.setTextViewText(R.id.widget_rembug_name, summary.nextRembugName)
        views.setTextViewText(R.id.widget_rembug_schedule, summary.nextRembugSchedule)
        views.setTextViewText(R.id.widget_updated_at, summary.updatedAtText)

        views.setOnClickPendingIntent(
            R.id.widget_header,
            openAppPendingIntent(context, requestCode = 700_001)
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
        openRembug: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!billFilter.isNullOrBlank()) putExtra(EXTRA_OPEN_BILL_FILTER, billFilter)
            if (openRembug) putExtra(EXTRA_OPEN_REMBUG, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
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
