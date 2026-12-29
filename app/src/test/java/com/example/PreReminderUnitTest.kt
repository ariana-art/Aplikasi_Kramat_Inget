package com.example

import com.example.data.model.Bill
import com.example.data.model.Rembug
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PreReminderUnitTest {

    @Test
    fun computePreReminderTriggerMillis_returns15MinutesBeforeTargetWhenFuture() {
        val now = 1_700_000_000_000L
        val target = now + 30L * 60_000L
        val pre = ReminderScheduler.computePreReminderTriggerMillis(target, now)
        assertEquals(now + 15L * 60_000L, pre)
    }

    @Test
    fun computePreReminderTriggerMillis_returnsNullWhenPastOrWithin15Minutes() {
        val now = 1_700_000_000_000L
        assertNull(ReminderScheduler.computePreReminderTriggerMillis(0L, now))
        assertNull(ReminderScheduler.computePreReminderTriggerMillis(now + 10L * 60_000L, now))
        assertNull(ReminderScheduler.computePreReminderTriggerMillis(now + 15L * 60_000L, now))
    }

    @Test
    fun requestCodes_arePositiveAndDistinctFromMainCodes() {
        val billId = "bill_123"
        val billMainCode = billId.hashCode() and 0x7FFFFFFF
        val billPreCode = ReminderScheduler.billPre15RequestCode(billId)
        assertTrue(billPreCode >= 0)
        assertNotEquals(billMainCode, billPreCode)

        val rembugId = "rmb_456"
        val rembugMainCode = ("rmb_$rembugId").hashCode() and 0x7FFFFFFF
        val rembugPreCode = ReminderScheduler.rembugPre15RequestCode(rembugId)
        assertTrue(rembugPreCode >= 0)
        assertNotEquals(rembugMainCode, rembugPreCode)
    }

    @Test
    fun buildBillPreReminderContent_contains15MinuteCountdownAndTime() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 29, 10, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val bill = Bill(
            id = "b1",
            memberName = "Ibu Siti",
            memberPhone = "08123",
            groupName = "032.A/STRAWBERRY",
            village = "Kramat",
            amount = 150_000L,
            dueDateMillis = cal.timeInMillis,
            reminderTimeMillis = cal.timeInMillis,
            purpose = "TAGIHAN"
        )
        val (title, message) = ReminderScheduler.buildBillPreReminderContent(bill)
        assertEquals("15 Menit Lagi (Tagihan): Ibu Siti", title)
        assertTrue(message.contains("10:30"))
        assertTrue(message.contains("032.A/STRAWBERRY"))
    }

    @Test
    fun buildRembugPreReminderContent_handlesDailyAndWeeklySchedules() {
        val dailyRembug = Rembug(
            id = "r1",
            name = "032.A/STRAWBERRY",
            meetingDay = "Setiap Hari",
            meetingTime = "09:00",
            location = "Balai Desa"
        )
        val (dailyTitle, dailyMessage) = ReminderScheduler.buildRembugPreReminderContent(dailyRembug)
        assertEquals("15 Menit Lagi (Rembug): 032.A/STRAWBERRY", dailyTitle)
        assertTrue(dailyMessage.contains("dalam 15 menit"))
        assertTrue(dailyMessage.contains("09:00"))

        val weeklyRembug = dailyRembug.copy(id = "r2", meetingDay = "Senin")
        val (weeklyTitle, weeklyMessage) = ReminderScheduler.buildRembugPreReminderContent(weeklyRembug)
        assertEquals("15 Menit Lagi (Rembug): 032.A/STRAWBERRY", weeklyTitle)
        assertTrue(weeklyMessage.contains("Hari Senin"))
        assertTrue(weeklyMessage.contains("dalam 15 menit"))
    }

    @Test
    fun buildDailySummaryPreReminderContent_formatsTimeAndCounts() {
        val (title, message) = ReminderScheduler.buildDailySummaryPreReminderContent(
            hour = 7,
            minute = 5,
            pendingCount = 4,
            overdueCount = 1
        )
        assertEquals("15 Menit Lagi: Ringkasan Harian Kramat Inget", title)
        assertTrue(message.contains("07:05"))
        assertTrue(message.contains("4 pengingat aktif"))
        assertTrue(message.contains("1 lewat tempo"))
    }
}
