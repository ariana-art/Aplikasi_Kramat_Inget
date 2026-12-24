package com.example

import com.example.data.model.Bill
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.ui.components.matchesBillFilter
import com.example.ui.components.performGlobalSearch
import com.example.ui.viewmodel.BillFilter
import com.example.ui.viewmodel.DateRangeFilter
import com.example.widget.computeWidgetSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NewFeaturesUnitTest {

    private fun dayMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int = 9): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, day, hour, 0, 0)
        }.timeInMillis
    }

    private fun sampleBill(
        id: String,
        memberName: String,
        groupName: String = "Rembug Melati",
        village: String = "Kramat",
        dueMillis: Long,
        status: BillStatus = BillStatus.PENDING,
        source: BillSource = BillSource.MANUAL,
        promiseCount: Int = 0,
        amount: Long = 100_000L,
        createdBy: String = "Budi"
    ) = Bill(
        id = id,
        memberId = "m_$id",
        memberCode = "AGT-$id",
        memberName = memberName,
        memberPhone = "08123456789",
        village = village,
        groupName = groupName,
        title = "Tagihan $memberName",
        amount = amount,
        dueDateMillis = dueMillis,
        reminderTimeMillis = dueMillis,
        status = status.name,
        source = source.name,
        createdBy = createdBy,
        promiseCount = promiseCount
    )

    @Test
    fun widgetSummaryCountsTodayOverdueAndExcludesPlaceholdersAndPaid() {
        val now = dayMillis(2026, Calendar.DECEMBER, 24, 10)
        val today = dayMillis(2026, Calendar.DECEMBER, 24, 14)
        val yesterday = dayMillis(2026, Calendar.DECEMBER, 23, 9)
        val tomorrow = dayMillis(2026, Calendar.DECEMBER, 25, 9)

        val bills = listOf(
            sampleBill("1", "Siti", dueMillis = today),
            sampleBill("2", "Dewi", dueMillis = yesterday),
            sampleBill("3", "Rina", dueMillis = yesterday, status = BillStatus.PAID),
            sampleBill("4", "Tono", dueMillis = tomorrow),
            sampleBill(
                id = "gs_placeholder",
                memberName = "Placeholder",
                dueMillis = today,
                source = BillSource.SPREADSHEET,
                amount = 0L,
                createdBy = ""
            )
        )
        val rembugs = listOf(
            Rembug("r1", "R1", "Rembug Melati", "Kramat", "Kamis", "15:00", "Balai", "Pak A", "", true)
        )

        val summary = computeWidgetSummary(bills, rembugs, nowMillis = now)
        assertEquals(1, summary.todayCount)
        assertEquals(1, summary.overdueCount)
        assertTrue(summary.nextRembugName.contains("Rembug Melati"))
        assertTrue(summary.nextRembugName.contains("Kramat"))
    }

    @Test
    fun widgetSummaryFiltersStrictlyByActiveAccount() {
        val now = dayMillis(2026, Calendar.DECEMBER, 24, 10)
        val today = dayMillis(2026, Calendar.DECEMBER, 24, 14)
        val yesterday = dayMillis(2026, Calendar.DECEMBER, 23, 9)
        val tomorrow = dayMillis(2026, Calendar.DECEMBER, 25, 9)

        val bills = listOf(
            sampleBill("1", "Siti", dueMillis = today, createdBy = "Budi"),
            sampleBill("2", "Dewi", dueMillis = yesterday, createdBy = "budi"),
            sampleBill("3", "Rina", dueMillis = tomorrow, createdBy = "Andi"),
            sampleBill("4", "Joko", dueMillis = yesterday, status = BillStatus.PAID, createdBy = "Budi")
        )
        val rembugs = listOf(
            Rembug("r1", "R1", "Rembug Melati", "Kramat", "Kamis", "15:00", "Balai", "Pak A", "", true)
        )

        val budiSummary = computeWidgetSummary(bills, rembugs, nowMillis = now, activeAccountName = "Budi")
        assertEquals(1, budiSummary.todayCount)
        assertEquals(1, budiSummary.overdueCount)
        assertEquals(2, budiSummary.totalActiveCount)
        assertEquals("Akun: Budi", budiSummary.activeAccountLabel)

        val loggedOutSummary = computeWidgetSummary(bills, rembugs, nowMillis = now, activeAccountName = "")
        assertEquals(0, loggedOutSummary.totalActiveCount)
        assertEquals(0, loggedOutSummary.todayCount)
        assertEquals(0, loggedOutSummary.overdueCount)
    }

    @Test
    fun proneDelayFilterMatchesOnlyUnpaidBillsWithTwoOrMorePromises() {
        val now = dayMillis(2026, Calendar.DECEMBER, 24, 10)
        val due = dayMillis(2026, Calendar.DECEMBER, 26, 9)

        val lowPromise = sampleBill("1", "Ani", dueMillis = due, promiseCount = 1)
        val highPromise = sampleBill("2", "Bela", dueMillis = due, promiseCount = 2)
        val paidHighPromise = sampleBill("3", "Citra", dueMillis = due, status = BillStatus.PAID, promiseCount = 4)

        assertFalse(matchesBillFilter(lowPromise, BillFilter.PRONE_DELAY, nowMillis = now))
        assertTrue(matchesBillFilter(highPromise, BillFilter.PRONE_DELAY, nowMillis = now))
        assertFalse(matchesBillFilter(paidHighPromise, BillFilter.PRONE_DELAY, nowMillis = now))
    }

    @Test
    fun dateRangeFilterIncludesBoundaryDays() {
        val start = dayMillis(2026, Calendar.DECEMBER, 20, 0)
        val end = dayMillis(2026, Calendar.DECEMBER, 25, 23)
        val range = DateRangeFilter(startDateMillis = start, endDateMillis = end)

        assertFalse(matchesBillFilter(sampleBill("1", "A", dueMillis = dayMillis(2026, Calendar.DECEMBER, 19, 23)), BillFilter.ALL, range, start))
        assertTrue(matchesBillFilter(sampleBill("2", "B", dueMillis = dayMillis(2026, Calendar.DECEMBER, 20, 1)), BillFilter.ALL, range, start))
        assertTrue(matchesBillFilter(sampleBill("3", "C", dueMillis = dayMillis(2026, Calendar.DECEMBER, 25, 18)), BillFilter.ALL, range, start))
        assertFalse(matchesBillFilter(sampleBill("4", "D", dueMillis = dayMillis(2026, Calendar.DECEMBER, 26, 8)), BillFilter.ALL, range, start))
    }

    @Test
    fun globalSearchFindsBillsRembugsAndMembers() {
        val due = dayMillis(2026, Calendar.DECEMBER, 26, 9)
        val bills = listOf(
            sampleBill("1", "Siti Aminah", groupName = "Melati 01", village = "Kramat", dueMillis = due),
            sampleBill("2", "Budi Santoso", groupName = "Mawar 02", village = "Suro", dueMillis = due),
            sampleBill(
                id = "gs_wait",
                memberName = "Siti Waiting",
                groupName = "Melati 01",
                village = "Kramat",
                dueMillis = due,
                source = BillSource.SPREADSHEET,
                amount = 0L,
                createdBy = ""
            )
        )
        val rembugs = listOf(
            Rembug("r1", "KRM-01", "Melati 01", "Kramat", "Senin", "09:00", "Balai", "Bu Siti", ""),
            Rembug("r2", "SUR-02", "Mawar 02", "Suro", "Selasa", "09:00", "Rumah", "Pak Joko", "")
        )
        val members = listOf(
            Member("m1", "AGT-01", "Siti Aminah", "08123", "Kramat", "r1", "Melati 01", "RT 01", ""),
            Member("m2", "AGT-02", "Joko", "08999", "Suro", "r2", "Mawar 02", "RT 02", "")
        )

        val res = performGlobalSearch("siti", bills, rembugs, members)
        assertEquals(1, res.bills.size)
        assertEquals(1, res.rembugs.size)
        assertEquals(1, res.members.size)
        assertEquals(3, res.totalCount)

        val empty = performGlobalSearch("   ", bills, rembugs, members)
        assertEquals(0, empty.totalCount)
    }

    @Test
    fun multiRembugFilterSupportsMultipleValuesAndBackwardCompat() {
        assertEquals(emptyList<String>(), com.example.data.model.parseRembugFilter(""))
        assertEquals(listOf("061.A/ARAB SAUDI"), com.example.data.model.parseRembugFilter("061.A/ARAB SAUDI"))

        val encoded = com.example.data.model.encodeRembugFilter(
            listOf("061.A/ARAB SAUDI", "062.A/TURKEY", "061.a/arab saudi", "063.A/JERMAN")
        )
        assertEquals("061.A/ARAB SAUDI||062.A/TURKEY||063.A/JERMAN", encoded)
        assertTrue(com.example.data.model.matchesRembugFilter("062.a/turkey", encoded))
        assertFalse(com.example.data.model.matchesRembugFilter("065.A/BELANDA", encoded))
        assertTrue(com.example.data.model.matchesRembugFilter("065.A/BELANDA", ""))

        assertEquals("Semua Rembug", com.example.data.model.formatRembugFilterLabel(""))
        assertEquals("061.A/ARAB SAUDI", com.example.data.model.formatRembugFilterLabel("061.A/ARAB SAUDI"))
        assertEquals(
            "061.A/ARAB SAUDI, 062.A/TURKEY +1 lainnya",
            com.example.data.model.formatRembugFilterLabel(encoded)
        )
        assertEquals(
            "3 Rembug dipilih",
            com.example.data.model.formatRembugFilterShortLabel(encoded)
        )
    }
}
