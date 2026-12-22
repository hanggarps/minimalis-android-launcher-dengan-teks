package id.huruf.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

/**
 * Lapisan transparan tempat dua burung pipit [BirdWorld] terbang dan hinggap.
 * Tidak pernah menangkap sentuhan; ketukan di dekat burung diberitahukan lewat [scareAt].
 */
class BirdStage(ctx: Context) : View(ctx) {

    var dotColor: Int = Color.WHITE
    /** Sumber pijakan: view tulisan di beranda (nama aplikasi, tanggal, kalender). */
    var ledgeViews: () -> List<View> = { emptyList() }

    private val p = Look.dp(ctx, 3).coerceAtLeast(2)
    private val world = BirdWorld()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var tick = 0
    private var running = false
    private val loop = object : Runnable {
        override fun run() {
            if (++tick % 15 == 1) updateLedges()
            world.step()
            invalidate()
            if (running) postDelayed(this, 60)
        }
    }

    init {
        contentDescription = "burung pipit"
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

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
        val list = ArrayList<BirdWorld.Surf>()
        for (v in ledgeViews()) {
            if (!v.isShown || v.width == 0) continue
            v.getLocationInWindow(loc)
            val top = loc[1] - me[1] + v.paddingTop
            val left = loc[0] - me[0] + v.paddingLeft
            val right = loc[0] - me[0] + v.width - v.paddingRight
            list.add(BirdWorld.Surf(top / p, left / p, right / p))
        }
        world.setLedges(list)
    }

    /** Ketukan layar di (rawX, rawY): burung yang dekat terbang. */
    fun scareAt(rawX: Float, rawY: Float) {
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        world.scare((rawX - loc[0]) / p, (rawY - loc[1]) / p)
    }

    override fun onTouchEvent(e: MotionEvent) = false

    override fun onDraw(c: Canvas) {
        paint.color = dotColor
        val r = p * 0.42f
        val half = p / 2f
        for (b in world.birds) for ((x, y) in world.dots(b)) {
            c.drawCircle(x * p + half, y * p + half, r, paint)
        }
    }
}
