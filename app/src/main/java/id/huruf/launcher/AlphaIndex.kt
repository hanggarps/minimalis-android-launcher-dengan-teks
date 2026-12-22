package id.huruf.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.exp

/**
 * Strip huruf A–Z (+ #) di tepi kanan laci. Sentuh atau geser untuk melompat ke huruf itu.
 * Huruf yang sedang disentuh membesar dan huruf di dekatnya melengkung ke kiri.
 * Lebar view lebih besar dari stripnya supaya lengkungan muat; sentuhan hanya diterima
 * di bagian strip (kanan), sisanya diteruskan ke daftar di bawahnya.
 */
class AlphaIndex(context: Context) : View(context) {

    var fg = 0xFFEDEDED.toInt()
    var dim = 0xFF7A7A7A.toInt()
    var typeface: Typeface? = null
    /** Huruf yang ada di daftar saat ini; yang lain digambar lebih redup. */
    var present: Set<Char> = emptySet()
        set(v) { field = v; invalidate() }
    /** Dipanggil dengan huruf yang dipilih. */
    var onPick: ((Char) -> Unit)? = null

    private val letters = ('A'..'Z').toList() + '#'
    private val dp = resources.displayMetrics.density
    private val stripW = 30 * dp
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private var touchY = -1f
    private var current = -1

    private fun slot() = (height - paddingTop - paddingBottom).toFloat() / letters.size
    private fun indexAt(y: Float) = ((y - paddingTop) / slot()).toInt().coerceIn(0, letters.size - 1)

    override fun onDraw(c: Canvas) {
        val s = slot()
        val baseSize = (s * 0.62f).coerceAtMost(12 * dp)
        val cx = width - stripW / 2
        for ((i, ch) in letters.withIndex()) {
            val cy = paddingTop + s * (i + 0.5f)
            // seberapa dekat ke jari: 1 tepat di jari, 0 jauh
            val near = if (touchY < 0) 0f else exp(-((cy - touchY) / (s * 2.2f)).let { it * it })
            val x = cx - near * 34 * dp
            paint.textSize = baseSize * (1f + near * 0.9f)
            paint.typeface = typeface
            paint.isFakeBoldText = i == current
            paint.color = when {
                i == current -> fg
                ch in present -> if (touchY < 0) dim else blend(dim, fg, near)
                else -> dim and 0x00FFFFFF or (0x55 shl 24)
            }
            c.drawText(ch.toString(), x, cy - (paint.descent() + paint.ascent()) / 2, paint)
        }
    }

    private fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(sh: Int) = (((a shr sh) and 255) * (1 - t) + ((b shr sh) and 255) * t).toInt() shl sh
        return (0xFF shl 24) or ch(16) or ch(8) or ch(0)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (e.x < width - stripW * 1.2f) return false
                parent?.requestDisallowInterceptTouchEvent(true)
                move(e.y)
            }
            MotionEvent.ACTION_MOVE -> move(e.y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                touchY = -1f; current = -1; invalidate()
            }
        }
        return true
    }

    private fun move(y: Float) {
        touchY = y
        val i = indexAt(y)
        if (i != current) {
            current = i
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onPick?.invoke(letters[i])
        }
        invalidate()
    }
}
