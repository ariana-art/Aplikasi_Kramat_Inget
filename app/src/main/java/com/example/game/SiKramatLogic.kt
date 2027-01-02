package com.example.game

import kotlin.math.floor

/**
 * Logika murni mini game Si Kramat, hewan peliharaan ringan macam Pou.
 *
 * Koin tidak disimpan sebagai saldo yang bisa dobel: total koin diperoleh
 * selalu dihitung dari data kerja nyata (tagihan lunas dan report terkirim
 * akun aktif) ditambah koin mini game yang pernah didapat. Yang tersimpan
 * hanya koin yang sudah terbelanjakan, jadi membuka layar berkali-kali
 * tidak pernah menambah koin.
 */
data class SiKramatState(
    val name: String = "Si Kramat",
    val kenyang: Int = 80,
    val kebersihan: Int = 80,
    val energi: Int = 80,
    val kesenangan: Int = 80,
    val lastMillis: Long = 0L,
    val spentCoins: Int = 0,
    val miniGameCoins: Int = 0,
    val ownedItems: Set<String> = setOf("kopiah_hijau", "warna_kuning", "ruang_pagi"),
    val hatId: String = "kopiah_hijau",
    val outfitId: String = "warna_kuning",
    val roomId: String = "ruang_pagi"
)

enum class SiKramatItemKind { TOPI, PAKAIAN, RUANGAN, MAKANAN }

data class SiKramatItem(
    val id: String,
    val name: String,
    val kind: SiKramatItemKind,
    val price: Int,
    val description: String
)

object SiKramatLogic {
    const val COINS_PER_PAID_BILL = 10
    const val COINS_PER_SENT_REPORT = 5
    const val COINS_PER_LEVEL = 150
    const val STAT_FLOOR = 10

    val shopItems: List<SiKramatItem> = listOf(
        SiKramatItem("kopiah_hijau", "Kopiah Hijau", SiKramatItemKind.TOPI, 0, "Kopiah bawaan Si Kramat"),
        SiKramatItem("kopiah_hitam", "Kopiah Hitam", SiKramatItemKind.TOPI, 60, "Kopiah hitam rapi"),
        SiKramatItem("topi_petani", "Topi Petani", SiKramatItemKind.TOPI, 80, "Siap turun ke sawah"),
        SiKramatItem("peci_emas", "Peci Emas", SiKramatItemKind.TOPI, 200, "Untuk petugas teladan"),
        SiKramatItem("warna_kuning", "Kuning Emas", SiKramatItemKind.PAKAIAN, 0, "Warna bawaan"),
        SiKramatItem("warna_hijau", "Hijau Kramat", SiKramatItemKind.PAKAIAN, 70, "Hijau tua khas aplikasi"),
        SiKramatItem("warna_biru", "Biru Samudra", SiKramatItemKind.PAKAIAN, 70, "Biru dalam yang tenang"),
        SiKramatItem("warna_merah", "Merah Bata", SiKramatItemKind.PAKAIAN, 90, "Merah tanah yang tegas"),
        SiKramatItem("warna_ungu", "Ungu Anggur", SiKramatItemKind.PAKAIAN, 120, "Ungu tua yang teduh"),
        SiKramatItem("ruang_pagi", "Ruang Pagi", SiKramatItemKind.RUANGAN, 0, "Dinding biru muda, lantai kayu"),
        SiKramatItem("ruang_senja", "Ruang Senja", SiKramatItemKind.RUANGAN, 80, "Hangat menjelang Maghrib"),
        SiKramatItem("ruang_taman", "Taman Rembug", SiKramatItemKind.RUANGAN, 150, "Hijau seperti halaman rembug"),
        SiKramatItem("ruang_malam", "Ruang Malam", SiKramatItemKind.RUANGAN, 100, "Teduh dengan bintang"),
        SiKramatItem("jajan_spesial", "Jajan Spesial", SiKramatItemKind.MAKANAN, 5, "Kenyang naik banyak, sekali makan")
    )

    fun itemById(id: String): SiKramatItem? = shopItems.firstOrNull { it.id == id }

    /** Total koin yang pernah diperoleh dari kerja nyata dan mini game. */
    fun earnedCoins(paidBillCount: Int, sentReportCount: Int, miniGameCoins: Int): Int =
        paidBillCount.coerceAtLeast(0) * COINS_PER_PAID_BILL +
            sentReportCount.coerceAtLeast(0) * COINS_PER_SENT_REPORT +
            miniGameCoins.coerceAtLeast(0)

