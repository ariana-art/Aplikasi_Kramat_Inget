package com.example

import com.example.game.SiKramatLogic
import com.example.game.SiKramatState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SiKramatLogicTest {

    @Test
    fun koinDariKerjaNyataTidakDobel() {
        // 3 tagihan lunas dan 4 report terkirim, dihitung ulang hasilnya sama.
        val earned = SiKramatLogic.earnedCoins(paidBillCount = 3, sentReportCount = 4, miniGameCoins = 7)
        assertEquals(3 * 10 + 4 * 5 + 7, earned)
        assertEquals(earned, SiKramatLogic.earnedCoins(3, 4, 7))
        assertEquals(earned - 20, SiKramatLogic.coinBalance(earned, spent = 20))
        assertEquals(0, SiKramatLogic.coinBalance(earned = 10, spent = 50))
    }

    @Test
    fun levelNaikDariTotalKoinDiperoleh() {
        assertEquals(1, SiKramatLogic.levelFor(0))
        assertEquals(1, SiKramatLogic.levelFor(149))
        assertEquals(2, SiKramatLogic.levelFor(150))
        assertTrue(SiKramatLogic.levelProgress(75) in 0.49f..0.51f)
    }

    @Test
    fun statusBerkurangPerlahanDanTidakMati() {
        val start = SiKramatState(kenyang = 80, kebersihan = 80, energi = 80, kesenangan = 80, lastMillis = 1_000L)
        val afterDay = SiKramatLogic.decayed(start, 1_000L + 24L * 3_600_000L)
        assertEquals(32, afterDay.kenyang)
        assertTrue(afterDay.kebersihan < 80)
        val afterYear = SiKramatLogic.decayed(start, 1_000L + 365L * 24L * 3_600_000L)
        assertEquals(SiKramatLogic.STAT_FLOOR, afterYear.kenyang)
        assertEquals(SiKramatLogic.STAT_FLOOR, afterYear.energi)
    }

    @Test
    fun aksiDasarMenaikkanStatusTanpaMelewatiSeratus() {
        val state = SiKramatState(kenyang = 95, kebersihan = 90, energi = 90)
        assertEquals(100, SiKramatLogic.feed(state).kenyang)
        assertEquals(100, SiKramatLogic.bathe(state).kebersihan)
        assertEquals(100, SiKramatLogic.sleep(state).energi)
    }

    @Test
    fun beliBarangMengurangiKoinDanMemakai() {
        val item = SiKramatLogic.itemById("kopiah_hitam")!!
        val state = SiKramatState()
        assertNull(SiKramatLogic.buyOrEquip(state, item, balance = 10))
        val bought = SiKramatLogic.buyOrEquip(state, item, balance = 100)!!
        assertEquals(60, bought.spentCoins)
        assertEquals("kopiah_hitam", bought.hatId)
        assertTrue("kopiah_hitam" in bought.ownedItems)
        // Memakai lagi barang yang sudah dimiliki tidak mengurangi koin.
        val again = SiKramatLogic.buyOrEquip(bought, item, balance = 0)!!
        assertEquals(60, again.spentCoins)
    }

    @Test
    fun misiHarianHadiahSekaliPerHari() {
        var state = SiKramatLogic.completeMission(SiKramatState(), "misi_makan", "2027-01-02")
        assertEquals(3, state.missionCoins)
        state = SiKramatLogic.completeMission(state, "misi_makan", "2027-01-02")
        assertEquals(3, state.missionCoins)
        state = SiKramatLogic.completeMission(state, "misi_makan", "2027-01-03")
        assertEquals(6, state.missionCoins)
        assertEquals(setOf("misi_makan"), SiKramatLogic.missionsDoneOn(state, "2027-01-03"))
        assertTrue(SiKramatLogic.missionsDoneOn(state, "2027-01-04").isEmpty())
        // Koin misi masuk total diperoleh tanpa mengubah rumus kerja lama.
        assertEquals(10 + 5 + 6, SiKramatLogic.earnedCoins(1, 1, 0, state.missionCoins))
    }

    @Test
    fun ruanganMengikutiJamBilaBelumMemilih() {
        val state = SiKramatState()
        assertEquals("ruang_pagi", SiKramatLogic.effectiveRoomId(state, 7))
        assertEquals("ruang_siang", SiKramatLogic.effectiveRoomId(state, 13))
        assertEquals("ruang_senja", SiKramatLogic.effectiveRoomId(state, 17))
        assertEquals("ruang_malam", SiKramatLogic.effectiveRoomId(state, 21))
        val chosen = state.copy(roomId = "ruang_taman", roomChosen = true)
        assertEquals("ruang_taman", SiKramatLogic.effectiveRoomId(chosen, 21))
    }

    @Test
    fun beliPakaianDanMainanTersimpanDiState() {
        val sarung = SiKramatLogic.itemById("sarung")!!
        val bola = SiKramatLogic.itemById("bola")!!
        var state = SiKramatLogic.buyOrEquip(SiKramatState(), sarung, balance = 200)!!
        assertEquals("sarung", state.clothingId)
        state = SiKramatLogic.buyOrEquip(state, bola, balance = 200)!!
        assertEquals("bola", state.toyId)
        assertEquals(150, state.spentCoins)
    }

    @Test
    fun miniGameMenambahKoinSekali() {
        val state = SiKramatLogic.finishMiniGame(SiKramatState(), score = 12)
        assertEquals(12, state.miniGameCoins)
        assertEquals(100, state.kesenangan)
    }
}
