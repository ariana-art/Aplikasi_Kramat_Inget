package com.example

import com.example.data.model.InstallmentRequest
import com.example.data.model.computeInstallment
import org.junit.Assert.assertEquals
import org.junit.Test

class InstallmentCalculatorTest {

    @Test
    fun angsuranMengikutiRumusPlafonMarginPeriodePlusSimpanan() {
        val result = computeInstallment(
            InstallmentRequest(
                plafon = 1_000_000L,
                marginPercentPerMonth = 1.0,
                tenorMonths = 12,
                periode = 50,
                simpananWajib = 25_000L,
                simpanLain = 5_000L
            )
        )
        // margin nominal = 1.000.000 x 1% = 10.000
        assertEquals(10_000L, result.marginNominal)
        // total simpanan = 25.000 + 5.000
        assertEquals(30_000L, result.totalSimpanan)
        // angsuran = 10.000 / 50 + 30.000 = 30.200
        assertEquals(30_200L, result.angsuranPerPeriode)
        // pokok per bulan = 1.000.000 / 12
        assertEquals(83_333L, result.pokokPerBulan)
        // total margin selama tenor = 10.000 x 12
        assertEquals(120_000L, result.totalMarginSelamaTenor)
        // total setoran = 30.200 x 50
        assertEquals(1_510_000L, result.totalSetoranPeriode)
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
        assertEquals(25_000L, result.totalSimpanan)
        assertEquals(false, result.isComplete)
    }

    @Test
    fun inputKosongMenghasilkanNol() {
        val result = computeInstallment(InstallmentRequest())
        assertEquals(0L, result.angsuranPerPeriode)
        assertEquals(0L, result.marginNominal)
        assertEquals(0L, result.totalSimpanan)
        assertEquals(false, result.isComplete)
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