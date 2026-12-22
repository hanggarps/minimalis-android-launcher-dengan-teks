package id.huruf.launcher

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class CatWorldTest {

    private fun world(seed: Int): CatWorld {
        val w = CatWorld(Random(seed))
        w.resize(90, 160)
        // jam di atas, lalu 4 nama aplikasi rata kiri di tengah layar
        w.setLedges(listOf(
            CatWorld.Surf(30, 7, 45),
            CatWorld.Surf(75, 7, 40),
            CatWorld.Surf(88, 7, 34),
            CatWorld.Surf(101, 7, 44),
            CatWorld.Surf(114, 7, 30),
        ))
        return w
    }

    @Test
    fun catVisitsEverywhereAndStaysInside() {
        for (seed in 1..20) {
            val w = world(seed)
            val poses = HashSet<CatWorld.Pose>()
            val ledgesVisited = HashSet<Int>()
            repeat(20_000) {
                w.step()
                poses.add(w.pose)
                val b = w.box()
                assertTrue("seed $seed keluar layar: ${b.toList()}", b[0] >= 0 && b[2] <= w.gw && b[3] <= w.gh + 1)
                assertTrue("seed $seed tidak ada titik menyala", w.levels.isNotEmpty())
                if (w.pose == CatWorld.Pose.SIT || w.pose == CatWorld.Pose.WALK) w.surfUnder()?.let { ledgesVisited.add(it.y) }
            }
            println("seed $seed poses=$poses pijakan=${ledgesVisited.sorted()}")
            assertTrue("seed $seed pose kurang: $poses", poses.containsAll(listOf(CatWorld.Pose.WALK, CatWorld.Pose.SIT, CatWorld.Pose.AIR)))
        }
    }

    @Test
    fun ledgeDisappearsCatFalls() {
        val w = world(3)
        // tunggu sampai kucing di atas tulisan
        var n = 0
        while ((w.surfUnder()?.y ?: 160) == 160 || w.pose == CatWorld.Pose.AIR) { w.step(); if (++n > 50_000) error("tidak pernah naik") }
        w.setLedges(emptyList())
        repeat(200) { w.step() }
        assertTrue("harusnya jatuh ke lantai, y=${w.y}", w.y.toInt() == 160)
    }

    @Test
    fun dumpFrames() {
        val w = world(7)
        val sb = StringBuilder("GRID ${w.gw} ${w.gh}\n")
        repeat(12000) {
            w.step()
            sb.append(w.pose).append(' ')
            sb.append(w.levels.entries.joinToString(" ") { "${it.key}:${"%.2f".format(java.util.Locale.US, it.value)}" }).append('\n')
        }
        File("/tmp/catframes.txt").writeText(sb.toString())
    }
}
