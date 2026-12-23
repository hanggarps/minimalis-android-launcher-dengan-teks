package id.huruf.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.min

/**
 * Tombol konsol genggam retro: D-pad di kiri, A/B di kanan, SELECT/START di tengah bawah.
 * Semua digambar garis + titik, mengikuti warna launcher.
 */
class ConsolePad(ctx: Context) : View(ctx) {
    enum class Key { UP, DOWN, LEFT, RIGHT, A, B, SELECT, START }

    var fg = 0xFFEDEDED.toInt()
    var dim = 0xFF777777.toInt()
    var typeface: Typeface? = null
    var onKey: (Key) -> Unit = {}
    private var pressed: Key? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val r = RectF()
    private val d = resources.displayMetrics.density

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (150 * d).toInt())

    // tata letak (dihitung dari ukuran view)
    private val padCx get() = width * 0.22f
    private val padCy get() = height * 0.42f
    private val arm get() = min(width * 0.075f, 22 * d)
    private val aCx get() = width * 0.84f
    private val aCy get() = height * 0.34f
    private val bCx get() = width * 0.66f
    private val bCy get() = height * 0.50f
    private val btnR get() = min(width * 0.068f, 21 * d)
    private val selCx get() = width * 0.40f
    private val startCx get() = width * 0.60f
    private val pillY get() = height * 0.86f

    override fun onDraw(c: Canvas) {
        p.strokeWidth = 1.4f * d
        // D-pad: salib dengan sudut membulat
        val a = arm; val half = a * 0.55f
        path.reset()
        path.moveTo(padCx - half, padCy - a * 1.6f); path.lineTo(padCx + half, padCy - a * 1.6f)
        path.lineTo(padCx + half, padCy - half); path.lineTo(padCx + a * 1.6f, padCy - half)
        path.lineTo(padCx + a * 1.6f, padCy + half); path.lineTo(padCx + half, padCy + half)
        path.lineTo(padCx + half, padCy + a * 1.6f); path.lineTo(padCx - half, padCy + a * 1.6f)
        path.lineTo(padCx - half, padCy + half); path.lineTo(padCx - a * 1.6f, padCy + half)
        path.lineTo(padCx - a * 1.6f, padCy - half); path.lineTo(padCx - half, padCy - half); path.close()
        p.style = Paint.Style.STROKE; p.color = fg
        c.drawPath(path, p)
        // panah kecil + titik tengah
        p.style = Paint.Style.FILL
        for ((k, dx, dy) in listOf(Triple(Key.UP, 0f, -1f), Triple(Key.DOWN, 0f, 1f), Triple(Key.LEFT, -1f, 0f), Triple(Key.RIGHT, 1f, 0f))) {
            p.color = if (pressed == k) fg else dim
            c.drawCircle(padCx + dx * a * 1.05f, padCy + dy * a * 1.05f, if (pressed == k) 3.2f * d else 2.2f * d, p)
        }
        p.color = dim; c.drawCircle(padCx, padCy, 1.6f * d, p)

        // A dan B
        button(c, aCx, aCy, "A", Key.A)
        button(c, bCx, bCy, "B", Key.B)

        // SELECT / START: pil miring kecil
        pill(c, selCx, "SELECT", Key.SELECT)
        pill(c, startCx, "START", Key.START)

        // kisi speaker titik-titik di pojok kanan bawah
        p.style = Paint.Style.FILL; p.color = dim
        for (row in 0 until 3) for (col in 0 until 4) {
            c.drawCircle(width * 0.80f + col * 6 * d + row * 3 * d, height * 0.78f + row * 6 * d, 1.1f * d, p)
        }
    }

    private fun button(c: Canvas, cx: Float, cy: Float, label: String, k: Key) {
        p.style = if (pressed == k) Paint.Style.FILL else Paint.Style.STROKE
        p.color = fg
        c.drawCircle(cx, cy, btnR, p)
        p.style = Paint.Style.FILL
        p.color = if (pressed == k) dim else fg
        p.textAlign = Paint.Align.CENTER; p.textSize = 13 * d; p.typeface = typeface
        val fm = p.fontMetrics
        c.drawText(label, cx, cy - (fm.ascent + fm.descent) / 2f, p)
    }

    private fun pill(c: Canvas, cx: Float, label: String, k: Key) {
        val w = 15 * d; val h = 5 * d
        c.save(); c.rotate(-24f, cx, pillY - 8 * d)
        r.set(cx - w, pillY - 8 * d - h, cx + w, pillY - 8 * d + h)
        p.style = if (pressed == k) Paint.Style.FILL else Paint.Style.STROKE
        p.color = fg
        c.drawRoundRect(r, h, h, p)
        c.restore()
        p.style = Paint.Style.FILL; p.color = dim
        p.textAlign = Paint.Align.CENTER; p.textSize = 8.5f * d; p.typeface = typeface
        c.drawText(label, cx, pillY + 9 * d, p)
    }

    private fun keyAt(x: Float, y: Float): Key? {
        val a = arm
        if (abs(x - padCx) < a * 1.9f && abs(y - padCy) < a * 1.9f) {
            val dx = x - padCx; val dy = y - padCy
            if (abs(dx) < a * 0.4f && abs(dy) < a * 0.4f) return null
            return if (abs(dx) > abs(dy)) (if (dx > 0) Key.RIGHT else Key.LEFT) else (if (dy > 0) Key.DOWN else Key.UP)
        }
        fun near(cx: Float, cy: Float, rad: Float) = (x - cx) * (x - cx) + (y - cy) * (y - cy) < rad * rad
        if (near(aCx, aCy, btnR * 1.5f)) return Key.A
        if (near(bCx, bCy, btnR * 1.5f)) return Key.B
        if (near(selCx, pillY, 22 * d)) return Key.SELECT
        if (near(startCx, pillY, 22 * d)) return Key.START
        return null
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { pressed = keyAt(e.x, e.y); invalidate(); return pressed != null }
            MotionEvent.ACTION_UP -> {
                val k = pressed; pressed = null; invalidate()
                if (k != null) { performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY); onKey(k) }
            }
            MotionEvent.ACTION_CANCEL -> { pressed = null; invalidate() }
        }
        return true
    }
}

