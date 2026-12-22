package id.huruf.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceTest {
    @Test fun rupiah() {
        assertEquals("Rp 5.480.000", Money.rp(5_480_000))
        assertEquals("−Rp 46.040", Money.rp(-46_040))
        assertEquals("Rp 0", Money.rp(0))
    }

    @Test fun singkat() {
        assertEquals("5,5 jt", Money.rpk(5_480_000))
        assertEquals("11 jt", Money.rpk(11_000_000))
        assertEquals("245 rb", Money.rpk(245_000))
        assertEquals("1,2 M", Money.rpk(1_200_000_000))
    }

    @Test fun bulan() {
        assertEquals("2026-11", Money.shift("2026-12", -1))
        assertEquals("2027-01", Money.shift("2026-12", 1))
        assertEquals("2025-12", Money.shift("2026-01", -1))
        assertEquals("Desember 2026", Money.monthName("2026-12"))
        assertEquals("Sab 26 Des", Money.dayLabel("2026-12-26"))
    }

    @Test fun perubahan() {
        assertEquals(10, Money.change(110, 100))
        assertEquals(-50, Money.change(50, 100))
        assertNull(Money.change(5, 0))
    }
}
