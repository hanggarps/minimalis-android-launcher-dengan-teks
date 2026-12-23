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
        MUSIC("Musik"), MAIL("Surat"), CLOCK("Jam"), HOME("Rumah"), MONEY("Uang"),
        GMAIL("Gmail (M)"), TABLE("Tabel · AppSheet / Sheets"), NOTE("Catatan · Docs / Keep"), CALENDAR("Kalender"),
        WHATSAPP("WhatsApp"), INSTAGRAM("Instagram"), YOUTUBE("YouTube"), TIKTOK("TikTok"), VIDEO("Video"),
        CASSETTE("Kaset"), HEADPHONES("Headphone"), RADIO("Radio"), GAME("Game"),
        WALLET("Dompet · e-wallet"), BANK("Bank"), SHOP("Belanja"), CART("Keranjang"), CALC("Kalkulator"), CHART("Grafik"),
        CLOUD("Cloud · Drive"), FOLDER("Folder · File"), DOWNLOAD("Unduh"), SLIDERS("Sunting foto"),
        CAR("Mobil · ojek"), FOOD("Makanan"), BOOK("Buku"), HEART("Hati"), USER("Orang"), BELL("Lonceng"),
        SEARCH("Cari"), LOCK("Gembok"), SUN("Cuaca"),
        BADGE("Kotak teks · BCA / Livin / DANA …"), QR("QR · QRIS"), CARD("Kartu"), PIGGY("Celengan"), RECEIPT("Struk"),
        GIFT("Hadiah"), TICKET("Tiket"), PLANE("Pesawat"), TRAIN("Kereta"), HEALTH("Kesehatan"), DUMBBELL("Olahraga"),
        MIC("Mikrofon"), PALETTE("Palet · desain"), CODE("Kode"), STAR("Bintang"), FLAG("Bendera"), PRINTER("Printer"),
        LINK("Tautan"), WIFI("Wi-Fi"), BABY("Botol bayi"),
        LETTER("Huruf awal"),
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
            Glyph.GMAIL -> {
                rr(c, 2.5f, 5f, 21.5f, 19f, 2.2f)
                path.moveTo(5.5f, 19f); path.lineTo(5.5f, 9f); path.lineTo(12f, 13.8f); path.lineTo(18.5f, 9f); path.lineTo(18.5f, 19f)
                c.drawPath(path, stroke)
            }
            Glyph.TABLE -> {
                rr(c, 3f, 4f, 21f, 20f, 2f)
                c.drawLine(3f, 9.3f, 21f, 9.3f, stroke); c.drawLine(3f, 14.6f, 21f, 14.6f, stroke)
                c.drawLine(9.5f, 4f, 9.5f, 20f, stroke)
            }
            Glyph.NOTE -> {
                rr(c, 5f, 3f, 19f, 21f, 2f)
                c.drawLine(8.5f, 8f, 15.5f, 8f, stroke); c.drawLine(8.5f, 12f, 15.5f, 12f, stroke); c.drawLine(8.5f, 16f, 12.5f, 16f, stroke)
            }
            Glyph.CALENDAR -> {
                rr(c, 3f, 5f, 21f, 20.5f, 2f)
                c.drawLine(3f, 9.5f, 21f, 9.5f, stroke)
                c.drawLine(8f, 3f, 8f, 6.5f, stroke); c.drawLine(16f, 3f, 16f, 6.5f, stroke)
                c.drawCircle(8f, 14f, 0.9f, fill); c.drawCircle(12f, 14f, 0.9f, fill); c.drawCircle(16f, 14f, 0.9f, fill)
                c.drawCircle(8f, 17.3f, 0.9f, fill); c.drawCircle(12f, 17.3f, 0.9f, fill)
            }
            Glyph.WHATSAPP -> {
                path.moveTo(7.2f, 19.3f); path.cubicTo(12.5f, 22.2f, 20.5f, 19f, 20.5f, 11.8f)
                path.cubicTo(20.5f, 7f, 16.7f, 3.3f, 12f, 3.3f); path.cubicTo(7.3f, 3.3f, 3.5f, 7f, 3.5f, 11.8f)
                path.cubicTo(3.5f, 13.6f, 4f, 15.1f, 4.9f, 16.5f); path.lineTo(3.8f, 20.4f); path.close()
                path.moveTo(9f, 8f); path.cubicTo(8.3f, 8.6f, 8.2f, 9.8f, 9f, 11.3f); path.cubicTo(10f, 13.2f, 11.6f, 14.8f, 13.5f, 15.6f)
                path.cubicTo(14.8f, 16.1f, 15.8f, 15.8f, 16.2f, 15f)
                c.drawPath(path, stroke)
            }
            Glyph.INSTAGRAM -> {
                rr(c, 3.5f, 3.5f, 20.5f, 20.5f, 5.5f)
                c.drawCircle(12f, 12f, 4f, stroke); c.drawCircle(16.8f, 7.2f, 1f, fill)
            }
            Glyph.YOUTUBE -> {
                rr(c, 2.5f, 6f, 21.5f, 18f, 4f)
                path.moveTo(10.2f, 9.3f); path.lineTo(15.2f, 12f); path.lineTo(10.2f, 14.7f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.TIKTOK -> {
                path.moveTo(13f, 4f); path.lineTo(13f, 15.5f)
                path.moveTo(13f, 4f); path.quadTo(14f, 8.2f, 18.5f, 8.4f)
                c.drawPath(path, stroke); c.drawCircle(9.8f, 15.8f, 3.2f, stroke)
            }
            Glyph.VIDEO -> {
                rr(c, 2.5f, 6.5f, 16f, 17.5f, 2f)
                path.moveTo(16f, 10.2f); path.lineTo(21.5f, 7.5f); path.lineTo(21.5f, 16.5f); path.lineTo(16f, 13.8f)
                c.drawPath(path, stroke)
            }
            Glyph.CASSETTE -> {
                rr(c, 2.5f, 5.5f, 21.5f, 18.5f, 2f)
                c.drawCircle(8.2f, 11f, 2f, stroke); c.drawCircle(15.8f, 11f, 2f, stroke)
                path.moveTo(6f, 18.5f); path.lineTo(7.5f, 15f); path.lineTo(16.5f, 15f); path.lineTo(18f, 18.5f)
                c.drawPath(path, stroke)
            }
            Glyph.HEADPHONES -> {
                path.moveTo(4.5f, 15f); path.lineTo(4.5f, 12f); path.quadTo(4.5f, 4.5f, 12f, 4.5f); path.quadTo(19.5f, 4.5f, 19.5f, 12f); path.lineTo(19.5f, 15f)
                c.drawPath(path, stroke)
                rr(c, 3.5f, 13.5f, 7.8f, 20f, 1.6f); rr(c, 16.2f, 13.5f, 20.5f, 20f, 1.6f)
            }
            Glyph.RADIO -> {
                rr(c, 3f, 8.5f, 21f, 20f, 2f)
                c.drawCircle(15.5f, 14.2f, 3f, stroke)
                c.drawLine(6f, 12.5f, 10f, 12.5f, stroke); c.drawLine(6f, 15.8f, 10f, 15.8f, stroke)
                c.drawLine(7f, 8.5f, 16.5f, 3.5f, stroke)
            }
            Glyph.GAME -> {
                rr(c, 2.5f, 7f, 21.5f, 17.5f, 5f)
                c.drawLine(7.3f, 10.2f, 7.3f, 14.4f, stroke); c.drawLine(5.2f, 12.3f, 9.4f, 12.3f, stroke)
                c.drawCircle(15.6f, 11.2f, 1.1f, fill); c.drawCircle(18f, 13.6f, 1.1f, fill)
            }
            Glyph.WALLET -> {
                rr(c, 2.5f, 6.5f, 21.5f, 19.5f, 2.5f)
                rr(c, 15f, 10.8f, 21.5f, 15.2f, 1.5f)
                c.drawCircle(17.6f, 13f, 0.9f, fill)
                path.moveTo(5f, 6.5f); path.lineTo(16.5f, 3.5f); path.lineTo(17.5f, 6.5f)
                c.drawPath(path, stroke)
            }
            Glyph.BANK -> {
                path.moveTo(3f, 9f); path.lineTo(12f, 4f); path.lineTo(21f, 9f); path.close()
                c.drawPath(path, stroke)
                for (x in listOf(6f, 10f, 14f, 18f)) c.drawLine(x, 11.5f, x, 17f, stroke)
                c.drawLine(3f, 20f, 21f, 20f, stroke)
            }
            Glyph.SHOP -> {
                path.moveTo(4.5f, 8f); path.lineTo(19.5f, 8f); path.lineTo(18.5f, 20.5f); path.lineTo(5.5f, 20.5f); path.close()
                path.moveTo(9f, 10.5f); path.lineTo(9f, 6.5f); path.quadTo(9f, 3.5f, 12f, 3.5f); path.quadTo(15f, 3.5f, 15f, 6.5f); path.lineTo(15f, 10.5f)
                c.drawPath(path, stroke)
            }
            Glyph.CART -> {
                path.moveTo(2.5f, 4f); path.lineTo(5f, 4f); path.lineTo(7.5f, 15.5f); path.lineTo(18.5f, 15.5f); path.lineTo(20.5f, 8f); path.lineTo(6.2f, 8f)
                c.drawPath(path, stroke)
                c.drawCircle(9f, 19.3f, 1.4f, stroke); c.drawCircle(17f, 19.3f, 1.4f, stroke)
            }
            Glyph.CALC -> {
                rr(c, 5f, 2.5f, 19f, 21.5f, 2.5f)
                rr(c, 8f, 5.5f, 16f, 9.5f, 1f)
                for (y in listOf(13.5f, 17.5f)) for (x in listOf(9f, 12f, 15f)) c.drawCircle(x, y, 0.95f, fill)
            }
            Glyph.CHART -> {
                path.moveTo(3.5f, 3.5f); path.lineTo(3.5f, 20.5f); path.lineTo(20.5f, 20.5f)
                path.moveTo(7f, 16f); path.lineTo(11f, 11f); path.lineTo(14f, 14f); path.lineTo(19.5f, 7.5f)
                c.drawPath(path, stroke)
            }
            Glyph.CLOUD -> {
                path.moveTo(7f, 18.5f); path.cubicTo(3.5f, 18.5f, 3f, 13.5f, 6.6f, 13f)
                path.cubicTo(7f, 8.5f, 13.5f, 7.5f, 15f, 11.2f); path.cubicTo(19f, 10.5f, 21.5f, 14f, 19.7f, 16.8f)
                path.cubicTo(19.1f, 17.9f, 18.5f, 18.5f, 17.5f, 18.5f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.FOLDER -> {
                path.moveTo(3f, 6.5f); path.quadTo(3f, 5f, 4.5f, 5f); path.lineTo(9.5f, 5f); path.lineTo(11.5f, 7.5f)
                path.lineTo(19.5f, 7.5f); path.quadTo(21f, 7.5f, 21f, 9f); path.lineTo(21f, 18f); path.quadTo(21f, 19.5f, 19.5f, 19.5f)
                path.lineTo(4.5f, 19.5f); path.quadTo(3f, 19.5f, 3f, 18f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.DOWNLOAD -> {
                path.moveTo(12f, 3.5f); path.lineTo(12f, 15f); path.moveTo(7.5f, 10.5f); path.lineTo(12f, 15f); path.lineTo(16.5f, 10.5f)
                path.moveTo(4.5f, 19.5f); path.lineTo(19.5f, 19.5f)
                c.drawPath(path, stroke)
            }
            Glyph.SLIDERS -> {
                for ((y, x) in listOf(6f to 15f, 12f to 8f, 18f to 13f)) {
                    c.drawLine(3.5f, y, 20.5f, y, stroke)
                    c.drawCircle(x, y, 2.2f, fill)
                }
            }
            Glyph.CAR -> {
                path.moveTo(3f, 16f); path.lineTo(3f, 12.5f); path.lineTo(5.5f, 7.5f); path.lineTo(18.5f, 7.5f); path.lineTo(21f, 12.5f); path.lineTo(21f, 16f); path.close()
                path.moveTo(3f, 12.5f); path.lineTo(21f, 12.5f)
                c.drawPath(path, stroke)
                c.drawCircle(7f, 18.2f, 1.8f, stroke); c.drawCircle(17f, 18.2f, 1.8f, stroke)
            }
            Glyph.FOOD -> {
                path.moveTo(5f, 3f); path.lineTo(5f, 8f); path.quadTo(5f, 10.5f, 7f, 10.5f); path.quadTo(9f, 10.5f, 9f, 8f); path.lineTo(9f, 3f)
                path.moveTo(7f, 3f); path.lineTo(7f, 21f)
                path.moveTo(16.5f, 21f); path.lineTo(16.5f, 3f); path.quadTo(19.8f, 5f, 19.8f, 12f); path.lineTo(16.5f, 12f)
                c.drawPath(path, stroke)
            }
            Glyph.BOOK -> {
                path.moveTo(12f, 6f); path.quadTo(8f, 4f, 3.5f, 5f); path.lineTo(3.5f, 19f); path.quadTo(8f, 18f, 12f, 20f)
                path.quadTo(16f, 18f, 20.5f, 19f); path.lineTo(20.5f, 5f); path.quadTo(16f, 4f, 12f, 6f); path.close()
                path.moveTo(12f, 6f); path.lineTo(12f, 20f)
                c.drawPath(path, stroke)
            }
            Glyph.HEART -> {
                path.moveTo(12f, 20f); path.cubicTo(4f, 14.5f, 2.5f, 9.5f, 5.5f, 6.5f); path.cubicTo(8f, 4.2f, 11f, 5.5f, 12f, 7.8f)
                path.cubicTo(13f, 5.5f, 16f, 4.2f, 18.5f, 6.5f); path.cubicTo(21.5f, 9.5f, 20f, 14.5f, 12f, 20f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.USER -> {
                c.drawCircle(12f, 8.5f, 3.8f, stroke)
                path.moveTo(4.5f, 20.5f); path.quadTo(5f, 14f, 12f, 14f); path.quadTo(19f, 14f, 19.5f, 20.5f)
                c.drawPath(path, stroke)
            }
            Glyph.BELL -> {
                path.moveTo(6f, 16.5f); path.lineTo(6f, 11f); path.quadTo(6f, 5f, 12f, 5f); path.quadTo(18f, 5f, 18f, 11f); path.lineTo(18f, 16.5f)
                path.lineTo(19.5f, 18f); path.lineTo(4.5f, 18f); path.close()
                path.moveTo(10f, 20.5f); path.quadTo(12f, 22f, 14f, 20.5f); path.moveTo(12f, 3f); path.lineTo(12f, 5f)
                c.drawPath(path, stroke)
            }
            Glyph.SEARCH -> {
                c.drawCircle(10.5f, 10.5f, 6.5f, stroke); c.drawLine(15.3f, 15.3f, 20.5f, 20.5f, stroke)
            }
            Glyph.LOCK -> {
                rr(c, 5f, 10.5f, 19f, 20.5f, 2f)
                path.moveTo(8f, 10.5f); path.lineTo(8f, 7.5f); path.quadTo(8f, 3.5f, 12f, 3.5f); path.quadTo(16f, 3.5f, 16f, 7.5f); path.lineTo(16f, 10.5f)
                c.drawPath(path, stroke)
            }
            Glyph.SUN -> {
                c.drawCircle(12f, 12f, 4f, stroke)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    c.drawLine(12f + 6.8f * cos(a).toFloat(), 12f + 6.8f * sin(a).toFloat(), 12f + 9f * cos(a).toFloat(), 12f + 9f * sin(a).toFloat(), stroke)
                }
            }
            Glyph.BADGE -> {
                rr(c, 2f, 4.5f, 22f, 19.5f, 3.5f)
                fill.textAlign = Paint.Align.CENTER
                fill.typeface = android.graphics.Typeface.DEFAULT_BOLD
                val t = letter.take(4)
                fill.textSize = when (t.length) { 0, 1, 2 -> 9.5f; 3 -> 7.6f; else -> 6f }
                val fm = fill.fontMetrics
                c.drawText(t, 12f, 12f - (fm.ascent + fm.descent) / 2f, fill)
                fill.typeface = android.graphics.Typeface.DEFAULT
            }
            Glyph.QR -> {
                rr(c, 3f, 3f, 9.5f, 9.5f, 1.2f); rr(c, 14.5f, 3f, 21f, 9.5f, 1.2f); rr(c, 3f, 14.5f, 9.5f, 21f, 1.2f)
                c.drawCircle(6.25f, 6.25f, 1f, fill); c.drawCircle(17.75f, 6.25f, 1f, fill); c.drawCircle(6.25f, 17.75f, 1f, fill)
                for ((x, y) in listOf(14.5f to 14.5f, 18.5f to 14.5f, 16.5f to 17f, 14.5f to 20.5f, 20.5f to 20.5f, 20.5f to 17.5f)) c.drawCircle(x, y, 1f, fill)
            }
            Glyph.CARD -> {
                rr(c, 2.5f, 5.5f, 21.5f, 18.5f, 2.2f)
                c.drawLine(2.5f, 9.5f, 21.5f, 9.5f, stroke); c.drawLine(5.5f, 15f, 10f, 15f, stroke)
            }
            Glyph.PIGGY -> {
                path.moveTo(5f, 11f); path.cubicTo(5f, 6.5f, 17.5f, 5.5f, 19f, 10.5f); path.lineTo(21f, 11f); path.lineTo(21f, 14f)
                path.lineTo(19f, 14.5f); path.cubicTo(18.2f, 16f, 17.5f, 16.5f, 17f, 17f); path.lineTo(17f, 19.5f); path.lineTo(14.5f, 19.5f)
                path.lineTo(14f, 18f); path.lineTo(10f, 18f); path.lineTo(9.5f, 19.5f); path.lineTo(7f, 19.5f); path.lineTo(7f, 16.5f)
                path.cubicTo(5.5f, 15.5f, 5f, 13.5f, 5f, 11f); path.close()
                path.moveTo(5f, 11.5f); path.lineTo(3f, 10.5f); path.moveTo(10f, 7.4f); path.lineTo(14f, 7.4f)
                c.drawPath(path, stroke); c.drawCircle(16.3f, 11f, 0.9f, fill)
            }
            Glyph.RECEIPT -> {
                path.moveTo(5f, 3f); path.lineTo(19f, 3f); path.lineTo(19f, 21f); path.lineTo(16.7f, 19.5f); path.lineTo(14.3f, 21f)
                path.lineTo(12f, 19.5f); path.lineTo(9.7f, 21f); path.lineTo(7.3f, 19.5f); path.lineTo(5f, 21f); path.close()
                c.drawPath(path, stroke)
                c.drawLine(8.5f, 8f, 15.5f, 8f, stroke); c.drawLine(8.5f, 11.5f, 15.5f, 11.5f, stroke); c.drawLine(8.5f, 15f, 12.5f, 15f, stroke)
            }
            Glyph.GIFT -> {
                rr(c, 4f, 10f, 20f, 20.5f, 1.5f); rr(c, 3f, 7f, 21f, 10f, 1f)
                c.drawLine(12f, 7f, 12f, 20.5f, stroke)
                path.moveTo(12f, 7f); path.cubicTo(10f, 2.5f, 6f, 4f, 8.5f, 7f); path.moveTo(12f, 7f); path.cubicTo(14f, 2.5f, 18f, 4f, 15.5f, 7f)
                c.drawPath(path, stroke)
            }
            Glyph.TICKET -> {
                path.moveTo(3f, 7f); path.lineTo(21f, 7f); path.lineTo(21f, 10f); path.quadTo(19f, 10f, 19f, 12f); path.quadTo(19f, 14f, 21f, 14f)
                path.lineTo(21f, 17f); path.lineTo(3f, 17f); path.lineTo(3f, 14f); path.quadTo(5f, 14f, 5f, 12f); path.quadTo(5f, 10f, 3f, 10f); path.close()
                c.drawPath(path, stroke)
                for (y in listOf(9f, 12f, 15f)) c.drawCircle(14.5f, y, 0.7f, fill)
            }
            Glyph.PLANE -> {
                path.moveTo(12f, 2.5f); path.quadTo(13.5f, 2.5f, 13.5f, 5f); path.lineTo(13.5f, 9.5f); path.lineTo(21f, 14f); path.lineTo(21f, 16f)
                path.lineTo(13.5f, 13.5f); path.lineTo(13.5f, 18f); path.lineTo(16f, 20f); path.lineTo(16f, 21.5f); path.lineTo(12f, 20.5f)
                path.lineTo(8f, 21.5f); path.lineTo(8f, 20f); path.lineTo(10.5f, 18f); path.lineTo(10.5f, 13.5f); path.lineTo(3f, 16f)
                path.lineTo(3f, 14f); path.lineTo(10.5f, 9.5f); path.lineTo(10.5f, 5f); path.quadTo(10.5f, 2.5f, 12f, 2.5f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.TRAIN -> {
                rr(c, 5f, 3f, 19f, 17f, 3f)
                c.drawLine(5f, 10f, 19f, 10f, stroke)
                c.drawCircle(8.5f, 13.5f, 1f, fill); c.drawCircle(15.5f, 13.5f, 1f, fill)
                c.drawLine(8f, 17f, 6f, 21f, stroke); c.drawLine(16f, 17f, 18f, 21f, stroke)
            }
            Glyph.HEALTH -> {
                path.moveTo(9f, 3.5f); path.lineTo(15f, 3.5f); path.lineTo(15f, 9f); path.lineTo(20.5f, 9f); path.lineTo(20.5f, 15f); path.lineTo(15f, 15f)
                path.lineTo(15f, 20.5f); path.lineTo(9f, 20.5f); path.lineTo(9f, 15f); path.lineTo(3.5f, 15f); path.lineTo(3.5f, 9f); path.lineTo(9f, 9f); path.close()
                c.drawPath(path, stroke)
            }
            Glyph.DUMBBELL -> {
                rr(c, 3f, 7.5f, 6.5f, 16.5f, 1.2f); rr(c, 17.5f, 7.5f, 21f, 16.5f, 1.2f)
                rr(c, 6.5f, 9.5f, 8.5f, 14.5f, 0.8f); rr(c, 15.5f, 9.5f, 17.5f, 14.5f, 0.8f)
                c.drawLine(8.5f, 12f, 15.5f, 12f, stroke)
            }
            Glyph.MIC -> {
                rr(c, 9f, 3f, 15f, 14f, 3f)
                path.moveTo(5.5f, 11f); path.quadTo(5.5f, 17.5f, 12f, 17.5f); path.quadTo(18.5f, 17.5f, 18.5f, 11f)
                path.moveTo(12f, 17.5f); path.lineTo(12f, 21f)
                c.drawPath(path, stroke)
            }
            Glyph.PALETTE -> {
                path.moveTo(12f, 3f); path.cubicTo(5.5f, 3f, 2.5f, 8.5f, 3.3f, 13f); path.cubicTo(4.2f, 18.5f, 9f, 21f, 12f, 21f)
                path.cubicTo(14f, 21f, 14f, 19f, 13f, 18f); path.cubicTo(12f, 16.8f, 12.8f, 15f, 14.5f, 15f); path.lineTo(17f, 15f)
                path.cubicTo(19.5f, 15f, 21f, 13.5f, 21f, 11f); path.cubicTo(21f, 6.5f, 17f, 3f, 12f, 3f); path.close()
                c.drawPath(path, stroke)
                for ((x, y) in listOf(7.5f to 10.5f, 10.5f to 7f, 15f to 7.5f, 7.8f to 15f)) c.drawCircle(x, y, 1.1f, fill)
            }
            Glyph.CODE -> {
                path.moveTo(8f, 7f); path.lineTo(3f, 12f); path.lineTo(8f, 17f); path.moveTo(16f, 7f); path.lineTo(21f, 12f); path.lineTo(16f, 17f)
                path.moveTo(13.5f, 5f); path.lineTo(10.5f, 19f)
                c.drawPath(path, stroke)
            }
            Glyph.STAR -> {
                for (i in 0 until 10) {
                    val a = Math.toRadians(-90.0 + i * 36.0)
                    val r = if (i % 2 == 0) 9.2f else 4f
                    val x = 12f + r * cos(a).toFloat(); val y = 12.6f + r * sin(a).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close(); c.drawPath(path, stroke)
            }
            Glyph.FLAG -> {
                path.moveTo(5f, 21f); path.lineTo(5f, 4f); path.quadTo(9f, 2f, 12f, 4f); path.quadTo(15f, 6f, 19f, 4f)
                path.lineTo(19f, 13f); path.quadTo(15f, 15f, 12f, 13f); path.quadTo(9f, 11f, 5f, 13f)
                c.drawPath(path, stroke)
            }
            Glyph.PRINTER -> {
                rr(c, 2.5f, 8.5f, 21.5f, 17f, 2f)
                path.moveTo(6.5f, 8.5f); path.lineTo(6.5f, 3.5f); path.lineTo(17.5f, 3.5f); path.lineTo(17.5f, 8.5f)
                c.drawPath(path, stroke)
                rr(c, 6.5f, 13.5f, 17.5f, 20.5f, 0.8f)
                c.drawCircle(18f, 11.3f, 0.9f, fill)
            }
            Glyph.LINK -> {
                c.save(); c.rotate(-45f, 12f, 12f)
                rr(c, 2.5f, 9f, 12.5f, 15f, 3f); rr(c, 11.5f, 9f, 21.5f, 15f, 3f)
                c.restore()
            }
            Glyph.WIFI -> {
                for ((r, a) in listOf(9.5f to 0, 6.3f to 0, 3.1f to 0)) {
                    rect.set(12f - r, 18f - r, 12f + r, 18f + r); c.drawArc(rect, 225f, 90f, false, stroke)
                }
                c.drawCircle(12f, 18f, 1.1f, fill)
            }
            Glyph.BABY -> {
                rr(c, 7.5f, 9f, 16.5f, 21f, 2.5f)
                path.moveTo(8.5f, 9f); path.lineTo(9.5f, 6.5f); path.lineTo(14.5f, 6.5f); path.lineTo(15.5f, 9f)
                path.moveTo(10.5f, 6.5f); path.quadTo(10.5f, 3f, 12f, 3f); path.quadTo(13.5f, 3f, 13.5f, 6.5f)
                path.moveTo(7.5f, 13f); path.lineTo(10f, 13f); path.moveTo(7.5f, 16f); path.lineTo(10f, 16f)
                c.drawPath(path, stroke)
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
        /** Teks pendek untuk ikon kotak dari nama aplikasi: "BCA mobile" → BCA, "Livin' by Mandiri" → LIV. */
        fun badgeText(label: String): String {
            val w = label.trim().split(' ').firstOrNull().orEmpty().filter { it.isLetterOrDigit() }.uppercase()
            return if (w.length <= 4) w else w.take(3)
        }

        fun guess(pkg: String): Glyph {
            val p = pkg.lowercase()
            return when {
                "camera" in p || "snapcam" in p -> Glyph.CAMERA
                "gallery" in p || "photos" in p -> Glyph.GALLERY
                p == "com.android.settings" -> Glyph.SETTINGS
                p == "com.anthropic.claude" -> Glyph.SPARK
                "appsheet" in p || "apps.docs.editors.sheets" in p || "spreadsheet" in p || "excel" in p -> Glyph.TABLE
                "apps.docs" in p || "keep" in p || "notes" in p || "notion" in p || "memo" in p -> Glyph.NOTE
                "android.gm" in p -> Glyph.GMAIL
                "calendar" in p -> Glyph.CALENDAR
                "calculator" in p || "calc" in p -> Glyph.CALC
                "whatsapp" in p -> Glyph.WHATSAPP
                "instagram" in p -> Glyph.INSTAGRAM
                "youtube" in p -> Glyph.YOUTUBE
                "tiktok" in p || "musically" in p || "trill" in p -> Glyph.TIKTOK
                "bca" in p || "bmri" in p || "mandiri" in p || "livin" in p || "brimo" in p || "bri" in p.split('.') || "bni" in p ||
                    "btpn" in p || "jenius" in p || "seabank" in p || "bankbke" in p || "bsi" in p.split('.') || "cimb" in p ||
                    "dana" in p.split('.') || "ovo" in p || "gopay" in p || "linkaja" in p || "flip" in p.split('.') -> Glyph.BADGE
                "bank" in p -> Glyph.BANK
                "shopeepay" in p || "wallet" in p -> Glyph.WALLET
                "shopee" in p || "tokopedia" in p || "lazada" in p || "blibli" in p || "bukalapak" in p -> Glyph.SHOP
                "gojek" in p || "grab" in p || "maxim" in p -> Glyph.CAR
                "apps.docs" in p || "drive" in p || "dropbox" in p || "onedrive" in p -> Glyph.CLOUD
                "myfiles" in p || "files" in p || "filemanager" in p -> Glyph.FOLDER
                "capcut" in p || "lightroom" in p || "snapseed" in p || "picsart" in p || "vsco" in p -> Glyph.SLIDERS
                "netflix" in p || "video" in p || "vlc" in p || "vidio" in p -> Glyph.VIDEO
                "weather" in p -> Glyph.SUN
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