/**
 * Tab Games dalam bingkai konsol genggam retro: layar berisi daftar game (kursor ▶),
 * D-pad atas/bawah memilih, A membuka, B kembali ke Home, START menambah game, SELECT membuka menu game.
 */
class GamesPage(
    private val ctx: Context,
    private val prefs: Prefs,
    private val dark: Boolean,
    private val onLaunch: (AppItem) -> Unit,
    private val onMenu: (AppItem) -> Unit,
    private val onAdd: () -> Unit,
    private val onBack: () -> Unit,
) {
    private val fg = Look.fg(dark)
    private val dim = Look.dim(dark)
    private val tf = Look.typeface(prefs)
    private fun dp(v: Int) = Look.dp(ctx, v)
    private var sel = 0
    private val rows = ArrayList<TextView>()
    private lateinit var scroll: ScrollView
    private var games: List<AppItem> = emptyList()

    private fun text(sp: Float, color: Int = fg) = TextView(ctx).apply {
        setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); typeface = tf; includeFontPadding = false
    }

    fun build(list: List<AppItem>): View {
        games = list
        sel = prefs.str("gameSel")?.let { k -> list.indexOfFirst { it.key == k } }?.takeIf { it >= 0 } ?: 0
        val d = ctx.resources.displayMetrics.density

        // badan konsol: sudut kanan bawah lebih bulat, seperti konsol genggam lama
        val body = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setStroke(Math.max(1, (1.4f * d).toInt()), fg)
                setColor(Look.bg(dark))
                cornerRadii = floatArrayOf(14 * d, 14 * d, 14 * d, 14 * d, 52 * d, 52 * d, 14 * d, 14 * d)
            }
            setPadding(dp(16), dp(14), dp(16), dp(10))
        }

        // bingkai layar
        val bezel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setStroke(Math.max(1, (1 * d).toInt()), dim)
                cornerRadii = floatArrayOf(8 * d, 8 * d, 8 * d, 8 * d, 28 * d, 28 * d, 8 * d, 8 * d)
            }
            setPadding(dp(12), dp(8), dp(12), dp(12))
        }
        val head = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(View(ctx).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(fg) }
        }, LinearLayout.LayoutParams(dp(6), dp(6)).apply { marginEnd = dp(6) })
        head.addView(text(9f, dim).apply { text = "POWER" }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(text(9f, dim).apply { text = "DOT MATRIX · ${list.size} GAME" }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        bezel.addView(head, full())

        // layar: daftar game
        val screen = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply { cornerRadius = 4 * d; setStroke(Math.max(1, (1 * d).toInt()), dim) }
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val listBox = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        rows.clear()
        if (list.isEmpty()) {
            listBox.addView(text(14f, dim).apply {
                text = "BELUM ADA GAME\n\ntekan START untuk menambah"
                gravity = Gravity.CENTER; setPadding(0, dp(30), 0, dp(30))
            }, full())
        }
        for ((i, app) in list.withIndex()) {
            val t = text(17f).apply {
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(7), 0, dp(7))
                setOnClickListener { select(i); onLaunch(app) }
                setOnLongClickListener { select(i); onMenu(app); true }
            }
            rows.add(t)
            listBox.addView(t, full())
        }
        scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(listBox, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        screen.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        bezel.addView(screen, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(6) })
        body.addView(bezel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // nama konsol (tidak meniru merek mana pun)
        body.addView(text(13f).apply {
            text = "HURUF  ·  pocket"; typeface = Typeface.create(tf, Typeface.BOLD_ITALIC)
            setPadding(dp(2), dp(10), 0, dp(4))
        }, full())

        val pad = ConsolePad(ctx).apply {
            this.fg = this@GamesPage.fg; this.dim = this@GamesPage.dim; typeface = tf
            onKey = { k -> key(k) }
        }
        body.addView(pad, full())
        render()
        return body
    }

    private fun full() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun select(i: Int) {
        if (games.isEmpty()) return
        sel = i.coerceIn(0, games.size - 1)
        prefs.put("gameSel", games[sel].key)
        render()
        val r = rows[sel]
        scroll.post {
            val top = r.top; val bottom = r.bottom
            if (top < scroll.scrollY) scroll.smoothScrollTo(0, top)
            else if (bottom > scroll.scrollY + scroll.height) scroll.smoothScrollTo(0, bottom - scroll.height)
        }
    }

    private fun render() {
        for ((i, t) in rows.withIndex()) {
            val on = i == sel
            t.text = (if (on) "▶ " else "   ") + Apps.label(prefs, games[i])
            t.setTextColor(if (on) fg else dim)
        }
    }

    private fun key(k: ConsolePad.Key) {
        when (k) {
            ConsolePad.Key.UP -> select(sel - 1)
            ConsolePad.Key.DOWN -> select(sel + 1)
            ConsolePad.Key.LEFT -> select(sel - 5)
            ConsolePad.Key.RIGHT -> select(sel + 5)
            ConsolePad.Key.A -> games.getOrNull(sel)?.let(onLaunch)
            ConsolePad.Key.B -> onBack()
            ConsolePad.Key.START -> onAdd()
            ConsolePad.Key.SELECT -> games.getOrNull(sel)?.let(onMenu)
        }
    }
}
