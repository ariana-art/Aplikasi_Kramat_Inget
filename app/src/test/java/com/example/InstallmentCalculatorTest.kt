package com.example

import com.example.data.model.InstallmentRequest
import com.example.data.model.computeInstallment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallmentCalculatorTest {

    @Test
    fun angsuranMengikutiRumusPlafonMarginPeriodeMingguPlusSimpanan() {
        val result = computeInstallment(
            InstallmentRequest(
                plafon = 1_000_000L,
                marginPercentPerMonth = 1.0,
                tenorMonths = 12,
                periode = 50, // 50 minggu
                simpananWajib = 25_000L,
                simpanLain = 5_000L
            )
        )
        // margin nominal = 1.000.000 x 1% = 10.000
        assertEquals(10_000L, result.marginNominal)
        // total simpanan = 25.000 + 5.000
        assertEquals(30_000L, result.totalSimpanan)
        // angsuran = 10.000 / 50 minggu + 30.000 = 30.200
        assertEquals(30_200L, result.angsuranPerPeriode)
        // pokok per minggu = 1.000.000 / 50
        assertEquals(20_000L, result.pokokPerPeriode)
        // setoran lengkap per minggu = (1.000.000 + 10.000) / 50 + 30.000
        assertEquals(50_200L, result.setoranLengkapPerPeriode)
        // pokok per bulan = 1.000.000 / 12
        assertEquals(83_333L, result.pokokPerBulan)
        // total margin selama tenor = 10.000 x 12
        assertEquals(120_000L, result.totalMarginSelamaTenor)
        // total setoran = 30.200 x 50
        assertEquals(1_510_000L, result.totalSetoranPeriode)
        assertTrue(result.isComplete)
    }

    @Test
    fun periode25MingguMenghasilkanAngsuranPerMinggu() {
        val result = computeInstallment(
            InstallmentRequest(
                plafon = 2_000_000L,
                marginPercentPerMonth = 2.0,
                tenorMonths = 6,
                periode = 25, // 25 minggu
                simpananWajib = 50_000L
            )
        )
        // margin nominal = 40.000 ; 40.000 / 25 = 1.600 ; + 50.000 = 51.600
        assertEquals(40_000L, result.marginNominal)
        assertEquals(51_600L, result.angsuranPerPeriode)
        // pokok per minggu = 2.000.000 / 25
        assertEquals(80_000L, result.pokokPerPeriode)
        // setoran lengkap per minggu = (2.000.000 + 40.000) / 25 + 50.000
        assertEquals(131_600L, result.setoranLengkapPerPeriode)
    }

    @Test
    fun periodeNolTidakMenghasilkanAngsuran() {
        val result = computeInstallment(
            InstallmentRequest(
                plafon = 1_000_000L,
                marginPercentPerMonth = 1.0,
                tenorMonths = 12,
                periode = 0,
                simpananWajib = 25_000L
            )
        )
        assertEquals(0L, result.angsuranPerPeriode)
        assertEquals(0L, result.pokokPerPeriode)
        assertEquals(0L, result.setoranLengkapPerPeriode)
        assertEquals(25_000L, result.totalSimpanan)
        assertFalse(result.isComplete)
    }

    @Test
    fun inputKosongMenghasilkanNol() {
        val result = computeInstallment(InstallmentRequest())
        assertEquals(0L, result.angsuranPerPeriode)
        assertEquals(0L, result.marginNominal)
        assertEquals(0L, result.totalSimpanan)
        assertFalse(result.isComplete)
    }

    @Test
    fun marginDesimalDibulatkanKeRupiahTerdekat() {
        val result = computeInstallment(
            InstallmentRequest(
                plafon = 1_000_000L,
                marginPercentPerMonth = 1.5,
                tenorMonths = 6,
                periode = 25
            )
        )
        // margin nominal = 15.000 ; 15.000 / 25 = 600
        assertEquals(15_000L, result.marginNominal)
        assertEquals(600L, result.angsuranPerPeriode)
    }
}