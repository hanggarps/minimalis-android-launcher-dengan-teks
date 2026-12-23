package id.huruf.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeTest {
    @Test fun teksKotak() {
        assertEquals("BCA", GlyphView.badgeText("BCA mobile"))
        assertEquals("LIV", GlyphView.badgeText("Livin' by Mandiri"))
        assertEquals("DANA", GlyphView.badgeText("DANA"))
        assertEquals("BRI", GlyphView.badgeText("BRImo"))
    }
}
