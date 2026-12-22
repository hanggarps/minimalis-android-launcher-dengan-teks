package id.huruf.launcher

import kotlin.math.abs

/** Logika strip huruf yang tidak butuh Android, supaya bisa diuji di JVM. */
object Letters {
    val ORDER: List<Char> = ('A'..'Z').toList() + '#'

    /**
     * Posisi item untuk huruf [target], dengan [present] = huruf tiap item sesuai urutan daftar.
     * Kalau huruf itu tidak ada, pilih huruf sesudahnya yang terdekat; kalau tidak ada, yang sebelumnya.
     */
    fun nearestPresent(target: Char, present: List<Char>): Int {
        val t = ORDER.indexOf(target)
        var best = -1; var bestScore = Int.MAX_VALUE
        for ((i, c) in present.withIndex()) {
            val d = ORDER.indexOf(c) - t
            val score = if (d >= 0) d else 1000 + abs(d)
            if (score < bestScore) { bestScore = score; best = i }
        }
        return best
    }
}
