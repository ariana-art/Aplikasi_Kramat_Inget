package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.formatShortDate
import com.example.data.model.startOfDayMillis
import java.util.Calendar

/**
 * Satu kelompok data berdasarkan tanggal (hari).
 * [label] contohnya "27 Des 2026" dan dipakai sebagai judul kelompok.
 */
data class DateGroup<T>(
    val dayMillis: Long,
    val label: String,
    val items: List<T>,
    /** Keterangan tambahan di bawah label, misalnya subtotal nominal hari itu. */
    val subtitle: String? = null
)

/**
 * Kelompokkan data per tanggal, terbaru lebih dulu.
 *
 * Dipakai semua layar daftar data supaya nama anggota tidak langsung terlihat:
 * yang tampil lebih dulu adalah tanggal, lalu data dibuka dengan satu ketukan.
 */
fun <T> buildDateGroups(
    items: List<T>,
    newestFirst: Boolean = true,
    subtitleSelector: ((List<T>) -> String?)? = null,
    dateSelector: (T) -> Long
): List<DateGroup<T>> {
    val sorted = if (newestFirst) {
        items.groupBy { day -> startOfDayMillis(dateSelector(day)) }.toSortedMap(reverseOrder())
    } else {
        items.groupBy { day -> startOfDayMillis(dateSelector(day)) }.toSortedMap()
    }
    return sorted.map { (day, rows) ->
        DateGroup(
            dayMillis = day,
            label = dayLabel(day),
            items = if (newestFirst) rows.sortedByDescending(dateSelector)
            else rows.sortedBy(dateSelector),
            subtitle = subtitleSelector?.invoke(rows)?.takeIf { it.isNotBlank() }
        )
    }
}

/** Label ramah: Hari Ini / Kemarin / 27 Des 2026. */
fun dayLabel(dayMillis: Long): String {
    if (dayMillis <= 0L) return "Tanpa tanggal"
    val today = startOfDayMillis(System.currentTimeMillis())
    val dayLength = 24L * 60L * 60L * 1000L
    return when (dayMillis) {
        today -> "Hari Ini • ${formatShortDate(dayMillis)}"
        today - dayLength -> "Kemarin • ${formatShortDate(dayMillis)}"
        else -> formatShortDate(dayMillis)
    }
}

/** Nama hari singkat untuk kelompok tanggal. */
private fun weekdayLabel(dayMillis: Long): String {
    if (dayMillis <= 0L) return ""
    val calendar = Calendar.getInstance().apply { timeInMillis = dayMillis }
    return when (calendar.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SUNDAY -> "Minggu"
        Calendar.MONDAY -> "Senin"
        Calendar.TUESDAY -> "Selasa"
        Calendar.WEDNESDAY -> "Rabu"
        Calendar.THURSDAY -> "Kamis"
        Calendar.FRIDAY -> "Jumat"
        else -> "Sabtu"
    }
}

/**
 * Kartu judul tanggal. Data di bawahnya hanya muncul setelah kartu ini diketuk,
 * jadi nama orang tidak langsung terlihat saat layar dibuka.
 */
@Composable
fun DateGroupHeader(
    group: DateGroup<*>,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    highlightPast: Boolean = false
) {
    val isPast = highlightPast && group.dayMillis in 1 until startOfDayMillis(System.currentTimeMillis())
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isPast -> MaterialTheme.colorScheme.errorContainer
            expanded -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (expanded) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("date_group_${group.dayMillis}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isPast) "⚠ LEWAT TEMPO • ${group.label}" else group.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface
                )
                val weekday = weekdayLabel(group.dayMillis)
                Text(
                    text = listOf(
                        weekday.takeIf { it.isNotBlank() },
                        "${group.items.size} data",
                        group.subtitle
                    ).filterNotNull().joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (expanded) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = group.items.size.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (expanded) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Tutup tanggal" else "Buka tanggal",
                tint = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** State buka/tutup per tanggal, disimpan selama layar aktif. */
@Composable
fun rememberExpandedDays(): MutableMap<Long, Boolean> =
    remember { mutableStateMapOf<Long, Boolean>() }

/**
 * Tambahkan kelompok tanggal ke [LazyListScope]: semua kelompok dalam keadaan
 * tertutup secara default, data hanya ditampilkan saat tanggal dibuka.
 */
fun <T> LazyListScope.dateGroupedItems(
    groups: List<DateGroup<T>>,
    expandedDays: Map<Long, Boolean>,
    onToggle: (Long) -> Unit,
    emptyContent: (@Composable () -> Unit)? = null,
    keyPrefix: String = "date_header_",
    highlightPast: Boolean = false,
    itemKey: (T) -> Any,
    itemContent: @Composable (T) -> Unit
) {
    if (groups.isEmpty()) {
        emptyContent?.let { item { it() } }
        return
    }
    groups.forEach { group ->
        val expanded = expandedDays[group.dayMillis] == true
        item(key = "${keyPrefix}${group.dayMillis}") {
            DateGroupHeader(
                group = group,
                expanded = expanded,
                onToggle = { onToggle(group.dayMillis) },
                modifier = Modifier.animateContentSize(),
                highlightPast = highlightPast
            )
        }
        if (expanded) {
            items(
                count = group.items.size,
                key = { index -> "${keyPrefix}${group.dayMillis}_item_${index}_${itemKey(group.items[index])}" }
            ) { index ->
                Column(modifier = Modifier.padding(start = 6.dp)) {
                    itemContent(group.items[index])
                }
            }
        }
    }
}

/** Padding standar untuk daftar yang memakai kelompok tanggal. */
val DateGroupedListPadding: PaddingValues
    get() = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp)
