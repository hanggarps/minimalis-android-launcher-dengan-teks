package id.huruf.launcher

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

/**
 * Otak kucing jalan-jalan, tanpa kode Android (bisa diuji di JVM biasa).
 *
 * Dunia = grid [gw] x [gh] titik. Pijakan ([Surf]) = lantai + bagian atas tulisan beranda.
 * Dinding kiri/kanan bisa dipanjat. Setiap [step] memajukan satu bingkai (±70 ms) dan
 * mengisi [levels]: indeks titik -> terang 0..1 (yang padam meredup pelan seperti LED).
 */
class CatWorld(private val rnd: Random = Random.Default, private val isNight: () -> Boolean = { false }) {

    data class Surf(val y: Int, val x0: Int, val x1: Int)

    enum class Pose { WALK, SIT, SLEEP, CLIMB, AIR, HAPPY }

    var gw = 0; private set
    var gh = 0; private set
    var surfs: List<Surf> = emptyList(); private set

    // x = kolom kiri sprite, y = baris pijakan (kaki tepat di atasnya)
    var x = 0f; private set
    var y = 0f; private set
    var pose = Pose.SIT; private set
    private var facing = 1
    private var wall = 0
    private var vy = 0f
    private var frame = 0
    private var tick = 0
    private var blink = 0
    private var placed = false

    private sealed class Step {
        class Walk(val toX: Int) : Step()
        class Sit(var t: Int) : Step()
        class Sleep(var t: Int) : Step()
        class Happy(var t: Int) : Step()
        class Climb(val toY: Int, val side: Int) : Step()
        class Jump(val ex: Float, val ey: Float) : Step() {
            var t = 0; var dur = 10; var sx = 0f; var sy = 0f; var started = false
        }
        object Fall : Step()
    }
    private val queue = ArrayDeque<Step>()

    val levels = HashMap<Int, Float>()
    private val litNow = HashSet<Int>()

    fun resize(w: Int, h: Int) {
        gw = w; gh = h
        if (!placed && gw > WALK_W + 2) {
            x = rnd.nextInt(0, gw - WALK_W).toFloat()
            y = gh.toFloat()
            placed = true
        }
        x = x.coerceIn(0f, max(0, gw - WALK_W).toFloat())
        y = y.coerceAtMost(gh.toFloat())
        levels.clear()
        setLedges(emptyList())
    }

    /** Pijakan tulisan (lantai ditambahkan otomatis). Yang terlalu tinggi/pendek dibuang. */
    fun setLedges(ledges: List<Surf>) {
        val list = ArrayList<Surf>()
        list.add(Surf(gh, 0, gw))
        for (l in ledges) {
            val x0 = max(0, l.x0); val x1 = minOf(gw, l.x1)
            if (l.y in (WALK_H + 2) until (gh - 2) && x1 - x0 >= 6) list.add(Surf(l.y, x0, x1))
        }
        surfs = list
    }

    /** Kotak sprite saat ini dalam satuan titik: kiri, atas, kanan, bawah. */
    fun box(): IntArray {
        val s = sprite()
        val w = s[0].length; val h = s.size
        val left = drawX(w)
        val top = y.toInt() - h
        return intArrayOf(left, top, left + w, top + h)
    }

    /** Diketuk: kalau sedang di pijakan, kucing berhenti dan senang. */
    fun poke() {
        if (pose == Pose.CLIMB || pose == Pose.AIR) return
        queue.clear()
        queue.add(Step.Happy(HAPPY_T))
    }

    // ---------- bantuan ----------

    private fun center() = x.toInt() + WALK_W / 2

    fun surfUnder(): Surf? {
        val c = center()
        val yy = y.toInt()
        return surfs.firstOrNull { it.y == yy && c >= it.x0 - 1 && c <= it.x1 }
    }

    private fun grounded() = pose != Pose.CLIMB && pose != Pose.AIR

    private fun startFall() {
        queue.clear()
        vy = 0f
        queue.add(Step.Fall)
    }

    private fun r(a: Int, b: Int) = if (b <= a) a else rnd.nextInt(a, b)

