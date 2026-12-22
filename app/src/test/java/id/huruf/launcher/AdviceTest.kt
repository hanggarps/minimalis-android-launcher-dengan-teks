package id.huruf.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdviceTest {
    private fun data(
        months: Map<String, Pair<Long, Long>>,
        bank: List<Pair<String, Long>> = listOf("BCA" to 10_000_000L),
        catOut: Map<String, List<Pair<String, Long>>> = emptyMap(),
        upcoming: List<FinanceData.Job> = emptyList(),
        unpaid: Long = 0,
        tabungan: List<Pair<String, Long>> = listOf("Darurat" to 100_000L),
    ) = FinanceData("2026-12-22T10:00", "2026-12-22", months, emptyMap(), catOut, emptyMap(), bank, emptyList(),
        tabungan, upcoming, upcoming.size, unpaid)

    private val job = FinanceData.Job("2026-12-28", "09.00", "", "Baby", "Dewi", "", 900_000, 100_000, 800_000)
    private val normal = mapOf("2026-09" to (6_000_000L to 4_000_000L), "2026-10" to (6_000_000L to 4_000_000L),
        "2026-11" to (6_000_000L to 4_000_000L))

    @Test fun defisitPalingAtas() {
        val d = data(normal + ("2026-12" to (3_000_000L to 5_000_000L)),
            catOut = mapOf("2026-12" to listOf("Alat" to 2_000_000L)), upcoming = listOf(job))
        val t = Advice.tips(d, "2026-12")
        assertEquals(Advice.Level.BAD, t.first().level)
        assertTrue(t.first().text.startsWith("Defisit Rp 2.000.000"))
        assertTrue(t.any { it.text.contains("Alat") })
    }

    @Test fun danaDaruratDanTagihan() {
        val d = data(normal + ("2026-12" to (6_000_000L to 4_000_000L)), bank = listOf("BCA" to 2_000_000L),
            upcoming = listOf(job), unpaid = 800_000)
        val t = Advice.tips(d, "2026-12", max = 10)
        assertTrue(t.any { it.level == Advice.Level.BAD && it.text.contains("minggu") })
        assertTrue(t.any { it.text.contains("Dewi") && it.text.contains("Rp 800.000") })
        assertTrue(t.any { it.level == Advice.Level.GOOD })   // 33% tersisa
    }

    @Test fun sepiJobDanBulanLalu() {
        val d = data(normal + ("2026-12" to (6_000_000L to 4_000_000L)))
        assertTrue(Advice.tips(d, "2026-12", 10).any { it.text.contains("30 hari") })
        // bulan lalu: tidak ada saran tentang keadaan sekarang
        assertTrue(Advice.tips(d, "2026-11", 10).none { it.text.contains("30 hari") || it.text.contains("Saldo") })
    }

    @Test fun tanggal() {
        assertEquals("2027-01-21", Advice.plusDays("2026-12-22", 30))
    }
}
