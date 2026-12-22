package id.huruf.launcher

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Saran keuangan otomatis dari angka laporan (aturan sederhana, dihitung di HP, tanpa internet).
 * Bukan nasihat keuangan profesional; hanya membaca pola dari data sendiri.
 */
object Advice {
    enum class Level { BAD, WARN, GOOD, INFO }
    data class Tip(val level: Level, val text: String)

    /** Rata-rata masuk/keluar [n] bulan sebelum [ym] (bulan kosong tetap dihitung bila ada data sesudahnya). */
    private fun avg(d: FinanceData, ym: String, n: Int): Pair<Long, Long>? {
        val ms = (1..n).map { Money.shift(ym, -it) }.filter { it in d.months }
        if (ms.isEmpty()) return null
        return ms.sumOf { d.inOut(it).first } / ms.size to ms.sumOf { d.inOut(it).second } / ms.size
    }

    private fun pct(a: Long, b: Long) = if (b == 0L) 0 else ((a - b) * 100.0 / abs(b)).roundToInt()

    /** Saran untuk bulan [ym]; paling penting di atas, paling banyak [max]. */
    fun tips(d: FinanceData, ym: String, max: Int = 5): List<Tip> {
        val out = ArrayList<Tip>()
        val thisMonth = d.today.take(7)
        val isNow = ym == thisMonth
        val (mi, mo) = d.inOut(ym)
        val net = mi - mo
        val base = avg(d, ym, 3)

        // 1. surplus / defisit bulan ini
        val topCat = d.catOut[ym]?.firstOrNull()
        when {
            mi == 0L && mo == 0L -> Unit
            net < 0 -> out += Tip(Level.BAD, "Defisit ${Money.rp(-net)}. " +
                (topCat?.let { "Pos terbesar: ${it.first} (${Money.rp(it.second)}). Tahan dulu yang bisa ditunda." } ?: "Tahan pengeluaran yang bisa ditunda."))
            mi > 0 && mo * 100 / mi >= 90 -> out += Tip(Level.WARN,
                "${mo * 100 / mi}% pemasukan habis terpakai. Usahakan sisihkan minimal 10–20% di awal begitu uang masuk.")
            mi > 0 && net * 100 / mi >= 20 -> out += Tip(Level.GOOD,
                "Bagus, ${net * 100 / mi}% pemasukan tersisa (${Money.rp(net)}). Pindahkan sebagian ke tabungan sebelum terpakai.")
        }

        // 2. pengeluaran naik dibanding rata-rata 3 bulan
        if (base != null && base.second > 0 && mo > base.second * 12 / 10 && mo - base.second > 500_000)
            out += Tip(Level.WARN, "Pengeluaran ${pct(mo, base.second)}% di atas rata-rata 3 bulan (${Money.rpk(base.second)}/bulan).")

        // 3. kategori yang melonjak
        val prev = (1..3).map { Money.shift(ym, -it) }
        d.catOut[ym].orEmpty().map { (name, v) ->
            val a = prev.sumOf { m -> d.catOut[m]?.firstOrNull { it.first == name }?.second ?: 0L } / prev.size
            Triple(name, v, a)
        }.filter { (_, v, a) -> v - a > 300_000 && v > a * 3 / 2 }
            .maxByOrNull { it.second - it.third }
            ?.let { (name, v, a) ->
                out += Tip(Level.WARN, if (a == 0L) "$name ${Money.rp(v)} bulan ini, biasanya tidak ada. Cek apakah ini sekali saja."
                    else "$name naik jadi ${Money.rpk(v)} (biasanya ±${Money.rpk(a)}). Cek apakah perlu dikurangi.")
            }

        // 4. pemasukan turun
        if (base != null && base.first > 0 && !isNow && mi < base.first * 7 / 10)
            out += Tip(Level.WARN, "Pemasukan ${-pct(mi, base.first)}% di bawah rata-rata 3 bulan. Siapkan cadangan untuk bulan sepi.")

        // yang berikut ini tentang keadaan sekarang, hanya untuk bulan berjalan
        if (isNow) {
            // 5. dana darurat: saldo dibanding pengeluaran rata-rata
            val spend = avg(d, thisMonth, 3)?.second ?: mo
            val saldo = d.totalSaldo
            if (spend > 0) {
                val months = saldo.toDouble() / spend
                when {
                    months < 1 -> out += Tip(Level.BAD, "Saldo ${Money.rp(saldo)} hanya cukup ±${(months * 4.3).roundToInt().coerceAtLeast(0)} minggu pengeluaran. " +
                        "Targetkan dana darurat ${Money.rpk(spend * 3)} (3 bulan).")
                    months < 3 -> out += Tip(Level.WARN, "Saldo cukup ±${"%.1f".format(months).replace('.', ',')} bulan pengeluaran. " +
                        "Tambah pelan-pelan sampai ${Money.rpk(spend * 3)} (3 bulan) sebagai dana darurat.")
                    months >= 6 -> out += Tip(Level.GOOD, "Saldo cukup ±${months.roundToInt()} bulan pengeluaran. Kelebihan di atas 6 bulan bisa dipindah ke tabungan atau investasi.")
                }
            }

            // 6. tagihan yang belum masuk
            if (d.unpaid > 0) {
                val next = d.upcoming.filter { it.sisa > 0 }.minByOrNull { it.date }
                out += Tip(Level.INFO, "Sisa tagihan ${Money.rp(d.unpaid)} belum masuk." +
                    (next?.let { " Terdekat: ${it.cust.ifBlank { it.jenis }} (${Money.dayLabel(it.date)}), sisa ${Money.rp(it.sisa)}. Minta pelunasan sebelum hari H." } ?: ""))
            }

            // 7. sepi job
            val in30 = d.upcoming.count { it.date <= plusDays(d.today, 30) }
            if (in30 == 0) out += Tip(Level.WARN, "Belum ada job 30 hari ke depan. Waktunya promosi atau hubungi klien lama.")

            // 8. saldo minus di akun / dana
            (d.bank + d.dana).firstOrNull { it.second < 0 }?.let {
                out += Tip(Level.BAD, "${it.first} minus ${Money.rp(-it.second)}. Cek pencatatan atau tutup dari pos lain.")
            }

            // 9. tabungan tahun ini
            if (d.tabungan.isEmpty()) out += Tip(Level.INFO, "Belum ada setoran tabungan tahun ini. Mulai dari nominal kecil tapi rutin tiap ada pemasukan.")
        }

        val order = listOf(Level.BAD, Level.WARN, Level.INFO, Level.GOOD)
        return out.sortedBy { order.indexOf(it.level) }.take(max)
    }

    /** "2026-12-22" + 30 hari → "2027-01-21" (tanpa zona waktu). */
    fun plusDays(date: String, days: Int): String {
        val c = java.util.Calendar.getInstance().apply {
            clear(); set(date.substring(0, 4).toInt(), date.substring(5, 7).toInt() - 1, date.substring(8, 10).toInt())
            add(java.util.Calendar.DAY_OF_MONTH, days)
        }
        return "%04d-%02d-%02d".format(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH))
    }
}