    /** Memilih kegiatan berikutnya. */
    private fun plan() {
        val cur = surfUnder() ?: run { startFall(); return }
        val maxX = max(cur.x0, cur.x1 - WALK_W)
        val onFloor = cur.y == gh
        val p = rnd.nextFloat()
        when {
            isNight() && p < 0.65f -> queue.add(Step.Sleep(r(300, 700)))
            p < 0.26f -> queue.add(Step.Walk(r(cur.x0, maxX + 1)))
            p < 0.40f -> queue.add(Step.Sit(r(40, 120)))
            p < 0.48f -> queue.add(Step.Sleep(r(150, 320)))
            p < 0.74f -> {
                // lompat ke pijakan lain yang tidak terlalu jauh
                val cands = surfs.filter { it != cur && abs(it.y - cur.y) in 1..18 }
                if (cands.isEmpty()) { queue.add(Step.Sit(30)); return }
                val t = cands[rnd.nextInt(cands.size)]
                val tMax = max(t.x0, t.x1 - WALK_W)
                val tx = x.toInt().coerceIn(t.x0, tMax)
                val from = tx.coerceIn(cur.x0, maxX)
                if (from != x.toInt()) queue.add(Step.Walk(from))
                queue.add(Step.Sit(6))
                queue.add(Step.Jump(tx.toFloat(), t.y.toFloat()))
            }
            onFloor -> {
                // pilih tulisan tujuan, panjat dinding yang paling dekat dengannya, lalu lompat
                val tall = surfs.filter { it.y < gh - 6 }
                if (tall.isEmpty() || rnd.nextFloat() < 0.15f) {
                    // sesekali memanjat sedikit untuk iseng, lalu turun lagi
                    val side = if (center() < gw / 2) -1 else 1
                    queue.add(Step.Walk(if (side < 0) 0 else gw - WALK_W))
                    queue.add(Step.Climb(r(gh - 30, gh - 12), side))
                    queue.add(Step.Climb(gh, side))
                    return
                }
                val target = tall[rnd.nextInt(tall.size)]
                val side = if (target.x0 <= gw - target.x1) -1 else 1
                val gap = if (side < 0) target.x0 else gw - target.x1
                if (gap > 30) { queue.add(Step.Sit(20)); return }   // terlalu jauh dari dinding
                queue.add(Step.Walk(if (side < 0) 0 else gw - WALK_W))
                queue.add(Step.Climb(target.y - 2, side))
                val tx = if (side < 0) target.x0 else max(target.x0, target.x1 - WALK_W)
                queue.add(Step.Jump(tx.toFloat(), target.y.toFloat()))
            }
            else -> {
                // di atas tulisan: jalan ke ujung lalu terjun
                val tx = if (rnd.nextBoolean()) cur.x0 - WALK_W / 2 - 1 else cur.x1 - WALK_W / 2 + 1
                queue.add(Step.Walk(tx.coerceIn(0, gw - WALK_W)))
            }
        }
    }

    // ---------- satu bingkai ----------

    fun step() {
        if (gw == 0 || gh == 0) return
        tick++
        if (blink > 0) blink-- else if (rnd.nextInt(60) == 0) blink = 2

        if (queue.isEmpty()) plan()
        when (val s = queue.firstOrNull()) {
            is Step.Walk -> {
                pose = Pose.WALK
                val cx = x.toInt()
                if (cx == s.toX) queue.removeFirst()
                else {
                    facing = if (s.toX > cx) 1 else -1
                    if (tick % 2 == 0) { x += facing; frame++ }
                    if (surfUnder() == null) startFall()
                }
            }
            is Step.Sit -> { pose = Pose.SIT; if (--s.t <= 0) queue.removeFirst() }
            is Step.Sleep -> { pose = Pose.SLEEP; if (--s.t <= 0) queue.removeFirst() }
            is Step.Happy -> { pose = Pose.HAPPY; if (--s.t <= 0) queue.removeFirst() }
            is Step.Climb -> {
                pose = Pose.CLIMB
                wall = s.side
                x = if (s.side < 0) 0f else (gw - WALK_H).toFloat()
                run {
                    val cy = y.toInt()
                    if (cy == s.toY) queue.removeFirst()
                    else { y += if (s.toY < cy) -1 else 1; frame++ }
                }
                if (queue.firstOrNull() !is Step.Climb && y.toInt() >= gh) {
                    // turun sampai lantai: kembali berdiri
                    x = x.coerceIn(0f, (gw - WALK_W).toFloat())
                    wall = 0
                    pose = Pose.SIT
                }
            }
            is Step.Jump -> {
                pose = Pose.AIR
                if (!s.started) {
                    if (wall != 0) x = x.coerceIn(0f, (gw - WALK_W).toFloat())
                    s.sx = x; s.sy = y; s.started = true
                    s.dur = (8 + hypot(s.ex - x, s.ey - y) * 0.55f).toInt()
                    facing = if (s.ex >= x) 1 else -1
                    wall = 0
                }
                s.t++
                val f = (s.t.toFloat() / s.dur).coerceAtMost(1f)
                val arc = 3f + abs(s.ex - s.sx) * 0.12f
                x = s.sx + (s.ex - s.sx) * f
                y = s.sy + (s.ey - s.sy) * f - 4f * arc * f * (1 - f)
                if (f >= 1f) {
                    x = s.ex; y = s.ey
                    queue.removeFirst()
                    pose = Pose.SIT
                    if (surfUnder() == null) startFall()
                }
            }
            Step.Fall -> {
                pose = Pose.AIR
                wall = 0
                vy = (vy + 0.3f).coerceAtMost(2.2f)
                val ny = y + vy
                val c = center()
                val land = surfs.filter { it.y >= y.toInt() && it.y <= ny && c >= it.x0 - 1 && c <= it.x1 }
                    .minByOrNull { it.y }
                if (land != null) {
                    y = land.y.toFloat(); vy = 0f
                    queue.removeFirst()
                    queue.addFirst(Step.Sit(10))
                    pose = Pose.SIT
                } else if (ny >= gh) {
                    y = gh.toFloat(); vy = 0f
                    queue.removeFirst()
                    pose = Pose.SIT
                } else {
                    y = ny
                }
            }
            null -> {}
        }
        if (grounded() && pose != Pose.WALK && tick % 12 == 6 && surfUnder() == null) {
            // pijakannya hilang (mis. daftar aplikasi berubah)
            startFall()
        }
        compose()
    }

