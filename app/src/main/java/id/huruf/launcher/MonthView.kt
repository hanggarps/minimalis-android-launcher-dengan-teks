package id.huruf.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import kotlin.math.min

/** Latar lingkaran penuh untuk tanggal hari ini; jari-jarinya selalu muat di dalam kotaknya. */
class TodayDot(color: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    override fun draw(c: Canvas) {
        val b = bounds
        c.drawCircle(b.exactCenterX(), b.exactCenterY(), min(b.width(), b.height()) * 0.42f, p)
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Titik kecil di bawah angka tanggal: ada jadwal motret di hari itu. */
class JobMark(color: Int, private val dotPx: Float) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    override fun draw(c: Canvas) {
        val b = bounds
        c.drawCircle(b.exactCenterX(), b.bottom - dotPx * 1.6f, dotPx, p)
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Bulatan kosong (garis saja): tanda aplikasi tanpa notifikasi. */
class RingDot(color: Int, private val strokePx: Float) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; style = Paint.Style.STROKE; strokeWidth = strokePx
    }
    override fun draw(c: Canvas) {
        val b = bounds
        c.drawCircle(b.exactCenterX(), b.exactCenterY(), min(b.width(), b.height()) * 0.42f - strokePx / 2, p)
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Bar baterai dot matrix: 20 titik yang menyala sesuai persen (angkanya TextView terpisah). */
class BatteryBar(ctx: Context) : View(ctx) {

    var fg = Color.WHITE
    var textScale = 1f
    /** 0 bulat, 1 kotak, 2 hati */
    var shape = 0
    var level = -1; set(v) { field = v; invalidate() }
    var charging = false; set(v) { field = v; invalidate() }

    private val dots = 20
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val heart = android.graphics.Path()
    private val box = android.graphics.RectF()
    private var phase = 0
    private val pulse = object : Runnable {
        override fun run() {
            phase++
            invalidate()
            if (charging && isAttachedToWindow) postDelayed(this, 450)
        }
    }

    /** Jarak antar-titik dalam piksel (0 = bawaan 7dp). */
    var pitchPx = 0f
    private fun pitch() = if (pitchPx > 0f) pitchPx else Look.dp(context, 7) * textScale

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        setMeasuredDimension(resolveSize((pitch() * dots).toInt(), wSpec), (Look.dp(context, 18) * textScale).toInt())
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        removeCallbacks(pulse); post(pulse)
    }

    override fun onDetachedFromWindow() { removeCallbacks(pulse); super.onDetachedFromWindow() }

    fun update(level: Int, charging: Boolean) {
        val restart = charging && !this.charging
        this.level = level
        this.charging = charging
        if (restart) { removeCallbacks(pulse); post(pulse) }
    }

    override fun onDraw(c: Canvas) {
        if (level < 0) return
        val p = pitch()
        val cy = height / 2f
        val lit = ((level + 2) / 5).coerceIn(0, dots)
        for (i in 0 until dots) {
            val on = i < lit
            // saat mengisi, titik berikutnya berkedip pelan
            val next = charging && i == lit && phase % 2 == 0
            paint.color = fg
            paint.alpha = when {
                on -> if (level <= 15) 200 else 255
                next -> 150
                else -> 40
            }
            val cx = i * p + p / 2
            when (shape) {
                1 -> {
                    val h = p * 0.32f
                    box.set(cx - h, cy - h, cx + h, cy + h)
                    c.drawRoundRect(box, p * 0.08f, p * 0.08f, paint)
                }
                2 -> {
                    val r = p * 0.40f
                    heart.reset()
                    heart.moveTo(cx, cy + r * 0.95f)
                    heart.cubicTo(cx - r * 1.55f, cy - r * 0.05f, cx - r * 0.75f, cy - r * 1.25f, cx, cy - r * 0.45f)
                    heart.cubicTo(cx + r * 0.75f, cy - r * 1.25f, cx + r * 1.55f, cy - r * 0.05f, cx, cy + r * 0.95f)
                    heart.close()
                    c.drawPath(heart, paint)
                }
                else -> c.drawCircle(cx, cy, p * 0.36f, paint)
            }
        }
        paint.alpha = 255
    }
}
