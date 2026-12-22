package id.huruf.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BirdWorldTest {
    private val ledges = listOf(
        BirdWorld.Surf(40, 10, 60),   // tanggal / kalender
        BirdWorld.Surf(120, 15, 50),  // nama aplikasi
        BirdWorld.Surf(140, 15, 45),
    )

    @Test fun birdsStayOnScreenAndUseManyPlaces() {
        for (seed in 1..10) {
            val w = BirdWorld(Random(seed))
            w.resize(110, 200)
            w.setLedges(ledges)
            val landed = HashSet<Int>()
            val poses = HashSet<BirdWorld.Pose>()
            repeat(6000) {
                w.step()
                for (b in w.birds) {
                    poses.add(b.pose)
                    for ((x, y) in w.dots(b)) {
                        assertTrue("x=$x seed=$seed", x in 0 until w.gw)
                        assertTrue("y=$y seed=$seed", y in 0 until w.gh)
                    }
                    if (b.pose == BirdWorld.Pose.SIT) landed.add(b.y.toInt())
                }
            }
            assertTrue("seed $seed hinggap di $landed", landed.size >= 3)
            assertTrue("seed $seed pose $poses", poses.containsAll(BirdWorld.Pose.entries))
        }
    }

    @Test fun perchedBirdStandsOnASurface() {
        val w = BirdWorld(Random(3))
        w.resize(110, 200)
        w.setLedges(ledges)
        val tops = ledges.map { it.top.toFloat() } + (w.gh - 1f)
        repeat(4000) {
            w.step()
            for (b in w.birds) if (b.pose == BirdWorld.Pose.SIT || b.pose == BirdWorld.Pose.PECK) {
                assertTrue("y=${b.y}", b.y in tops)
            }
        }
    }

    @Test fun birdLeavesWhenLedgeDisappears() {
        val w = BirdWorld(Random(7), count = 1)
        w.resize(110, 200)
        w.setLedges(ledges)
        // tunggu sampai hinggap di pijakan nama aplikasi
        var n = 0
        while (!(w.birds[0].pose == BirdWorld.Pose.SIT && w.birds[0].y == 120f) && n++ < 50000) w.step()
        if (w.birds[0].y != 120f) return // tidak pernah ke sana dengan seed ini: tidak relevan
        w.setLedges(ledges.filter { it.top != 120 })
        repeat(400) { w.step() }
        assertTrue(w.birds[0].y != 120f)
    }

    @Test fun spritesHaveSameSize() {
        for (s in listOf(BirdWorld.SIT, BirdWorld.PECK, BirdWorld.HOP, BirdWorld.FLY_UP, BirdWorld.FLY_DOWN)) {
            assertEquals(BirdWorld.H, s.size)
            s.forEach { assertEquals(BirdWorld.W, it.length) }
        }
    }
}
