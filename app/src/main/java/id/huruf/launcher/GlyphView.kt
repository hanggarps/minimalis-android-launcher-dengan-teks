package id.huruf.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ikon garis minimalis satu warna untuk bar bawah. Digambar sendiri (kotak 24×24),
 * bukan ikon asli aplikasi. Titik kecil di kanan atas = ada notifikasi.
 */
class GlyphView(ctx: Context) : View(ctx) {

    enum class Glyph(val title: String, val pickable: Boolean = true) {
        AUTO("Otomatis"), CAMERA("Kamera"), GALLERY("Galeri"), SETTINGS("Roda gigi"),
        SPARK("Kilau"), PIN("Pin peta"), GLOBE("Globe"), CHAT("Pesan"), PHONE("Telepon"),
        MUSIC("Musik"), MAIL("Surat"), CLOCK("Jam"), HOME("Rumah"), MONEY("Uang"), LETTER("Huruf awal"),
        // tombol pemutar musik, tidak ditawarkan sebagai ikon bar bawah
        PREV("Sebelumnya", false), PLAY("Putar", false), PAUSE("Jeda", false), NEXT("Berikutnya", false),
    }

    var glyph = Glyph.LETTER; set(v) { field = v; invalidate() }
    var letter = "?"; set(v) { field = v; invalidate() }
    var color = Color.WHITE; set(v) { field = v; invalidate() }
    var badge = false; set(v) { field = v; invalidate() }
    var iconSizePx = Look.dp(ctx, 26)

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val rect = RectF()

    override fun onMeasure(w: Int, h: Int) {
        val pad = Look.dp(context, 14)
        setMeasuredDimension(resolveSize(iconSizePx + pad * 2, w), resolveSize(iconSizePx + pad * 2, h))
    }

    override fun onDraw(c: Canvas) {
        val s = iconSizePx / 24f
        c.save()
        c.translate((width - iconSizePx) / 2f, (height - iconSizePx) / 2f)
        c.scale(s, s)
        stroke.color = color
        stroke.strokeWidth = 1.6f
        fill.color = color
        draw(c, glyph)
        if (badge) c.drawCircle(21.5f, 2.5f, 2.2f, fill)
        c.restore()
    }

    private fun rr(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float) {
        rect.set(l, t, r, b); c.drawRoundRect(rect, rad, rad, stroke)
    }

