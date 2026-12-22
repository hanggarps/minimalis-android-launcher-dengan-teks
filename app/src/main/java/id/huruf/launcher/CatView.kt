package id.huruf.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import java.util.Calendar
import kotlin.random.Random

/**
 * Kucing kecil di layar titik (dot matrix). Semua titik grid selalu terlihat samar,
 * titik yang "menyala" membentuk kucing. Perpindahan antar-bingkai dibuat lembut
 * seperti lampu LED yang meredup.
 *
 * Tingkah laku: berkedip, melirik, mengibaskan ekor, tidur (dengan "z" melayang),
 * dan senang (hati melayang) saat diketuk. Di malam hari (23.00–06.00) kucing tidur.
 */
class CatView(ctx: Context) : View(ctx) {

    var dotColor: Int = Color.WHITE
        set(v) { field = v; invalidate() }

    private val cols = 20
    private val rows = 15
    private val ox = 1   // posisi badan kucing di grid
    private val oy = 2
    private val level = FloatArray(cols * rows)
    private val lit = BooleanArray(cols * rows)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pitch = Look.dp(ctx, 6).coerceAtLeast(4)

    private enum class Mode { AWAKE, SLEEP, HAPPY }
    private var mode = Mode.AWAKE
    private var modeTicks = 0
    private var modeLen = awakeLen()
    private var tick = 0
    private var blinkIn = Random.nextInt(25, 60)
    private var blinking = 0
    private var look = 0          // -1 kiri, 0 tengah, 1 kanan
    private var lookIn = Random.nextInt(40, 90)
    private var night = false
    private var running = false

    private val loop = object : Runnable {
        override fun run() {
            step()
            if (running) postDelayed(this, 80)
        }
    }

    init {
        isClickable = true
        contentDescription = "kucing"
        setOnClickListener { poke() }
        night = isNight()
        if (night) mode = Mode.SLEEP
        compose()
        for (i in lit.indices) level[i] = if (lit[i]) 1f else 0f
    }

    /** Diketuk: kucing bangun dan senang. */
    fun poke() {
        mode = Mode.HAPPY
        modeTicks = 0
        modeLen = 24
    }

    // ---------- siklus hidup animasi ----------