    fun coinBalance(earned: Int, spent: Int): Int = (earned - spent).coerceAtLeast(0)

    fun levelFor(earned: Int): Int = 1 + earned.coerceAtLeast(0) / COINS_PER_LEVEL

    /** Kemajuan menuju level berikutnya, 0 sampai 1. */
    fun levelProgress(earned: Int): Float =
        (earned.coerceAtLeast(0) % COINS_PER_LEVEL).toFloat() / COINS_PER_LEVEL

    /**
     * Status berkurang perlahan mengikuti waktu nyata sejak terakhir dibuka.
     * Ada batas bawah, Si Kramat tidak pernah mati atau minus.
     */
    fun decayed(state: SiKramatState, nowMillis: Long): SiKramatState {
        if (state.lastMillis <= 0L || nowMillis <= state.lastMillis) {
            return state.copy(lastMillis = maxOf(state.lastMillis, nowMillis))
        }
        val hours = (nowMillis - state.lastMillis).toDouble() / 3_600_000.0
        fun drop(value: Int, perHour: Double): Int =
            maxOf(STAT_FLOOR, floor(value - perHour * hours).toInt())
        return state.copy(
            kenyang = drop(state.kenyang, 2.0),
            kebersihan = drop(state.kebersihan, 1.2),
            energi = drop(state.energi, 1.5),
            kesenangan = drop(state.kesenangan, 1.0),
            lastMillis = nowMillis
        )
    }

    private fun up(value: Int, amount: Int): Int = (value + amount).coerceIn(0, 100)

    /** Makan dasar gratis, selalu bisa. */
    fun feed(state: SiKramatState): SiKramatState =
        state.copy(kenyang = up(state.kenyang, 18), kesenangan = up(state.kesenangan, 4))

    fun bathe(state: SiKramatState): SiKramatState =
        state.copy(kebersihan = up(state.kebersihan, 30), kesenangan = up(state.kesenangan, 5))

    fun sleep(state: SiKramatState): SiKramatState =
        state.copy(energi = up(state.energi, 35), kenyang = (state.kenyang - 4).coerceAtLeast(STAT_FLOOR))

    /** Selesai mini game: skor jadi koin sekali, tidak dobel. */
    fun finishMiniGame(state: SiKramatState, score: Int): SiKramatState = state.copy(
        miniGameCoins = state.miniGameCoins + score.coerceAtLeast(0),
        kesenangan = up(state.kesenangan, 20),
        kenyang = up(state.kenyang, 8),
        energi = (state.energi - 6).coerceAtLeast(STAT_FLOOR)
    )

    /**
     * Beli atau pakai barang toko. Mengembalikan state baru, atau null bila
     * koin tidak cukup. Barang yang sudah dimiliki tinggal dipakai, gratis.
     */
    fun buyOrEquip(state: SiKramatState, item: SiKramatItem, balance: Int): SiKramatState? {
        if (item.kind == SiKramatItemKind.MAKANAN) {
            if (balance < item.price) return null
            return state.copy(
                spentCoins = state.spentCoins + item.price,
                kenyang = up(state.kenyang, 35),
                kesenangan = up(state.kesenangan, 8)
            )
        }
        val owned = item.id in state.ownedItems
        if (!owned && balance < item.price) return null
        val bought = if (owned) state else state.copy(
            spentCoins = state.spentCoins + item.price,
            ownedItems = state.ownedItems + item.id
        )
        return when (item.kind) {
            SiKramatItemKind.TOPI -> bought.copy(hatId = item.id)
            SiKramatItemKind.PAKAIAN -> bought.copy(outfitId = item.id)
            SiKramatItemKind.RUANGAN -> bought.copy(roomId = item.id)
            SiKramatItemKind.MAKANAN -> bought
        }
    }

    /** Suasana hati dari status terendah, untuk ekspresi dan pesan. */
    fun mood(state: SiKramatState): String = when {
        state.energi < 30 -> "ngantuk"
        state.kenyang < 30 -> "lapar"
        state.kebersihan < 30 -> "kotor"
        state.kesenangan < 30 -> "bosan"
        state.kenyang > 70 && state.kesenangan > 70 -> "senang"
        else -> "biasa"
    }
}
