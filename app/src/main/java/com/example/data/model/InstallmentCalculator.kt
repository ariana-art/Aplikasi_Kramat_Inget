package com.example.data.model

/**
 * Input untuk Kalkulator Angsuran.
 *
 * [periode] dihitung dalam **minggu** (mis. 25 minggu, 50 minggu, 75 minggu).
 *
 * Rumus utama (sesuai kebutuhan lapangan):
 *   Angsuran per Periode = (Plafon x Margin% ) / Jumlah Periode (minggu) + Simpanan
 * dengan Simpanan = Simpanan Wajib + Simpan Lain.
 *
 * [marginPercentPerMonth] diisi dalam persen per bulan, mis. 1.5 berarti 1,5%.
 * [tenorMonths] dipakai untuk rincian pokok per bulan dan total margin selama tenor.
 */
data class InstallmentRequest(
    val plafon: Long = 0L,
    val marginPercentPerMonth: Double = 0.0,
    val tenorMonths: Int = 0,
    /** Jumlah periode angsuran dalam minggu. */
    val periode: Int = 0,
    val simpananWajib: Long = 0L,
    val simpanLain: Long = 0L
)

data class InstallmentResult(
    /** Plafon x Margin% (nilai margin dalam rupiah untuk satu bulan). */
    val marginNominal: Long = 0L,
    /** Simpanan Wajib + Simpan Lain. */
    val totalSimpanan: Long = 0L,
    /** Hasil utama: (margin nominal / jumlah periode minggu) + total simpanan. */
    val angsuranPerPeriode: Long = 0L,
    /** Pokok yang harus dibayar tiap periode minggu (plafon / periode). */
    val pokokPerPeriode: Long = 0L,
    /** Perkiraan setoran lengkap tiap minggu: pokok + margin + simpanan. */
    val setoranLengkapPerPeriode: Long = 0L,
    /** Informasi tambahan: plafon / tenor. */
    val pokokPerBulan: Long = 0L,
    /** Informasi tambahan: margin nominal x tenor. */
    val totalMarginSelamaTenor: Long = 0L,
    /** Informasi tambahan: angsuran per periode x periode. */
    val totalSetoranPeriode: Long = 0L
) {
    val isComplete: Boolean
        get() = angsuranPerPeriode > 0L
}

fun computeInstallment(request: InstallmentRequest): InstallmentResult {
    val plafon = request.plafon.coerceAtLeast(0L)
    val marginPercent = request.marginPercentPerMonth.coerceAtLeast(0.0)
    val tenor = request.tenorMonths.coerceAtLeast(0)
    val periode = request.periode.coerceAtLeast(0)
    val simpananWajib = request.simpananWajib.coerceAtLeast(0L)
    val simpanLain = request.simpanLain.coerceAtLeast(0L)

    val marginNominal = Math.round(plafon.toDouble() * marginPercent / 100.0)
    val totalSimpanan = simpananWajib + simpanLain

    // Angsuran per periode (minggu) = (plafon x margin%) / jumlah periode + simpanan
    val angsuranPerPeriode = if (periode > 0) {
        Math.round(plafon.toDouble() * marginPercent / 100.0 / periode + totalSimpanan)
    } else {
        0L
    }

    val pokokPerPeriode = if (periode > 0) plafon / periode else 0L

    // Setoran lengkap = pokok + margin + simpanan, per periode minggu
    val setoranLengkapPerPeriode = if (periode > 0) {
        Math.round((plafon.toDouble() + marginNominal.toDouble()) / periode + totalSimpanan)
    } else {
        0L
    }

    val pokokPerBulan = if (tenor > 0) plafon / tenor else 0L

    return InstallmentResult(
        marginNominal = marginNominal,
        totalSimpanan = totalSimpanan,
        angsuranPerPeriode = angsuranPerPeriode,
        pokokPerPeriode = pokokPerPeriode,
        setoranLengkapPerPeriode = setoranLengkapPerPeriode,
        pokokPerBulan = pokokPerBulan,
        totalMarginSelamaTenor = marginNominal * tenor,
        totalSetoranPeriode = angsuranPerPeriode * periode
    )
}