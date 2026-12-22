package id.huruf.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.os.SystemClock
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Kaset dot matrix: dua gulungan pita dari titik-titik yang berputar saat lagu diputar. */
class CassetteView(ctx: Context) : View(ctx) {
    var color = 0xFFEDEDED.toInt()
    var dim = 0xFF777777.toInt()
    var playing = false
    /** 0..1: posisi lagu; gulungan kiri mengecil, kanan membesar. */
    var progress = 0f
    private var angle = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private val d = resources.displayMetrics.density

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        setMeasuredDimension(width, (width * 0.56f).toInt())
    }

    fun tick() { if (playing) { angle += 0.09f; invalidate() } }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * d; p.color = color
        // badan kaset
        r.set(p.strokeWidth, p.strokeWidth, w - p.strokeWidth, h - p.strokeWidth)
        c.drawRoundRect(r, 10 * d, 10 * d, p)
        // label
        p.color = dim
        r.set(w * 0.08f, h * 0.1f, w * 0.92f, h * 0.7f)
        c.drawRoundRect(r, 6 * d, 6 * d, p)
        // jendela pita
        r.set(w * 0.3f, h * 0.34f, w * 0.7f, h * 0.58f)
        c.drawRoundRect(r, 4 * d, 4 * d, p)
        // trapesium bawah
        p.color = color
        val y0 = h * 0.8f
        c.drawLine(w * 0.22f, h, w * 0.27f, y0, p); c.drawLine(w * 0.27f, y0, w * 0.73f, y0, p); c.drawLine(w * 0.73f, y0, w * 0.78f, h, p)
        // gulungan: cincin titik yang berputar, besar pita sesuai posisi lagu
        val cy = h * 0.46f
        val pitch = w * 0.019f
        reel(c, w * 0.32f, cy, 1f - progress, pitch, angle)
        reel(c, w * 0.68f, cy, progress, pitch, angle * 0.8f)
        // garis pita di antara gulungan
        p.style = Paint.Style.FILL; p.color = dim
        var x = w * 0.36f
        while (x < w * 0.64f) { c.drawCircle(x, cy + h * 0.17f, pitch * 0.16f, p); x += pitch * 0.8f }
    }

    private fun reel(c: Canvas, cx: Float, cy: Float, amount: Float, pitch: Float, a: Float) {
        p.style = Paint.Style.FILL
        val hub = 3
        val rings = hub + 1 + (amount * 3).toInt()
        for (ring in 1..rings) {
            val rad = ring * pitch
            val n = (2 * Math.PI * rad / pitch).toInt().coerceAtLeast(6)
            for (k in 0 until n) {
                val t = a * (if (ring <= hub) 1f else 0.6f) + k * 2 * Math.PI.toFloat() / n
                // jari-jari gulungan: 3 titik terang di cincin dalam
                val spoke = ring <= hub && k % (n / 3).coerceAtLeast(1) == 0
                p.color = if (ring <= hub) (if (spoke) color else dim) else color
                p.alpha = if (ring <= hub && !spoke) 70 else 255
                c.drawCircle(cx + rad * cos(t), cy + rad * sin(t), pitch * (if (ring <= hub) 0.2f else 0.26f), p)
            }
        }
        p.alpha = 255
    }
}

