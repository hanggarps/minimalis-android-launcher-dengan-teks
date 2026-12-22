package id.huruf.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/** Titik-titik penghubung seperti di daftar isi buku. Duduk di garis dasar teks di sebelahnya. */
class LeaderView(ctx: Context) : View(ctx) {
    var color = 0xFF7A7A7A.toInt()
        set(v) { field = v; paint.color = v; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF7A7A7A.toInt() }
    private val gap = 7 * resources.displayMetrics.density
    private val r = 1.1f * resources.displayMetrics.density

    /** Baseline = tepi bawah, supaya titik-titiknya sejajar garis dasar nama aplikasi. */
    override fun getBaseline() = measuredHeight

    override fun onDraw(c: Canvas) {
        val y = height - r
        // rata kanan, supaya titik terakhir selalu berjarak sama dari angkanya
        var x = width - r
        while (x >= r) { c.drawCircle(x, y, r, paint); x -= gap }
    }
}
