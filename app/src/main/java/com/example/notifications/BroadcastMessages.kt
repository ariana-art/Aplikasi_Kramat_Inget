package com.example.notifications

import java.util.Calendar

/** Pembuat isi pesan otomatis: hadits, adzan, sahur Ramadan. */
object BroadcastMessages {

    private val HADITS = listOf(
        "\"Sebaik-baik manusia adalah yang paling bermanfaat bagi manusia lain.\" (HR. Ahmad) — semangat melayani anggota hari ini 🙏",
        "\"Sesungguhnya Allah mencintai seseorang yang apabila bekerja, ia mengerjakannya dengan itqan (tekun dan rapi).\" (HR. Thabrani)",
        "\"Tunaikanlah amanah kepada orang yang mempercayaimu.\" (HR. Abu Dawud & Tirmidzi) — jaga amanah data dan titipan anggota.",
        "\"Barang siapa beriman kepada Allah dan hari akhir, hendaklah ia berkata baik atau diam.\" (HR. Bukhari & Muslim)",
        "\"Mudahkanlah dan jangan mempersulit, gembirakanlah dan jangan membuat orang lari.\" (HR. Bukhari & Muslim)",
        "\"Senyummu di hadapan saudaramu adalah sedekah.\" (HR. Tirmidzi) — sapa anggota dengan ramah ya 😊",
        "\"Jujur membawa kepada kebaikan, dan kebaikan membawa ke surga.\" (HR. Bukhari & Muslim)",
        "\"Allah menolong hamba selama hamba menolong saudaranya.\" (HR. Muslim)",
        "\"Bekerjalah untuk duniamu seakan hidup selamanya, dan beramallah untuk akhiratmu seakan mati besok.\" (HR. Ibnu Asakir)",
        "\"Tidak beriman seseorang hingga ia mencintai untuk saudaranya apa yang ia cintai untuk dirinya.\" (HR. Bukhari & Muslim)"
    )

    fun haditsMessage(now: Calendar = Calendar.getInstance()): String {
        val idx = (now.get(Calendar.DAY_OF_YEAR) + now.get(Calendar.HOUR_OF_DAY) / 6) % HADITS.size
        return "📜 Pengingat Hadits\n${HADITS[idx]}"
    }

    // Perkiraan jadwal wilayah Lebak–Banten (WIB), dapat bergeser beberapa menit.
    private val PRAYERS = listOf(
        "Subuh" to (4 to 35), "Dzuhur" to (12 to 5), "Ashar" to (15 to 25),
        "Maghrib" to (18 to 15), "Isya" to (19 to 30)
    )

    fun adzanMessage(now: Calendar = Calendar.getInstance()): String {
        val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val next = PRAYERS.firstOrNull { (_, t) -> t.first * 60 + t.second > nowMin }
        return if (next != null) {
            val (name, t) = next
            "🕌 Pengingat Adzan\nSebentar lagi waktu $name (sekitar %02d:%02d WIB). Siapkan diri untuk shalat tepat waktu ya.".format(t.first, t.second)
        } else {
            "🕌 Pengingat Adzan\nWaktu Isya sudah lewat, jangan lupa shalat Isya dan istirahat. Besok Subuh sekitar 04:35 WIB."
        }
    }

    // Perkiraan Ramadan (dapat bergeser mengikuti keputusan pemerintah).
    private val RAMADAN_RANGES = listOf(
        Triple(2026, 2, 18) to Triple(2026, 3, 19),
        Triple(2027, 2, 8) to Triple(2027, 3, 9),
        Triple(2028, 1, 28) to Triple(2028, 2, 26)
    )

    fun isRamadan(now: Calendar = Calendar.getInstance()): Boolean {
        val y = now.get(Calendar.YEAR); val m = now.get(Calendar.MONTH) + 1; val d = now.get(Calendar.DAY_OF_MONTH)
        val cur = y * 10000 + m * 100 + d
        return RAMADAN_RANGES.any { (s, e) ->
            cur in (s.first * 10000 + s.second * 100 + s.third)..(e.first * 10000 + e.second * 100 + e.third)
        }
    }

    fun sahurMessage(now: Calendar = Calendar.getInstance()): String? {
        if (!isRamadan(now)) return null
        val hour = now.get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 4 -> "🌙 Pengingat Sahur\nJangan lupa sahur ya, imsak sekitar 04:25 WIB. Semoga puasanya lancar dan berkah."
            hour >= 17 -> "🌙 Pengingat Berbuka\nSebentar lagi Maghrib (sekitar 18:15 WIB), siapkan takjil dan jangan lupa berdoa saat berbuka."
            else -> "🌙 Ramadan Kareem\nTetap semangat berpuasa dan melayani anggota. Berbuka sekitar 18:15 WIB."
        }
    }

    fun jatuhTempoMessage(dueToday: Int, overdue: Int, active: Int): String =
        "⏰ Cek Pengingat\nHari ini $dueToday jatuh tempo, $overdue lewat tempo, total $active jadwal aktif. " +
            "Jangan lupa cek pengingat kalian ya, semangat Kramatwatu Team! 💪"
}
