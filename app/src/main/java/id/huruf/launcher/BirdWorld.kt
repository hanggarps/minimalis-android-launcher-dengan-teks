package id.huruf.launcher

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Dua burung pipit dot matrix. Logika murni (tanpa Android) supaya bisa diuji di JVM.
 * Koordinat dalam sel grid; y = 0 di atas. Burung berdiri dengan kaki tepat di atas sebuah permukaan:
 * tepi atas tulisan (pijakan) atau lantai (baris paling bawah).
 */
class BirdWorld(private val rnd: Random = Random(System.nanoTime()), count: Int = 2) {

    /** Permukaan: baris [top], dari kolom [left] sampai [right] (inklusif). */
    data class Surf(val top: Int, val left: Int, val right: Int)

    enum class Pose { SIT, PECK, HOP, FLY_UP, FLY_DOWN }

    class Bird {
        /** Posisi kaki (tengah bawah sprite). */
        var x = 0f
        var y = 0f
        var faceRight = true
        var pose = Pose.SIT
        internal var surf: Surf? = null
        internal var timer = 0
        // terbang
        internal var flying = false
        internal var fx0 = 0f; internal var fy0 = 0f
        internal var fx1 = 0f; internal var fy1 = 0f
        internal var ft = 0f; internal var fdur = 1f
        internal var target: Surf? = null
        internal var flapTick = 0
        internal var hopLeft = 0
    }

    var gw = 0; private set
    var gh = 0; private set
    val birds = List(count) { Bird() }
    private var ledges: List<Surf> = emptyList()
    private var placed = false

    fun resize(w: Int, h: Int) {
        gw = w; gh = h
        if (w > 0 && h > 0 && !placed) {
            placed = true
            for ((i, b) in birds.withIndex()) {
                val s = floor()
                b.surf = s
                b.x = (gw * (0.3f + 0.4f * i)).coerceIn(s.left + 4f, s.right - 4f)
                b.y = s.top.toFloat()
                b.timer = 20 + rnd.nextInt(60)
            }
        }
    }

    /** Lantai: baris terbawah selebar layar. */
    fun floor() = Surf(gh - 1, 0, gw - 1)

    fun setLedges(list: List<Surf>) {
        // hanya pijakan yang cukup lebar dan ada ruang di atasnya untuk burung
        ledges = list.filter { it.right - it.left >= W + 2 && it.top >= H + 1 && it.top < gh - 1 }
        for (b in birds) {
            val s = b.surf ?: continue
            if (!b.flying && s != floor() && ledges.none { it == s }) {
                // pijakannya hilang (tulisan berubah): terbang ke tempat lain
                takeOff(b, pickSpot(b, null))
            }
        }
    }

    /** Ketukan di dekat burung: burung kaget dan terbang pindah. */
    fun scare(cx: Float, cy: Float) {
        for (b in birds) if (!b.flying && hypot(b.x - cx, b.y - H / 2f - cy) < 12f) takeOff(b, pickSpot(b, null))
    }

    fun step() {
        if (gw <= W * 3 || gh <= H * 3) return
        for (b in birds) if (b.flying) fly(b) else perch(b)
    }

    // ---------- hinggap ----------

    private fun perch(b: Bird) {
        val s = b.surf ?: floor().also { b.surf = it }
        b.y = s.top.toFloat()
        if (b.hopLeft > 0) {
            // lompatan kecil ke samping
            b.hopLeft--
            b.pose = Pose.HOP
            val nx = b.x + if (b.faceRight) 1f else -1f
            if (nx < s.left + W / 2f || nx > s.right - W / 2f) { b.faceRight = !b.faceRight; b.hopLeft = 0 } else b.x = nx
            if (b.hopLeft == 0) b.pose = Pose.SIT
            return
        }
        if (--b.timer > 0) {
            // sesekali mematuk, menoleh, atau melompat
            when (rnd.nextInt(40)) {
                0 -> b.pose = Pose.PECK
                1 -> b.faceRight = !b.faceRight
                2 -> b.hopLeft = 1 + rnd.nextInt(3)
                3, 4 -> b.pose = Pose.SIT
            }
            return
        }
        val other = birds.firstOrNull { it !== b }
        // kadang menyusul temannya yang sedang terbang
        val follow = other != null && other.flying && rnd.nextFloat() < 0.6f
        takeOff(b, pickSpot(b, if (follow) other!!.target else null))
    }

    // ---------- terbang ----------

