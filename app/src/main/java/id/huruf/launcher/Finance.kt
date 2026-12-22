package id.huruf.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Mengambil ringkasan keuangan dari Apps Script milik pengguna dan menyimpannya di penyimpanan
 * privat aplikasi, supaya tab Finance langsung tampil walau sedang tanpa sinyal.
 */
object Finance {
    private fun cache(ctx: Context) = File(ctx.filesDir, "finance.json")

    /** Data terakhir yang tersimpan (atau null). */
    fun cached(ctx: Context): FinanceData? = try {
        cache(ctx).takeIf { it.exists() }?.readText()?.let { parse(it) }
    } catch (_: Exception) { null }

    fun cacheAgeMs(ctx: Context): Long = cache(ctx).let { if (it.exists()) System.currentTimeMillis() - it.lastModified() else Long.MAX_VALUE }

    /** Ambil data baru (jangan dipanggil di thread utama). Mengembalikan pesan galat, atau null kalau berhasil. */
    fun fetch(ctx: Context, url: String): String? {
        return try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 45000
            c.instanceFollowRedirects = true
            val body = c.inputStream.bufferedReader().use { it.readText() }
            val o = JSONObject(body)
            if (o.has("error")) return "Apps Script: " + o.getString("error")
            parse(body) // pastikan bisa dibaca sebelum disimpan
            cache(ctx).writeText(body)
            null
        } catch (e: org.json.JSONException) {
            "Jawaban bukan data Finance. Pastikan deployment Apps Script diakses \"Siapa saja\"."
        } catch (e: Exception) {
            "Gagal mengambil data: " + (e.message ?: e.javaClass.simpleName)
        }
    }

    fun clear(ctx: Context) { cache(ctx).delete() }

    private fun pairs(a: JSONArray?): List<Pair<String, Long>> =
        if (a == null) emptyList() else (0 until a.length()).map { i -> a.getJSONArray(i).let { it.getString(0) to it.getLong(1) } }

    fun parse(s: String): FinanceData {
        val o = JSONObject(s)
        val months = HashMap<String, Pair<Long, Long>>()
        o.optJSONObject("months")?.let { m -> m.keys().forEach { k -> m.getJSONArray(k).let { months[k] = it.getLong(0) to it.getLong(1) } } }
        val jm = HashMap<String, Pair<Int, Int>>()
        o.optJSONObject("jobMonths")?.let { m -> m.keys().forEach { k -> m.getJSONArray(k).let { jm[k] = it.getInt(0) to it.getInt(1) } } }
        fun cats(name: String): Map<String, List<Pair<String, Long>>> {
            val r = HashMap<String, List<Pair<String, Long>>>()
            o.optJSONObject(name)?.let { m -> m.keys().forEach { k -> r[k] = pairs(m.getJSONArray(k)) } }
            return r
        }
        fun jobList(name: String): List<FinanceData.Job> {
            val a = o.optJSONArray(name) ?: return emptyList()
            return (0 until a.length()).map { i ->
                val j = a.getJSONObject(i)
                FinanceData.Job(
                    j.optString("date"), j.optString("t1"), j.optString("t2"), j.optString("jenis"), j.optString("cust"),
                    j.optString("lok"), j.optLong("total"), j.optLong("paid"), j.optLong("sisa"),
                )
            }
        }
        val jobs = jobList("upcoming")
        return FinanceData(
            stamp = o.optString("stamp"), today = o.optString("today"),
            months = months, jobMonths = jm, catOut = cats("catOut"), catIn = cats("catIn"),
            bank = pairs(o.optJSONArray("bank")), dana = pairs(o.optJSONArray("dana")), tabungan = pairs(o.optJSONArray("tabungan")),
            upcoming = jobs, upcomingCount = o.optInt("upcomingCount", jobs.size), unpaid = o.optLong("unpaid"),
            jobs = jobList("jobs"),
        )
    }
}