/** Spektrum retro: batang titik dari bawah dengan titik puncak yang turun pelan. */
class SpectrumView(ctx: Context) : View(ctx) {
    var color = 0xFFEDEDED.toInt()
    var playing = false
    private val cols = 16
    private val rows = 8
    private val level = FloatArray(cols)
    private val goal = FloatArray(cols)
    private val peak = FloatArray(cols)
    private val next = LongArray(cols)
    private val rnd = Random(System.nanoTime())
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        setMeasuredDimension(width, (width / cols.toFloat() * rows * 0.62f).toInt())
    }

    fun tick() {
        val now = SystemClock.uptimeMillis()
        for (i in 0 until cols) {
            if (!playing) goal[i] = 0f
            else if (now >= next[i]) {
                // bas di kiri lebih tinggi, seperti equalizer
                val bias = 1f - i / (cols * 1.6f)
                goal[i] = (rnd.nextFloat() * 0.85f + 0.15f) * bias
                next[i] = now + 90 + rnd.nextInt(260)
            }
            level[i] += (goal[i] - level[i]) * (if (goal[i] > level[i]) 0.5f else 0.15f)
            peak[i] = if (level[i] > peak[i]) level[i] else (peak[i] - 0.012f).coerceAtLeast(0f)
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val pw = width.toFloat() / cols; val ph = height.toFloat() / rows
        val rad = min(pw, ph) * 0.3f
        for (i in 0 until cols) {
            val n = (level[i] * rows + 0.3f).toInt()
            val pk = (peak[i] * rows).toInt().coerceIn(0, rows - 1)
            for (r in 0 until rows) {
                p.color = color
                p.alpha = when { r < n -> 255; r == pk && peak[i] > 0.02f -> 200; else -> 28 }
                c.drawCircle(pw * (i + 0.5f), height - ph * (r + 0.5f), rad, p)
            }
        }
    }
}

/**
 * Tab Media: pemutar musik bergaya retro (kaset, spektrum titik, layar teks berjalan). Mengendalikan
 * aplikasi musik yang sedang aktif lewat sesi media; tidak memutar suara sendiri.
 */
