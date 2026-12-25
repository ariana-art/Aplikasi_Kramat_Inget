package com.example.data.model

/**
 * Input untuk Kalkulator Angsuran.
 *
 * [periode] dihitung dalam **minggu** (mis. 25 minggu, 50 minggu, 75 minggu).
 *
 * Rumus (revisi):
 *   1. Total margin (%)  = Margin per bulan (%) x Tenor (bulan)
 *   2. Margin (Rp)       = Plafon x Total margin (%)
 *   3. Angsuran / minggu = (Plafon + Margin) / Jumlah Periode (minggu) + Simpanan
 *      dengan Simpanan   = Simpanan Wajib + Simpan Lain
 *
 * Contoh: Plafon 5.000.000, margin 2%/bulan, tenor 6 bulan, periode 25 minggu
 *   -> total margin 12% = Rp 600.000
 *   -> angsuran/minggu = (5.000.000 + 600.000) / 25 = Rp 224.000 + simpanan
 *
 * [marginPercentPerMonth] diisi dalam persen per bulan, mis. 2.0 berarti 2%.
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
    /** Margin per bulan (%) x tenor (bulan) -> mis. 2% x 6 = 12%. */
    val totalMarginPercent: Double = 0.0,
    /** Plafon x margin per bulan -> nilai margin satu bulan (Rp). */
    val marginPerMonth: Long = 0L,
    /** Plafon x total margin (%) -> total margin selama tenor (Rp). */
    val marginNominal: Long = 0L,
    /** Simpanan Wajib + Simpan Lain. */
    val totalSimpanan: Long = 0L,
    /** Plafon + total margin. */
    val pokokPlusMargin: Long = 0L,
    /** Hasil utama: (Plafon + Margin) / periode (minggu) + total simpanan. */
    val angsuranPerPeriode: Long = 0L,
    /** Pokok yang dibayar tiap minggu (plafon / periode). */
    val pokokPerPeriode: Long = 0L,
    /** Informasi tambahan: plafon / tenor. */
    val pokokPerBulan: Long = 0L,
    /** Informasi tambahan: angsuran per minggu x periode. */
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

    // Total margin = margin per bulan x tenor (mis. 2% x 6 bulan = 12%)
    val totalMarginPercent = marginPercent * tenor
    val marginPerMonth = Math.round(plafon.toDouble() * marginPercent / 100.0)
    val marginNominal = Math.round(plafon.toDouble() * totalMarginPercent / 100.0)
    val pokokPlusMargin = plafon + marginNominal

    val totalSimpanan = simpananWajib + simpanLain

    // Angsuran per minggu = (plafon + margin) / jumlah periode + simpanan
    val angsuranPerPeriode = if (periode > 0) {
        Math.round(pokokPlusMargin.toDouble() / periode + totalSimpanan)
    } else {
        0L
    }

    return InstallmentResult(
        totalMarginPercent = totalMarginPercent,
        marginPerMonth = marginPerMonth,
        marginNominal = marginNominal,
        totalSimpanan = totalSimpanan,
        pokokPlusMargin = pokokPlusMargin,
        angsuranPerPeriode = angsuranPerPeriode,
        pokokPerPeriode = if (periode > 0) plafon / periode else 0L,
        pokokPerBulan = if (tenor > 0) plafon / tenor else 0L,
        totalSetoranPeriode = if (periode > 0) angsuranPerPeriode * periode else 0L
    )
}