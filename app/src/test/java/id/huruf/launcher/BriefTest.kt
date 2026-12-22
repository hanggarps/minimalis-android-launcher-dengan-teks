package id.huruf.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BriefTest {
    @Test fun shortMessageUnchanged() {
        assertEquals("Budi: oke", Apps.brief("Budi: oke"))
    }

    @Test fun longMessageCutAtWordWithEllipsis() {
        val b = Apps.brief("Budi: nanti jam 7 ketemu di depan stasiun ya, jangan telat")
        assertEquals("Budi: nanti jam 7 ketemu…", b)
        assertTrue(b.length <= 27)
    }

    @Test fun newlinesAndSpacesCollapsed() {
        assertEquals("a b c", Apps.brief("a\n\n b   c"))
    }

    @Test fun longWordWithoutSpacesStillCut() {
        assertEquals("x".repeat(26) + "…", Apps.brief("x".repeat(60)))
    }
}