    private fun setRunning(on: Boolean) {
        if (on == running) return
        running = on
        removeCallbacks(loop)
        if (on) post(loop)
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); setRunning(isShown) }
    override fun onDetachedFromWindow() { setRunning(false); super.onDetachedFromWindow() }
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        setRunning(isVisible && isAttachedToWindow)
    }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(cols * pitch, rows * pitch)

    // ---------- logika ----------

    private fun awakeLen() = Random.nextInt(450, 750)   // ±36–60 detik
    private fun sleepLen() = Random.nextInt(180, 320)   // ±15–25 detik

    private fun isNight(): Boolean {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return h >= 23 || h < 6
    }

    private fun step() {
        tick++
        modeTicks++
        if (tick % 60 == 0) night = isNight()

        when {
            mode == Mode.HAPPY && modeTicks >= modeLen -> { mode = Mode.AWAKE; modeTicks = 0; modeLen = awakeLen() }
            mode == Mode.HAPPY -> {}
            night -> mode = Mode.SLEEP
            modeTicks >= modeLen -> {
                mode = if (mode == Mode.AWAKE) Mode.SLEEP else Mode.AWAKE
                modeTicks = 0
                modeLen = if (mode == Mode.SLEEP) sleepLen() else awakeLen()
            }
        }

        if (mode == Mode.AWAKE) {
            if (blinking > 0) blinking--
            else if (--blinkIn <= 0) { blinking = 2; blinkIn = Random.nextInt(25, 70) }
            if (--lookIn <= 0) {
                look = if (look != 0) 0 else if (Random.nextBoolean()) -1 else 1
                lookIn = Random.nextInt(30, 100)
            }
        }

        compose()

        var changed = false
        for (i in level.indices) {
            val t = if (lit[i]) 1f else 0f
            val d = t - level[i]
            if (d != 0f) {
                level[i] = if (kotlin.math.abs(d) < 0.03f) t else level[i] + d * 0.45f
                changed = true
            }
        }
        if (changed) invalidate()
    }

    private fun set(x: Int, y: Int, on: Boolean = true) {
        if (x in 0 until cols && y in 0 until rows) lit[y * cols + x] = on
    }

    private fun stamp(sprite: Array<String>, x0: Int, y0: Int) {
        for ((y, line) in sprite.withIndex()) for ((x, c) in line.withIndex()) if (c == '#') set(x0 + x, y0 + y)
    }

    private fun hole(x: Int, y: Int) = set(ox + x, oy + y, false)

    private fun compose() {
        lit.fill(false)
        stamp(BODY, ox, oy)

        // mata
        val closed = mode == Mode.SLEEP || blinking > 0
        when {
            mode == Mode.HAPPY -> {          // ^ ^
                hole(2, 3); hole(1, 4); hole(3, 4)
                hole(7, 3); hole(6, 4); hole(8, 4)
            }
            closed -> { hole(2, 4); hole(3, 4); hole(6, 4); hole(7, 4) }
            else -> {
                val l = 2 + look; val r = 7 + look
                hole(l, 3); hole(l, 4); hole(r, 3); hole(r, 4)
            }
        }

        // ekor
        val tail = when {
            mode == Mode.SLEEP -> TAIL_REST
            mode == Mode.HAPPY -> if ((modeTicks / 2) % 2 == 0) TAIL_UP else TAIL_WAG
            (tick / 30) % 3 == 0 -> if ((tick / 4) % 2 == 0) TAIL_UP else TAIL_WAG
            else -> TAIL_UP
        }
        for ((x, y) in tail) set(ox + x, oy + y)

        // z melayang saat tidur
        if (mode == Mode.SLEEP) {
            for (k in 0..1) {
                val s = ((modeTicks / 7) + k * 3) % 6
                val y = 6 - s
                if (y in 0..4) stamp(Z, 12 + s / 2 + k, y)
            }
        }

        // hati melayang saat senang
        if (mode == Mode.HAPPY) {
            val y = 5 - modeTicks / 4
            if (y >= 0) stamp(HEART, 13, y)
        }
    }

    // ---------- gambar ----------

    override fun onDraw(c: Canvas) {
        val r = pitch * 0.36f
        val half = pitch / 2f
        val base = Color.red(dotColor) to Color.green(dotColor)
        for (y in 0 until rows) for (x in 0 until cols) {
            val v = level[y * cols + x]
            val a = (0.09f + 0.91f * v).coerceIn(0f, 1f)
            paint.color = Color.argb((a * 255).toInt(), base.first, base.second, Color.blue(dotColor))
            c.drawCircle(x * pitch + half, y * pitch + half, r * (0.8f + 0.2f * v), paint)
        }
    }

    private companion object {
        val BODY = arrayOf(
            ".#......#.",
            ".##....##.",
            ".########.",
            "##########",
            "##########",
            "##########",
            "####..####",
            ".########.",
            "..######..",
            ".########.",
            ".########.",
            ".########.",
            ".##.##.##.",
        )
        val TAIL_UP = listOf(9 to 12, 10 to 12, 11 to 11, 11 to 10, 11 to 9, 12 to 8)
        val TAIL_WAG = listOf(9 to 12, 10 to 12, 11 to 12, 12 to 11, 13 to 10, 13 to 9)
        val TAIL_REST = listOf(9 to 12, 10 to 12, 11 to 12, 12 to 12, 13 to 11)
        val Z = arrayOf("###", ".#.", "###")
        val HEART = arrayOf(".#.#.", "#####", ".###.", "..#..")
    }
}