    // ---------- sprite ----------

    private fun drawX(w: Int) = x.toInt().coerceIn(0, max(0, gw - w))

    private fun sprite(): Array<String> = when (pose) {
        Pose.WALK -> flip(if (frame % 2 == 0) WALK_A else WALK_B, facing < 0)
        Pose.AIR -> flip(WALK_B, facing < 0)
        Pose.SIT -> if (blink > 0) SIT_BLINK else if ((tick / 20) % 4 == 0) SIT_TAIL else SIT
        Pose.HAPPY -> if ((tick / 3) % 2 == 0) SIT_BLINK else SIT_BLINK_TAIL
        Pose.SLEEP -> LOAF
        Pose.CLIMB -> flip(if (frame % 2 == 0) CLIMB_A else CLIMB_B, wall < 0)
    }

    private fun compose() {
        litNow.clear()
        val s = sprite()
        val w = s[0].length
        val h = s.size
        val left = drawX(w)
        val top = y.toInt() - h
        stamp(s, left, top)
        when (pose) {
            Pose.SLEEP -> for (k in 0..1) {
                val st = ((tick / 8) + k * 3) % 6
                stamp(Z, left + w - 1 + st / 2 + k, top - 1 - st)
            }
            Pose.HAPPY -> {
                val st = (queue.firstOrNull() as? Step.Happy)?.let { HAPPY_T - it.t } ?: 0
                stamp(HEART, left + 2, top - 5 - st / 5)
            }
            else -> {}
        }
        val iter = levels.entries.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            if (e.key !in litNow) {
                val v = e.value * 0.55f
                if (v < 0.04f) iter.remove() else e.setValue(v)
            }
        }
        for (k in litNow) levels[k] = 1f
    }

    private fun stamp(sp: Array<String>, x0: Int, y0: Int) {
        for ((yy, line) in sp.withIndex()) for ((xx, ch) in line.withIndex()) {
            if (ch != '#') continue
            val cx = x0 + xx; val cy = y0 + yy
            if (cx in 0 until gw && cy in 0 until gh) litNow.add(cy * gw + cx)
        }
    }

    companion object {
        const val HAPPY_T = 26

        val WALK_A = arrayOf(
            "........#.#",
            "#......####",
            ".#.....##.#",
            "..#########",
            "..########.",
            "..#.#...#.#",
        )
        val WALK_B = arrayOf(
            "........#.#",
            "#......####",
            ".#.....##.#",
            "..#########",
            "..########.",
            "...#.#.#.#.",
        )
        val WALK_W = WALK_A[0].length
        val WALK_H = WALK_A.size

        val SIT = arrayOf(
            "#.....#..",
            "##...##..",
            "#######..",
            "#.###.#..",
            "#######.#",
            ".#####..#",
            ".##.##.##",
        )
        val SIT_TAIL = arrayOf(
            "#.....#..",
            "##...##..",
            "#######.#",
            "#.###.#.#",
            "#######.#",
            ".#####.#.",
            ".##.##.#.",
        )
        val SIT_BLINK = arrayOf(
            "#.....#..",
            "##...##..",
            "#######..",
            "#######..",
            "#.###.#.#",
            ".#####..#",
            ".##.##.##",
        )
        val SIT_BLINK_TAIL = arrayOf(
            "#.....#..",
            "##...##..",
            "#######.#",
            "#######.#",
            "#.###.#.#",
            ".#####.#.",
            ".##.##.#.",
        )
        val LOAF = arrayOf(
            "..#.#.....",
            ".#####....",
            "##..######",
            "##########",
        )
        val Z = arrayOf("###", ".#.", "###")
        val HEART = arrayOf(".#.#.", "#####", ".###.", "..#..")

        /** Putar 90° berlawanan jarum jam: kepala ke atas, kaki ke kanan (dinding kanan). */
        fun rotate(s: Array<String>): Array<String> {
            val h = s.size; val w = s[0].length
            return Array(w) { i -> String(CharArray(h) { j -> s[j][w - 1 - i] }) }
        }

        fun flip(s: Array<String>, on: Boolean) = if (!on) s else Array(s.size) { s[it].reversed() }

        val CLIMB_A = rotate(WALK_A)
        val CLIMB_B = rotate(WALK_B)
    }
}