class MediaPage(
    private val ctx: Context,
    private val prefs: Prefs,
    private val dark: Boolean,
    private val onOpenSource: (NowPlaying.Media?) -> Unit,
) {
    private val fg = Look.fg(dark)
    private val dim = Look.dim(dark)
    private val tf = Look.typeface(prefs)
    private fun dp(v: Int) = Look.dp(ctx, v)

    private lateinit var title: TextView
    private lateinit var artist: TextView
    private lateinit var source: TextView
    private lateinit var time: TextView
    private lateinit var bar: DotBar
    private lateinit var tape: CassetteView
    private lateinit var spectrum: SpectrumView
    private lateinit var play: GlyphView
    private var media: NowPlaying.Media? = null

    private fun text(sp: Float, color: Int = fg) = TextView(ctx).apply {
        setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); typeface = tf; includeFontPadding = false
    }

    fun build(): View {
        val page = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Look.bg(dark))
            setPadding(0, dp(8), 0, dp(8))
        }
        page.addView(text(12f, dim).apply { text = "MEDIA"; letterSpacing = 0.12f }, full())
        source = text(12f, dim).apply {
            setPadding(0, dp(4), 0, dp(14))
            setOnClickListener { onOpenSource(media) }
        }
        page.addView(source, full())

        tape = CassetteView(ctx).apply { color = fg; this.dim = this@MediaPage.dim }
        page.addView(tape, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(18); marginEnd = dp(18)
        })
        tape.setOnClickListener { onOpenSource(media) }

        // layar LCD: judul berjalan + artis + spektrum
        val lcd = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat(); setStroke(Math.max(1, dp(1)), dim)
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        title = text(18f).apply {
            isSingleLine = true; ellipsize = TextUtils.TruncateAt.MARQUEE; marqueeRepeatLimit = -1
            isSelected = true; isHorizontalFadingEdgeEnabled = true
        }
        lcd.addView(title, full())
        artist = text(13f, dim).apply { isSingleLine = true; ellipsize = TextUtils.TruncateAt.END; setPadding(0, dp(4), 0, dp(10)) }
        lcd.addView(artist, full())
        spectrum = SpectrumView(ctx).apply { color = fg }
        lcd.addView(spectrum, full())
        page.addView(lcd, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(16)
        })

        // posisi lagu: bar titik (ketuk untuk lompat) + waktu
        val pos = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bar = DotBar(ctx, 24).apply { color = fg }
        bar.setOnTouchListener { v, e ->
            if (e.action == MotionEvent.ACTION_UP) seekTo(e.x / v.width)
            true
        }
        pos.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(24)))
        time = text(12f, dim).apply { gravity = Gravity.END }
        pos.addView(time, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        page.addView(pos, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(14)
        })

        // tombol besar
        val ctrls = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        fun btn(g: GlyphView.Glyph, size: Int, act: () -> Unit) = GlyphView(ctx).apply {
            glyph = g; color = fg; iconSizePx = dp(size)
            setOnClickListener { act() }
        }
        ctrls.addView(btn(GlyphView.Glyph.PREV, 30) { media?.controller?.transportControls?.skipToPrevious() ?: onOpenSource(null) },
            LinearLayout.LayoutParams(0, dp(72), 1f))
        play = btn(GlyphView.Glyph.PLAY, 44) {
            val m = media
            when {
                m == null -> onOpenSource(null)
                m.playing -> m.controller.transportControls.pause()
                else -> m.controller.transportControls.play()
            }
        }
        // tombol putar dalam lingkaran
        play.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setStroke(Math.max(1, dp(1)), dim) }
        ctrls.addView(play, LinearLayout.LayoutParams(dp(84), dp(84)).apply { marginStart = dp(12); marginEnd = dp(12) })
        ctrls.addView(btn(GlyphView.Glyph.NEXT, 30) { media?.controller?.transportControls?.skipToNext() ?: onOpenSource(null) },
            LinearLayout.LayoutParams(0, dp(72), 1f))
        page.addView(ctrls, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12)
        })
        update(null)
        return page
    }

    private fun full() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun appName(pkg: String) = try {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) { pkg }

    /** Data lagu baru (dipanggil kira-kira tiap detik). */
    fun update(m: NowPlaying.Media?) {
        media = m
        if (m == null) {
            title.text = "— tidak ada yang diputar —"
            artist.text = "ketuk ▶ untuk membuka aplikasi musik"
            source.text = prefs.slot("media_app")?.let { "aplikasi musik: ketuk untuk membuka" } ?: "pilih aplikasi musik: ketuk ▶"
            play.glyph = GlyphView.Glyph.PLAY
            tape.playing = false; spectrum.playing = false
            bar.frac = 0f; time.text = "0:00 / 0:00"
            return
        }
        if (title.text.toString() != m.title.ifBlank { "Tanpa judul" }) title.text = m.title.ifBlank { "Tanpa judul" }
        artist.text = m.artist.ifBlank { if (m.playing) "diputar" else "dijeda" }
        source.text = (if (m.playing) "▶ " else "❚❚ ") + appName(m.pkg)
        play.glyph = if (m.playing) GlyphView.Glyph.PAUSE else GlyphView.Glyph.PLAY
        tape.playing = m.playing; spectrum.playing = m.playing
        progress()
    }

    /** Posisi lagu sekarang (ms) dan panjangnya. */
    private fun position(): Pair<Long, Long> {
        val m = media ?: return 0L to 0L
        val dur = m.controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val st = m.controller.playbackState ?: return 0L to dur
        var pos = st.position
        if (st.state == PlaybackState.STATE_PLAYING && st.lastPositionUpdateTime > 0)
            pos += ((SystemClock.elapsedRealtime() - st.lastPositionUpdateTime) * st.playbackSpeed).toLong()
        return pos.coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE) to dur
    }

    private fun fmt(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }

    private fun progress() {
        val (pos, dur) = position()
        val f = if (dur > 0) pos.toFloat() / dur else 0f
        bar.frac = f; tape.progress = f
        time.text = fmt(pos) + " / " + if (dur > 0) fmt(dur) else "--:--"
    }

    private fun seekTo(f: Float) {
        val m = media ?: return
        val dur = m.controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: return
        if (dur > 0) m.controller.transportControls.seekTo((dur * f.coerceIn(0f, 1f)).toLong())
    }

    /** Animasi (dipanggil tiap ~50 ms). */
    fun tick() {
        tape.tick(); spectrum.tick()
        if (media?.playing == true) progress()
    }
}