    /** Pilih tempat mendarat: pijakan (di atas tulisan / kalender) atau lantai, tidak menumpuk dengan teman. */
    internal fun pickSpot(b: Bird, near: Surf?): Pair<Surf, Float> {
        val choices = ArrayList<Surf>()
        if (near != null) choices.add(near)
        else {
            choices.addAll(ledges)
            choices.add(floor())
            choices.add(floor()) // lantai sedikit lebih sering
        }
        val other = birds.firstOrNull { it !== b }
        repeat(12) {
            val s = choices[rnd.nextInt(choices.size)]
            val lo = s.left + W / 2f + 1; val hi = s.right - W / 2f - 1
            if (hi <= lo) return@repeat
            val x = lo + rnd.nextFloat() * (hi - lo)
            val ox = other?.let { if (it.flying) it.fx1 else it.x }
            val oy = other?.let { if (it.flying) it.fy1 else it.y }
            val tooClose = ox != null && oy != null && abs(oy - s.top) < 1f && abs(ox - x) < W + 2
            val same = b.surf == s && abs(b.x - x) < 6
            if (!tooClose && !same) return s to x
        }
        val f = floor()
        return f to (f.left + W + rnd.nextFloat() * (f.right - f.left - 2 * W))
    }

    private fun takeOff(b: Bird, spot: Pair<Surf, Float>) {
        val (s, x) = spot
        b.flying = true
        b.target = s
        b.surf = null
        b.fx0 = b.x; b.fy0 = b.y
        b.fx1 = x; b.fy1 = s.top.toFloat()
        val d = hypot(b.fx1 - b.fx0, b.fy1 - b.fy0)
        b.fdur = max(10f, d / 1.4f)
        b.ft = 0f
        b.faceRight = b.fx1 >= b.fx0
        b.hopLeft = 0
    }

    private fun fly(b: Bird) {
        val target = b.target
        if (target != null && target != floor() && ledges.none { it == target }) {
            // tujuannya hilang di tengah jalan
            val (s, x) = pickSpot(b, null)
            b.target = s; b.fx1 = x; b.fy1 = s.top.toFloat()
        }
        b.ft += 1f / b.fdur
        val t = min(1f, b.ft)
        // busur: naik dulu lalu turun ke tujuan
        val arc = (8f + abs(b.fx1 - b.fx0) * 0.15f) * sin(PI.toFloat() * t)
        b.x = b.fx0 + (b.fx1 - b.fx0) * t
        b.y = b.fy0 + (b.fy1 - b.fy0) * t - arc
        b.y = b.y.coerceIn(H.toFloat() + 1, gh - 1f)
        b.x = b.x.coerceIn(W / 2f, gw - W / 2f)
        b.flapTick++
        b.pose = if ((b.flapTick / 2) % 2 == 0) Pose.FLY_UP else Pose.FLY_DOWN
        if (t >= 1f) {
            b.flying = false
            b.surf = b.target ?: floor()
            b.x = b.fx1; b.y = b.surf!!.top.toFloat()
            b.pose = Pose.SIT
            b.timer = 40 + rnd.nextInt(120)
        }
    }

    // ---------- gambar ----------

    /** Titik-titik menyala sebuah burung, dalam koordinat grid (kolom, baris). */
    fun dots(b: Bird): List<Pair<Int, Int>> {
        val sprite = when (b.pose) {
            Pose.SIT -> SIT
            Pose.PECK -> PECK
            Pose.HOP -> HOP
            Pose.FLY_UP -> FLY_UP
            Pose.FLY_DOWN -> FLY_DOWN
        }
        val left = (b.x - W / 2f).roundToInt()
        // baris terbawah sprite tepat di atas permukaan (kaki di baris y - 1)
        val top = b.y.roundToInt() - H
        val out = ArrayList<Pair<Int, Int>>()
        for ((r, line) in sprite.withIndex()) for ((c, ch) in line.withIndex()) {
            if (ch != '#') continue
            val cc = if (b.faceRight) c else W - 1 - c
            out.add(left + cc to top + r)
        }
        return out
    }

    companion object {
        const val W = 9
        const val H = 6
        // menghadap kanan; '#' = titik menyala, '.' = mati (celah di kepala = mata)
        val SIT = listOf(
            ".....###.",
            ".....#.##",
            "##..####.",
            ".#######.",
            "..#####..",
            "...#..#..",
        )
        val PECK = listOf(
            ".........",
            "##.......",
            ".######..",
            "..###.##.",
            "..#######",
            "...#.#..#",
        )
        val HOP = listOf(
            ".....###.",
            ".....#.##",
            "##..####.",
            ".#######.",
            "..#####..",
            ".........",
        )
        val FLY_UP = listOf(
            "...##....",
            "...###...",
            "....##.##",
            "##.######",
            "..#####..",
            ".........",
        )
        val FLY_DOWN = listOf(
            ".........",
            ".........",
            ".......##",
            "##.######",
            "..#####..",
            "...##....",
        )
    }
}
