package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Bill
import com.example.data.model.BillStatus
import com.example.data.model.startOfDayMillis
import com.example.ui.theme.DueTodayAmber
import com.example.ui.theme.DueTodayAmberContainer
import com.example.ui.theme.OverdueRed
import com.example.ui.theme.OverdueRedContainer
import com.example.ui.viewmodel.BillFilter
import com.example.ui.viewmodel.DateRangeFilter
import java.util.Calendar
import java.util.TimeZone

const val PRONE_DELAY_MIN_PROMISES = 2

fun matchesBillFilter(
    bill: Bill,
    filter: BillFilter,
    dateRange: DateRangeFilter = DateRangeFilter(),
    nowMillis: Long = System.currentTimeMillis()
): Boolean {
    val effective = bill.effectiveStatus(nowMillis)
    val statusOk = when (filter) {
        BillFilter.ALL -> effective != BillStatus.PAID
        BillFilter.OVERDUE -> effective == BillStatus.OVERDUE
        BillFilter.TODAY -> bill.isDueToday(nowMillis)
        BillFilter.UPCOMING -> effective == BillStatus.PENDING && !bill.isDueToday(nowMillis)
        BillFilter.PRONE_DELAY -> effective != BillStatus.PAID && bill.promiseCount >= PRONE_DELAY_MIN_PROMISES
        BillFilter.PAID -> effective == BillStatus.PAID
    }
    return statusOk && dateRange.matches(bill.dueDateMillis)
}

/**
 * Converts a UTC midnight epoch millis returned by Material 3 DateRangePicker
 * to local midnight on the same calendar date.
 */
private fun utcPickerMillisToLocalStartOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val localCal = Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
    }
    return localCal.timeInMillis
}

private fun localStartOfDayToUtcPickerMillis(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
    }
    return utcCal.timeInMillis
}

@Composable
fun ProneDelayBadge(
    promiseCount: Int,
    modifier: Modifier = Modifier
) {
    if (promiseCount < PRONE_DELAY_MIN_PROMISES) return
    Pill3D(
        backgroundColor = OverdueRedContainer,
        borderColor = OverdueRed.copy(alpha = 0.35f),
        elevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = "Rawan menunda",
                tint = OverdueRed,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "Tunda ${promiseCount}x",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = OverdueRed,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeFilterChipRow(
    dateRange: DateRangeFilter,
    onDateRangeChange: (DateRangeFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = dateRange.isActive,
            onClick = { showPicker = true },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = "Filter rentang tanggal",
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(dateRange.compactLabel()) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = DueTodayAmberContainer,
                selectedLabelColor = DueTodayAmber,
                selectedLeadingIconColor = DueTodayAmber
            ),
            modifier = Modifier.testTag("bill_date_range_chip")
        )

        if (dateRange.isActive) {
            FilterChip(
                selected = false,
                onClick = { onDateRangeChange(DateRangeFilter()) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Reset tanggal",
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = { Text("Reset Tanggal") },
                modifier = Modifier.testTag("bill_date_range_reset")
            )
        } else {
            FilterChip(
                selected = false,
                onClick = {
                    val start = startOfDayMillis(System.currentTimeMillis())
                    val end = Calendar.getInstance().apply {
                        timeInMillis = start
                        add(Calendar.DAY_OF_YEAR, 6)
                    }.timeInMillis
                    onDateRangeChange(DateRangeFilter(start, end))
                },
                label = { Text("7 Hari") }
            )
            FilterChip(
                selected = false,
                onClick = {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                    }
                    val start = startOfDayMillis(cal.timeInMillis)
                    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                    val end = startOfDayMillis(cal.timeInMillis)
                    onDateRangeChange(DateRangeFilter(start, end))
                },
                label = { Text("Bulan Ini") }
            )
        }
    }

    if (showPicker) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = dateRange.startDateMillis?.let(::localStartOfDayToUtcPickerMillis),
            initialSelectedEndDateMillis = dateRange.endDateMillis?.let(::localStartOfDayToUtcPickerMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = state.selectedStartDateMillis?.let(::utcPickerMillisToLocalStartOfDay)
                        val e = state.selectedEndDateMillis?.let(::utcPickerMillisToLocalStartOfDay) ?: s
                        onDateRangeChange(DateRangeFilter(startDateMillis = s, endDateMillis = e))
                        showPicker = false
                    }
                ) {
                    Text("Terapkan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (dateRange.isActive) {
                        TextButton(
                            onClick = {
                                onDateRangeChange(DateRangeFilter())
                                showPicker = false
                            }
                        ) {
                            Text("Reset")
                        }
                    }
                    TextButton(onClick = { showPicker = false }) {
                        Text("Batal")
                    }
                }
            }
        ) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                DateRangePicker(
                    state = state,
                    title = {
                        Text(
                            text = "Pilih Rentang Tanggal Jatuh Tempo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)
                        )
                    },
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}
