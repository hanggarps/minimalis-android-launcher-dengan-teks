package id.huruf.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LettersTest {
    private val list = "AABCFFGMSSWY#".toList()

    @Test fun exactLetterJumpsToFirstItem() {
        assertEquals(0, Letters.nearestPresent('A', list))
        assertEquals(4, Letters.nearestPresent('F', list))
        assertEquals(8, Letters.nearestPresent('S', list))
        assertEquals(12, Letters.nearestPresent('#', list))
    }

    @Test fun missingLetterPrefersNextOne() {
        assertEquals(4, Letters.nearestPresent('D', list)) // D, E tidak ada -> F
        assertEquals(12, Letters.nearestPresent('Z', list)) // # ada sesudah Z di strip
        assertEquals(11, Letters.nearestPresent('Z', list.dropLast(1))) // tanpa # -> mundur ke Y
    }

    @Test fun reversedListStillFindsLetter() {
        val rev = list.reversed()
        assertEquals(rev.indexOf('M'), Letters.nearestPresent('M', rev))
    }

    @Test fun emptyListGivesMinusOne() {
        assertEquals(-1, Letters.nearestPresent('A', emptyList()))
    }
}
