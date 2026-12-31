package com.example

import com.example.ui.util.HolidayGreeting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class HolidayGreetingUnitTest {

    private fun at(year: Int, month: Int, day: Int, hour: Int = 9): Calendar =
        Calendar.getInstance().apply {
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

    @Test
    fun tahunBaruDanNatal() {
        assertEquals("Selamat Tahun Baru 2027 🎉", HolidayGreeting.greetingFor(at(2027, 1, 1)))
        assertEquals("Selamat Hari Natal 🎄", HolidayGreeting.greetingFor(at(2026, 12, 25)))
    }

    @Test
    fun malamPergantianTahun() {
        assertEquals(
            "Selamat menyambut Tahun Baru 2027 🎉",
            HolidayGreeting.greetingFor(at(2026, 12, 31, hour = 23))
        )
        assertNull(HolidayGreeting.greetingFor(at(2026, 12, 31, hour = 10)))
    }

    @Test
    fun hariBesarBerpindah() {
        assertEquals(
            "Selamat Hari Raya Idul Fitri 🌙",
            HolidayGreeting.greetingFor(at(2026, 3, 20))
        )
        assertEquals("Selamat Hari Raya Nyepi", HolidayGreeting.greetingFor(at(2027, 3, 8)))
    }

    @Test
    fun hariBiasaNull() {
        assertNull(HolidayGreeting.greetingFor(at(2026, 7, 15)))
    }
}
