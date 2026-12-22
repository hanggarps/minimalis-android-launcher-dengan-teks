package id.huruf.launcher

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Data ringkasan keuangan dari Apps Script (lihat apps-script/Code.gs). Logika murni tanpa Android,
 * supaya bisa diuji di JVM; pembacaan JSON-nya ada di [Finance].
 */
data class FinanceData(
    val stamp: String,
    val today: String,
    /** "yyyy-MM" → (masuk, keluar) */
    val months: Map<String, Pair<Long, Long>>,
    /** "yyyy-MM" → (job jadi, job batal) */
    val jobMonths: Map<String, Pair<Int, Int>>,
    val catOut: Map<String, List<Pair<String, Long>>>,
    val catIn: Map<String, List<Pair<String, Long>>>,
    val bank: List<Pair<String, Long>>,
    val dana: List<Pair<String, Long>>,
    val tabungan: List<Pair<String, Long>>,
    val upcoming: List<Job>,
    val upcomingCount: Int,
    val unpaid: Long,
    /** Job dari awal bulan lalu ke depan (skrip versi 2); kosong pada skrip lama. */
    val jobs: List<Job> = emptyList(),
) {
    data class Job(
        val date: String, val t1: String, val t2: String, val jenis: String, val cust: String,
        val lok: String, val total: Long, val paid: Long, val sisa: Long,
    )

    /** Job per tanggal "yyyy-MM-dd" untuk kalender beranda; memakai jadwal ke depan bila skrip lama. */
    fun jobsByDate(): Map<String, List<Job>> = (jobs.ifEmpty { upcoming }).groupBy { it.date }

    fun inOut(ym: String) = months[ym] ?: (0L to 0L)
    val totalSaldo: Long get() = bank.sumOf { it.second }
}

object Money {
    private val BLN = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus",
        "September", "Oktober", "November", "Desember")
    private val BS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val HARI = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")

    /** 5480000 → "Rp 5.480.000"; negatif memakai tanda minus asli (−). */
    fun rp(n: Long): String {
        val s = abs(n).toString().reversed().chunked(3).joinToString(".").reversed()
        return (if (n < 0) "−" else "") + "Rp $s"
    }

    /** Singkat: 5480000 → "5,5 jt", 245000 → "245 rb". */
    fun rpk(n: Long): String {
        val a = abs(n); val sign = if (n < 0) "−" else ""
        fun one(v: Double) = (Math.round(v * 10) / 10.0).toString().removeSuffix(".0").replace('.', ',')
        return sign + when {
            a >= 1_000_000_000 -> one(a / 1e9) + " M"
            a >= 1_000_000 -> one(a / 1e6) + " jt"
            a >= 1_000 -> (a / 1000.0).roundToLong().toString() + " rb"
            else -> a.toString()
        }
    }

    fun ym(y: Int, m0: Int) = "%04d-%02d".format(y, m0 + 1)
    fun shift(ym: String, d: Int): String {
        val y = ym.substring(0, 4).toInt(); val m = ym.substring(5, 7).toInt() - 1 + d
        return ym(y + Math.floorDiv(m, 12), Math.floorMod(m, 12))
    }
    fun monthName(ym: String) = BLN[ym.substring(5, 7).toInt() - 1] + " " + ym.substring(0, 4)
    fun monthShort(m0: Int) = BS[m0]

    /** "2026-12-26" → "Sab 26 Des". */
    fun dayLabel(date: String): String {
        val y = date.substring(0, 4).toInt(); val m = date.substring(5, 7).toInt(); val d = date.substring(8, 10).toInt()
        val c = java.util.Calendar.getInstance().apply { clear(); set(y, m - 1, d) }
        return HARI[c.get(java.util.Calendar.DAY_OF_WEEK) - 1] + " " + d + " " + BS[m - 1]
    }

    /** Perubahan persen dari [prev] ke [cur]; null kalau tidak bisa dibandingkan. */
    fun change(cur: Long, prev: Long): Int? = if (prev == 0L) null else Math.round((cur - prev) * 100.0 / abs(prev)).toInt()
}
