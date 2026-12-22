package id.huruf.launcher

import android.content.ComponentName
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.view.View
import kotlin.math.abs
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
 * Mencari musik yang sedang diputar atau dijeda (lewat sesi media, butuh Akses notifikasi) dan membuat
 * animasi gelombang acak. Tidak memakai mikrofon dan tidak membaca suara apa pun.
 */
class NowPlaying(private val ctx: Context) {

    class Media(
        val title: String,
        val artist: String,
        val pkg: String,
        val playing: Boolean,
        val controller: MediaController,
    )

    /**
     * Sesi yang sedang diputar; kalau tidak ada, sesi yang dijeda (selama aplikasinya masih menyimpan
     * sesinya, biasanya selama masih ada di daftar aplikasi terbaru).
     */
    fun current(): Media? {
        if (!NotifService.hasAccess(ctx)) return null
        val mgr = ctx.getSystemService(MediaSessionManager::class.java) ?: return null
        val list = try {
            mgr.getActiveSessions(ComponentName(ctx, NotifService::class.java))
        } catch (_: SecurityException) { return null }
        val alive = setOf(
            PlaybackState.STATE_PLAYING, PlaybackState.STATE_PAUSED, PlaybackState.STATE_BUFFERING,
            PlaybackState.STATE_CONNECTING, PlaybackState.STATE_SKIPPING_TO_NEXT,
            PlaybackState.STATE_SKIPPING_TO_PREVIOUS, PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING,
        )
        val c = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list.firstOrNull { it.playbackState?.state in alive && it.metadata != null }
            ?: return null
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = (md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).orEmpty()
        val st = c.playbackState?.state
        val playing = st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        return Media(title, artist, c.packageName, playing, c)
    }

    // ---- gelombang acak: tiap kolom pindah ke tinggi acak baru pada selang acak ----
    private val rnd = Random(System.nanoTime())
    private val goal = FloatArray(WaveView.COLS)
    private val nextChange = LongArray(WaveView.COLS)

    /** Isi target gelombang. Saat dijeda semua kolom turun ke garis tengah. */
    fun fill(w: WaveView, tMs: Long, mode: Mode, active: Boolean = true) {
        if (!active) { for (i in 0 until WaveView.COLS) w.target[i] = 0f; return }
        for (i in 0 until WaveView.COLS) {
            if (tMs >= nextChange[i]) {
                goal[i] = when (mode) {
                    Mode.MUSIC -> rnd.nextFloat()
                    Mode.CALL -> {
                        // seperti orang bicara: lebih tinggi di tengah, kadang semua diam sebentar
                        val center = 1f - abs(i - (WaveView.COLS - 1) / 2f) / (WaveView.COLS / 2f)
                        if (rnd.nextFloat() < 0.15f) 0f else center * (0.3f + 0.7f * rnd.nextFloat())
                    }
                }
                nextChange[i] = tMs + 140 + rnd.nextInt(320)
            }
            w.target[i] = goal[i]
        }
    }

    enum class Mode { MUSIC, CALL }
}
