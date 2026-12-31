package com.example.ui.util

import java.util.Calendar

/**
 * Ucapan hari besar Indonesia untuk kartu sapaan beranda.
 *
 * Hari besar bertanggal tetap berlaku setiap tahun. Hari besar yang
 * tanggalnya berpindah (Idul Fitri, Nyepi, Waisak, Imlek, Paskah, dll)
 * dicantumkan untuk 2026-2027 mengikuti kalender libur nasional;
 * tanggal resminya dapat bergeser mengikuti keputusan pemerintah.
 */
object HolidayGreeting {

    /** Ucapan hari besar untuk tanggal [calendar], atau null bila hari biasa. */
    fun greetingFor(calendar: Calendar): String? {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        // Malam pergantian tahun & malam Natal.
        if (month == 12 && day == 31 && hour >= 18) {
            return "Selamat menyambut Tahun Baru ${year + 1} 🎉"
        }
        if (month == 12 && day == 24 && hour >= 18) {
            return "Selamat menyambut Natal 🎄"
        }

        fixedHoliday(month, day, year)?.let { return it }
        return movableHoliday(year, month, day)
    }

    private fun fixedHoliday(month: Int, day: Int, year: Int): String? = when {
        month == 1 && day == 1 -> "Selamat Tahun Baru $year 🎉"
        month == 5 && day == 1 -> "Selamat Hari Buruh Internasional"
        month == 6 && day == 1 -> "Selamat Hari Lahir Pancasila"
        month == 8 && day == 17 -> "Dirgahayu Republik Indonesia 🇮🇩"
        month == 12 && day == 25 -> "Selamat Hari Natal 🎄"
        month == 12 && day == 26 -> "Selamat Hari Natal 🎄"
        else -> null
    }

    private fun movableHoliday(year: Int, month: Int, day: Int): String? {
        val key = Triple(year, month, day)
        return MOVABLE[key]
    }

    // Tanggal hari besar berpindah 2026-2027 (kalender libur nasional).
    private val MOVABLE: Map<Triple<Int, Int, Int>, String> = mapOf(
        // 2026
        Triple(2026, 1, 16) to "Selamat memperingati Isra Miraj",
        Triple(2026, 2, 17) to "Selamat Tahun Baru Imlek 🧧",
        Triple(2026, 3, 19) to "Selamat Hari Raya Nyepi",
        Triple(2026, 3, 20) to "Selamat Hari Raya Idul Fitri 🌙",
        Triple(2026, 3, 21) to "Selamat Hari Raya Idul Fitri 🌙",
        Triple(2026, 4, 3) to "Selamat memperingati Jumat Agung",
        Triple(2026, 4, 5) to "Selamat Hari Paskah",
        Triple(2026, 5, 14) to "Selamat memperingati Kenaikan Isa Almasih",
        Triple(2026, 5, 27) to "Selamat Hari Raya Idul Adha 🌙",
        Triple(2026, 5, 31) to "Selamat Hari Raya Waisak",
        Triple(2026, 6, 16) to "Selamat Tahun Baru Islam 🌙",
        Triple(2026, 8, 25) to "Selamat memperingati Maulid Nabi Muhammad SAW",
        // 2027
        Triple(2027, 1, 5) to "Selamat memperingati Isra Miraj",
        Triple(2027, 2, 6) to "Selamat Tahun Baru Imlek 🧧",
        Triple(2027, 3, 8) to "Selamat Hari Raya Nyepi",
        Triple(2027, 3, 20) to "Selamat Hari Raya Idul Fitri 🌙",
        Triple(2027, 3, 21) to "Selamat Hari Raya Idul Fitri 🌙",
        Triple(2027, 3, 26) to "Selamat memperingati Jumat Agung",
        Triple(2027, 3, 28) to "Selamat Hari Paskah",
        Triple(2027, 5, 6) to "Selamat memperingati Kenaikan Isa Almasih",
        Triple(2027, 5, 17) to "Selamat Hari Raya Idul Adha 🌙",
        Triple(2027, 5, 20) to "Selamat Hari Raya Waisak",
        Triple(2027, 6, 5) to "Selamat Tahun Baru Islam 🌙",
        Triple(2027, 8, 14) to "Selamat memperingati Maulid Nabi Muhammad SAW"
    )
}