    private fun draw(c: Canvas, g: Glyph) {
        path.reset()
        when (g) {
            Glyph.CAMERA -> {
                rr(c, 2.5f, 7f, 21.5f, 19.5f, 2.5f)
                path.moveTo(8f, 7f); path.lineTo(9.5f, 4.5f); path.lineTo(14.5f, 4.5f); path.lineTo(16f, 7f)
                c.drawPath(path, stroke)
                c.drawCircle(12f, 13.2f, 3.6f, stroke)
            }
            Glyph.GALLERY -> {
                rr(c, 2.5f, 4f, 21.5f, 20f, 2.5f)
                path.moveTo(3f, 17f); path.lineTo(9f, 11f); path.lineTo(13f, 15f); path.lineTo(16f, 12f); path.lineTo(21f, 17f)
                c.drawPath(path, stroke)
                c.drawCircle(16.2f, 8.2f, 1.5f, stroke)
            }
            Glyph.SETTINGS -> {
                c.drawCircle(12f, 12f, 3f, stroke)
                c.drawCircle(12f, 12f, 6.8f, stroke)
                stroke.strokeWidth = 3f
                stroke.strokeCap = Paint.Cap.BUTT
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0 + 22.5)
                    c.drawLine(12f + 6.6f * cos(a).toFloat(), 12f + 6.6f * sin(a).toFloat(),
                        12f + 9f * cos(a).toFloat(), 12f + 9f * sin(a).toFloat(), stroke)
                }
                stroke.strokeWidth = 1.6f
                stroke.strokeCap = Paint.Cap.ROUND
            }
            Glyph.SPARK -> {
                path.moveTo(12f, 2.5f)
                path.quadTo(13f, 11f, 21.5f, 12f)
                path.quadTo(13f, 13f, 12f, 21.5f)
                path.quadTo(11f, 13f, 2.5f, 12f)
                path.quadTo(11f, 11f, 12f, 2.5f)
                path.close()
                c.drawPath(path, stroke)
            }
            Glyph.PIN -> {
                path.moveTo(12f, 21.5f)
                path.cubicTo(7f, 15.5f, 5f, 12.5f, 5f, 9.5f)
                path.arcTo(RectF(5f, 2.5f, 19f, 16.5f), 180f, 180f)
                path.cubicTo(19f, 12.5f, 17f, 15.5f, 12f, 21.5f)
                path.close()
                c.drawPath(path, stroke)
                c.drawCircle(12f, 9.5f, 2.4f, stroke)
            }
            Glyph.GLOBE -> {
                c.drawCircle(12f, 12f, 9.2f, stroke)
                rect.set(7.8f, 2.8f, 16.2f, 21.2f); c.drawOval(rect, stroke)
                c.drawLine(2.8f, 12f, 21.2f, 12f, stroke)
                c.drawLine(4.6f, 7.5f, 19.4f, 7.5f, stroke)
                c.drawLine(4.6f, 16.5f, 19.4f, 16.5f, stroke)
            }
            Glyph.CHAT -> {
                path.moveTo(7f, 17f); path.lineTo(5.5f, 21f); path.lineTo(11f, 17f)
                rr(c, 2.5f, 4f, 21.5f, 17f, 3.5f)
                c.drawPath(path, stroke)
            }
            Glyph.PHONE -> {
                path.moveTo(6.5f, 3f); path.lineTo(9.5f, 3.5f); path.lineTo(10.5f, 8f); path.lineTo(8.5f, 9.5f)
                path.cubicTo(9.5f, 12f, 12f, 14.5f, 14.5f, 15.5f)
                path.lineTo(16f, 13.5f); path.lineTo(20.5f, 14.5f); path.lineTo(21f, 17.5f)
                path.cubicTo(20.5f, 20f, 18f, 21f, 16f, 20.5f)
                path.cubicTo(9.5f, 19f, 5f, 14.5f, 3.5f, 8f)
                path.cubicTo(3f, 6f, 4f, 3.5f, 6.5f, 3f)
                path.close()
                c.drawPath(path, stroke)
            }
            Glyph.MUSIC -> {
                c.drawCircle(7.5f, 17.5f, 2.6f, stroke)
                c.drawCircle(16.5f, 15.5f, 2.6f, stroke)
                path.moveTo(10.1f, 17.5f); path.lineTo(10.1f, 5.5f); path.lineTo(19.1f, 3.5f); path.lineTo(19.1f, 15.5f)
                c.drawPath(path, stroke)
            }
            Glyph.MAIL -> {
                rr(c, 2.5f, 5.5f, 21.5f, 18.5f, 2.5f)
                path.moveTo(3.5f, 7f); path.lineTo(12f, 13f); path.lineTo(20.5f, 7f)
                c.drawPath(path, stroke)
            }
            Glyph.PREV -> {
                c.drawLine(6.5f, 6.5f, 6.5f, 17.5f, stroke)
                path.moveTo(17.5f, 6.5f); path.lineTo(9.5f, 12f); path.lineTo(17.5f, 17.5f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.NEXT -> {
                c.drawLine(17.5f, 6.5f, 17.5f, 17.5f, stroke)
                path.moveTo(6.5f, 6.5f); path.lineTo(14.5f, 12f); path.lineTo(6.5f, 17.5f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.PLAY -> {
                path.moveTo(8f, 5.5f); path.lineTo(18.5f, 12f); path.lineTo(8f, 18.5f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.PAUSE -> {
                c.drawLine(9f, 6f, 9f, 18f, stroke)
                c.drawLine(15f, 6f, 15f, 18f, stroke)
            }
            Glyph.CLOCK -> {
                c.drawCircle(12f, 12f, 9.2f, stroke)
                path.moveTo(12f, 6.5f); path.lineTo(12f, 12f); path.lineTo(15.5f, 14f)
                c.drawPath(path, stroke)
            }
            Glyph.HOME -> {
                path.moveTo(3.5f, 11f); path.lineTo(12f, 3.8f); path.lineTo(20.5f, 11f)
                path.moveTo(5.8f, 9.2f); path.lineTo(5.8f, 20f); path.lineTo(18.2f, 20f); path.lineTo(18.2f, 9.2f)
                path.moveTo(10f, 20f); path.lineTo(10f, 14.5f); path.lineTo(14f, 14.5f); path.lineTo(14f, 20f)
                c.drawPath(path, stroke)
            }
            Glyph.MONEY -> {
                rr(c, 2.5f, 6f, 21.5f, 18f, 2.2f)
                c.drawCircle(12f, 12f, 2.9f, stroke)
                c.drawCircle(6.2f, 12f, 0.9f, fill)
                c.drawCircle(17.8f, 12f, 0.9f, fill)
            }
            Glyph.LETTER, Glyph.AUTO -> {
                c.drawCircle(12f, 12f, 9.2f, stroke)
                fill.textSize = 10.5f
                fill.textAlign = Paint.Align.CENTER
                fill.typeface = android.graphics.Typeface.DEFAULT
                val fm = fill.fontMetrics
                c.drawText(letter, 12f, 12f - (fm.ascent + fm.descent) / 2f, fill)
            }
        }
    }

    companion object {
        /** Tebak ikon dari nama paket aplikasi. */
        fun guess(pkg: String): Glyph {
            val p = pkg.lowercase()
            return when {
                "camera" in p || "snapcam" in p -> Glyph.CAMERA
                "gallery" in p || "photos" in p -> Glyph.GALLERY
                p == "com.android.settings" -> Glyph.SETTINGS
                p == "com.anthropic.claude" -> Glyph.SPARK
                "maps" in p || "waze" in p -> Glyph.PIN
                "firefox" in p || "mozilla" in p || "chrome" in p || "browser" in p || "opera" in p || "brave" in p -> Glyph.GLOBE
                "dialer" in p || "contacts" in p || p.endsWith(".phone") -> Glyph.PHONE
                "messag" in p || "mms" in p || "whatsapp" in p || "telegram" in p || "signal" in p || "line" == p.substringAfterLast('.') -> Glyph.CHAT
                "music" in p || "spotify" in p || "soundcloud" in p -> Glyph.MUSIC
                "android.gm" in p || "mail" in p || "email" in p -> Glyph.MAIL
                "clock" in p || "alarm" in p -> Glyph.CLOCK
                else -> Glyph.LETTER
            }
        }
    }
}
