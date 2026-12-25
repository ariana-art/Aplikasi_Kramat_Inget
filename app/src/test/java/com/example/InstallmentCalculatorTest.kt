package com.example

import com.example.data.model.InstallmentRequest
import com.example.data.model.computeInstallment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallmentCalculatorTest {

    /**
     * Contoh sesuai kebutuhan lapangan:
     * (5.000.000 + 12%) / 25 minggu + simpanan, dengan 12% = 2% x 6 bulan.
     */
    @Test
    fun rumusPlafonPlusMarginDibagiPeriodeMingguPlusSimpanan() {
        val result = computeInstallment(
            InstallmentRequest(
                plafon = 5_000_000L,
                marginPercentPerMonth = 2.0,
                tenorMonths = 6,
                periode = 25, // 25 minggu
                simpananWajib = 0L,
                simpanLain = 0L
            )
        )
        // total margin = 2% x 6 bulan = 12%
        assertEquals(12.0, result.totalMarginPercent, 0.0001)
        // margin per bulan = 5.000.000 x 2% = 100.000
        assertEquals(100_000L, result.marginPerMonth)
        // total margin = 5.000.000 x 12% = 600.000
        assertEquals(600_000L, result.marginNominal)
        // pokok + margin = 5.600.000
        assertEquals(5_600_000L, result.pokokPlusMargin)
        // angsuran/minggu = 5.600.000 / 25 = 224.000
        assertEquals(224_000L, result.angsuranPerPeriode)
        assertEquals(200_000L, result.pokokPerPeriode)
        assertEquals(833_333L, result.pokokPerBulan)
        assertEquals(5_600_000L, result.totalSetoranPeriode)
        assertTrue(result.isComplete)
    }

    @Test
    fun simpananWajibDanSimpanLainDitambahkanPerMinggu() {
        val result = computeInstallment(
            InstallmentRequest(
                plafon = 5_000_000L,
                marginPercentPerMonth = 2.0,
                tenorMonths = 6,
                periode = 25,
                simpananWajib = 50_000L,
                simpanLain = 10_000L
            )
        )
        assertEquals(60_000L, result.totalSimpanan)
        // 224.000 + 60.000 = 284.000
        assertEquals(284_000L, result.angsuranPerPeriode)
        assertEquals(7_100_000L, result.totalSetoranPeriode)
    }

    @Test
    fun totalMarginMengikutiMarginPerBulanKaliTenor() {
        val result = computeInstallment(
            InstallmentRequest(
                plafon = 1_000_000L,
                marginPercentPerMonth = 1.0,
                tenorMonths = 12,
                periode = 50
            )
        )
        assertEquals(12.0, result.totalMarginPercent, 0.0001)
        assertEquals(120_000L, result.marginNominal)
        // (1.000.000 + 120.000) / 50 = 22.400
        assertEquals(22_400L, result.angsuranPerPeriode)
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
        assertEquals(0L, result.totalSetoranPeriode)
        assertEquals(25_000L, result.totalSimpanan)
        assertFalse(result.isComplete)
    }

    @Test
    fun inputKosongMenghasilkanNol() {
        val result = computeInstallment(InstallmentRequest())
        assertEquals(0L, result.angsuranPerPeriode)
        assertEquals(0L, result.marginNominal)
        assertEquals(0L, result.totalSimpanan)
        assertEquals(0.0, result.totalMarginPercent, 0.0001)
        assertFalse(result.isComplete)
    }
}