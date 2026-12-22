package id.huruf.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import java.util.Calendar

/**
 * Lapisan transparan di atas beranda tempat kucing [CatWorld] berkeliaran.
 * Pijakannya diambil dari posisi tulisan beranda. Hanya menangkap sentuhan di badan kucing.
 */
class CatStage(ctx: Context) : View(ctx) {

    var dotColor: Int = Color.WHITE
    /** Sumber pijakan: view tulisan di beranda. */
    var ledgeViews: () -> List<View> = { emptyList() }

    private val p = Look.dp(ctx, 5).coerceAtLeast(3)
    private val world = CatWorld(isNight = {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        h >= 23 || h < 6
    })
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var tick = 0
    private var running = false
    private val loop = object : Runnable {
        override fun run() {
            if (++tick % 12 == 1) updateLedges()
            world.step()
            invalidate()
            if (running) postDelayed(this, 70)
        }
    }

    init { contentDescription = "kucing" }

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

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        world.resize(w / p, h / p)
        updateLedges()
    }

    private fun updateLedges() {
        if (world.gw == 0) return
        val me = IntArray(2)
        getLocationInWindow(me)
        val loc = IntArray(2)
        val list = ArrayList<CatWorld.Surf>()
        for (v in ledgeViews()) {
            if (!v.isShown || v.width == 0) continue
            v.getLocationInWindow(loc)
            val top = loc[1] - me[1] + v.paddingTop
            val left = loc[0] - me[0] + v.paddingLeft
            val right = loc[0] - me[0] + v.width - v.paddingRight
            list.add(CatWorld.Surf(top / p, left / p, right / p))
        }
        world.setLedges(list)
    }

    // ---------- sentuhan ----------

    private fun hitLocal(lx: Float, ly: Float): Boolean {
        val b = world.box()
        val m = Look.dp(context, 10)
        return lx >= b[0] * p - m && lx <= b[2] * p + m && ly >= b[1] * p - m && ly <= b[3] * p + m
    }

    /** Untuk MainActivity: apakah titik layar ini mengenai kucing? */
    fun hitCat(rawX: Float, rawY: Float): Boolean {
        if (!isShown) return false
        if (passThrough?.invoke(rawX, rawY) == true) return false
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        return hitLocal(rawX - loc[0], rawY - loc[1])
    }

    /** Titik layar yang harus diteruskan ke bawah (mis. baris aplikasi), walau kucing ada di situ. */
    var passThrough: ((Float, Float) -> Boolean)? = null

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> return hitLocal(e.x, e.y) && passThrough?.invoke(e.rawX, e.rawY) != true
            MotionEvent.ACTION_UP -> { world.poke(); performClick() }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }

    // ---------- gambar ----------

    override fun onDraw(c: Canvas) {
        val gw = world.gw
        if (gw == 0) return
        val r = p * 0.4f
        val half = p / 2f
        val red = Color.red(dotColor); val g = Color.green(dotColor); val b = Color.blue(dotColor)
        for ((k, v) in world.levels) {
            paint.color = Color.argb((v * 255).toInt(), red, g, b)
            c.drawCircle((k % gw) * p + half, (k / gw) * p + half, r * (0.75f + 0.25f * v), paint)
        }
    }
}
