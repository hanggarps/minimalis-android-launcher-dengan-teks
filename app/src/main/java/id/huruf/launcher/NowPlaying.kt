package id.huruf.launcher

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.media.MediaMetadata
import android.media.audiofx.Visualizer
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.view.View
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Gelombang audio dot matrix: [COLS] kolom titik yang memanjang ke atas dan ke bawah dari garis tengah.
 * Tingginya dari [target] (0..1 per kolom), dihaluskan setiap kali [step] dipanggil.
 */
class WaveView(ctx: Context) : View(ctx) {
    var color = 0xFFEDEDED.toInt()
        set(v) { field = v; paint.color = v; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEDEDED.toInt() }
    val target = FloatArray(COLS)
    private val level = FloatArray(COLS)

    /** Haluskan menuju target: naik cepat, turun pelan (seperti VU meter). */
    fun step() {
        for (i in 0 until COLS) {
            val t = target[i].coerceIn(0f, 1f)
            level[i] += (t - level[i]) * (if (t > level[i]) 0.55f else 0.18f)
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val pitch = width.toFloat() / COLS
        val vPitchTmp = height.toFloat() / (HALF_DOTS * 2 + 1)
        val r = minOf(pitch, vPitchTmp) * 0.34f
        val half = HALF_DOTS
        val vPitch = height.toFloat() / (half * 2 + 1)
        val cy = height / 2f
        for (i in 0 until COLS) {
            val x = pitch * (i + 0.5f)
            val n = (level[i] * half + 0.35f).toInt().coerceIn(0, half)
            paint.alpha = 255
            c.drawCircle(x, cy, r, paint)
            for (k in 1..half) {
                paint.alpha = if (k <= n) 255 else 38
                c.drawCircle(x, cy - k * vPitch, r, paint)
                c.drawCircle(x, cy + k * vPitch, r, paint)
            }
        }
    }

    companion object {
        const val COLS = 18
        const val HALF_DOTS = 2
    }
}

/**
 * Mencari musik yang sedang diputar (lewat sesi media, butuh Akses notifikasi) dan membaca bentuk suaranya
 * (lewat Visualizer pada keluaran audio, butuh izin mikrofon). Visualizer hanya memberi besar-kecil
 * frekuensi suara yang sedang keluar dari HP; tidak ada yang direkam atau disimpan.
 */
class NowPlaying(private val ctx: Context) {

    class Media(val title: String, val artist: String, val pkg: String, val controller: MediaController)

    private var vis: Visualizer? = null
    private val fft = FloatArray(WaveView.COLS)
    @Volatile private var lastNonZero = 0L
    private var visStarted = 0L

    fun current(): Media? {
        if (!NotifService.hasAccess(ctx)) return null
        val mgr = ctx.getSystemService(MediaSessionManager::class.java) ?: return null
        val list = try {
            mgr.getActiveSessions(ComponentName(ctx, NotifService::class.java))
        } catch (_: SecurityException) { return null }
        val c = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: return null
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = (md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).orEmpty()
        return Media(title, artist, c.packageName, c)
    }

    fun canListen() = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** Mulai membaca bentuk suara keluaran. false kalau tidak diizinkan atau HP tidak mendukung. */
    fun startVisualizer(): Boolean {
        if (vis != null) return true
        if (!canListen()) return false
        return try {
            val v = Visualizer(0)
            v.captureSize = Visualizer.getCaptureSizeRange()[0].coerceAtLeast(256).coerceAtMost(Visualizer.getCaptureSizeRange()[1])
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(v: Visualizer?, w: ByteArray?, rate: Int) {}
                override fun onFftDataCapture(v: Visualizer?, data: ByteArray?, rate: Int) {
                    if (data != null) readFft(data)
                }
            }, Visualizer.getMaxCaptureRate() / 2, false, true)
            v.enabled = true
            vis = v
            visStarted = System.currentTimeMillis()
            lastNonZero = 0L
            true
        } catch (_: Throwable) { stopVisualizer(); false }
    }

    fun stopVisualizer() {
        try { vis?.enabled = false } catch (_: Throwable) { }
        try { vis?.release() } catch (_: Throwable) { }
        vis = null
    }

    /**
     * Ada data suara sungguhan? Sebagian HP memberi nol terus untuk keluaran global; kalau begitu
     * setelah 1,5 detik kita pakai animasi.
     */
    fun visualizerWorks(): Boolean {
        if (vis == null) return false
        val now = System.currentTimeMillis()
        return now - visStarted < 1500 || now - lastNonZero < 1500
    }

    private fun readFft(b: ByteArray) {
        // b = [re0, reN/2, re1, im1, re2, im2, ...]; pita logaritmik dari bin 1 sampai seperempat spektrum
        val bins = b.size / 2
        val maxBin = max(WaveView.COLS + 1, bins / 2)
        var any = false
        for (i in 0 until WaveView.COLS) {
            val lo = binFor(i, maxBin)
            val hi = max(lo + 1, binFor(i + 1, maxBin))
            var m = 0f
            for (k in lo until hi.coerceAtMost(bins)) {
                val re = b[2 * k].toFloat(); val im = b[2 * k + 1].toFloat()
                m = max(m, hypot(re, im))
            }
            if (m > 1f) any = true
            val db = 20f * log10(m + 1f)
            // nada tinggi biasanya lebih lemah: beri sedikit tambahan
            fft[i] = ((db - 6f) / 32f + i * 0.006f).coerceIn(0f, 1f)
        }
        if (any) lastNonZero = System.currentTimeMillis()
    }

    private fun binFor(i: Int, maxBin: Int): Int {
        val f = i.toFloat() / WaveView.COLS
        return (1 + (Math.exp(f * ln(maxBin.toDouble())) - 1)).toInt().coerceAtLeast(1)
    }

    /** Isi target gelombang: dari Visualizer kalau ada, selain itu animasi. */
    fun fill(w: WaveView, tMs: Long, mode: Mode) {
        if (mode == Mode.MUSIC && visualizerWorks()) {
            for (i in 0 until WaveView.COLS) w.target[i] = fft[i]
            return
        }
        val t = tMs / 1000f
        when (mode) {
            Mode.MUSIC -> for (i in 0 until WaveView.COLS) {
                val beat = 0.5f + 0.5f * sin(t * 7.5f)
                w.target[i] = (0.25f + 0.45f * kotlin.math.abs(sin(t * (2.1f + i * 0.37f) + i)) * (0.6f + 0.4f * beat) +
                    Random.nextFloat() * 0.15f).coerceIn(0f, 1f)
            }
            Mode.CALL -> {
                // seperti suara orang bicara: semburan dari tengah, kadang diam sebentar
                val talking = sin(t * 1.3f) + sin(t * 0.47f + 1f) > -0.3f
                for (i in 0 until WaveView.COLS) {
                    val center = 1f - kotlin.math.abs(i - (WaveView.COLS - 1) / 2f) / (WaveView.COLS / 2f)
                    w.target[i] = if (talking) (center * (0.35f + 0.65f * Random.nextFloat())).coerceIn(0f, 1f) else 0.02f
                }
            }
        }
    }

    enum class Mode { MUSIC, CALL }
}
