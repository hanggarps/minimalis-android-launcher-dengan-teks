package id.huruf.launcher

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.max

/** Warna halaman Finance: mono (ikut launcher) atau berwarna seperti dashboard aslinya. */
class FinPalette(val bg: Int, val ink: Int, val soft: Int, val inC: Int, val outC: Int, val ok: Int, val warn: Int,
                 val neg: Int, val inTint: Int, val outTint: Int, val jobTint: Int, val panel: Int, val colored: Boolean) {
    companion object {
        fun mono(dark: Boolean) = FinPalette(
            Look.bg(dark), Look.fg(dark), Look.dim(dark), Look.fg(dark), Look.fg(dark), Look.fg(dark), Look.fg(dark), Look.fg(dark),
            0, 0, 0, 0, false,
        )
        // warna dashboard asli
        val COLOR = FinPalette(
            0xFFFFFFFF.toInt(), 0xFF14161F.toInt(), 0xFF7A7F8C.toInt(), 0xFF3D6BF2.toInt(), 0xFFFF7A59.toInt(),
            0xFF14A06A.toInt(), 0xFFD98500.toInt(), 0xFFE5484D.toInt(),
            0xFFEEF3FF.toInt(), 0xFFFFF2ED.toInt(), 0xFFFFF8E6.toInt(), 0xFFF6F7F9.toInt(), true,
        )
    }
}

/**
 * Grafik dot matrix 12 bulan: tiap bulan dua kolom titik (masuk, keluar). Di mode mono, masuk = titik penuh,
 * keluar = titik berongga; di mode warna, biru dan coral.
 */
class DotChart(ctx: Context) : View(ctx) {
    var pal: FinPalette = FinPalette.COLOR
    var values: List<Pair<Long, Long>> = emptyList()
    var selected = -1
    var typeface: Typeface? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = resources.displayMetrics.density
    private val rows = 10

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(MeasureSpec.getSize(w), (rows * 7 * d + 18 * d).toInt())
    }

    override fun onDraw(c: Canvas) {
        if (values.isEmpty()) return
        val max = max(1L, values.maxOf { max(it.first, it.second) })
        val colW = width / 12f
        val pitch = 7 * d
        val r = pitch * 0.32f
        val base = rows * pitch
        for ((i, v) in values.withIndex()) {
            val dim = selected >= 0 && i != selected
            val cx = colW * i + colW / 2f
            for ((k, amt) in listOf(v.first, v.second).withIndex()) {
                val x = cx + (if (k == 0) -pitch / 2f - 0.5f * d else pitch / 2f + 0.5f * d)
                val n = if (amt <= 0) 0 else max(1, Math.round(amt * rows.toDouble() / max).toInt())
                val color = if (k == 0) pal.inC else pal.outC
                for (row in 0 until rows) {
                    val y = base - pitch * (row + 0.5f)
                    val lit = row < n
                    p.color = color
                    p.alpha = when { !lit -> 22; dim -> 90; else -> 255 }
                    if (lit && k == 1 && !pal.colored) {
                        p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f * d
                        c.drawCircle(x, y, r - 0.6f * d, p)
                    } else {
                        p.style = Paint.Style.FILL
                        c.drawCircle(x, y, r, p)
                    }
                }
            }
            p.style = Paint.Style.FILL
            p.color = if (i == selected) pal.ink else pal.soft
            p.alpha = 255
            p.textSize = 10 * d
            p.typeface = typeface
            p.isFakeBoldText = i == selected
            p.textAlign = Paint.Align.CENTER
            c.drawText(Money.monthShort(i).take(3), cx, base + 14 * d, p)
        }
    }
}

/** Bar titik: [n] titik, yang menyala sebanyak [frac] (0..1). */
class DotBar(ctx: Context, private val n: Int = 20) : View(ctx) {
    var color = 0xFF000000.toInt()
    var frac = 0f; set(v) { field = v.coerceIn(0f, 1f); invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pitch = 7 * resources.displayMetrics.density
    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension((pitch * n).toInt(), pitch.toInt())
    override fun onDraw(c: Canvas) {
        val lit = Math.round(frac * n).let { if (frac > 0f && it == 0) 1 else it }
        for (i in 0 until n) {
            p.color = color; p.alpha = if (i < lit) 255 else 40
            c.drawCircle(pitch * (i + 0.5f), pitch / 2f, pitch * 0.34f, p)
        }
    }
}

/** Membangun isi tab Finance. */
class FinancePage(
    private val act: Activity,
    private val prefs: Prefs,
    private val dark: Boolean,
    private val onRefresh: () -> Unit,
    private val onToggleColor: () -> Unit,
) {
    private val ctx: Context = act
    private val pal = if (prefs.financeColor) FinPalette.COLOR else FinPalette.mono(dark)
    private val tf = Look.typeface(prefs)
    private fun dp(v: Int) = Look.dp(ctx, v)

    /** Bulan yang dilihat ("yyyy-MM"); null = bulan ini. */
    var month: String? = null

    private fun text(sp: Float, color: Int = pal.ink, bold: Boolean = false) = TextView(ctx).apply {
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        typeface = if (bold) Typeface.create(tf, Typeface.BOLD) else tf
        includeFontPadding = false
    }

    private fun wrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun full() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun card(tint: Int, v: View): View {
        if (!pal.colored) return v
        v.background = GradientDrawable().apply { setColor(tint); cornerRadius = dp(16).toFloat() }
        v.setPadding(dp(14), dp(12), dp(14), dp(12))
        return v
    }

    private fun section(box: LinearLayout, title: String) {
        box.addView(text(12f, pal.soft).apply {
            text = title.uppercase(); letterSpacing = 0.12f
            setPadding(0, dp(26), 0, dp(10))
        }, full())
    }

    /** Baris daftar isi: nama · · · · nilai */
    private fun leaderRow(name: String, value: String, valueColor: Int = pal.ink, dot: Int? = null): View =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(5), 0, dp(5))
            if (dot != null) addView(View(ctx).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(dot) }
            }, LinearLayout.LayoutParams(dp(7), dp(7)).apply { gravity = Gravity.CENTER_VERTICAL; marginEnd = dp(8) })
            addView(text(14f).apply { text = name; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }, wrap())
            addView(LeaderView(ctx).apply { color = pal.soft },
                LinearLayout.LayoutParams(0, dp(4), 1f).apply { marginStart = dp(8); marginEnd = dp(8) })
            addView(text(14f, valueColor).apply { text = value }, wrap())
        }

    private fun barRow(name: String, frac: Float, value: String, color: Int): View = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(5), 0, dp(5))
        addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(text(13f).apply { text = name; maxLines = 1; ellipsize = TextUtils.TruncateAt.END },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(text(13f, pal.soft).apply { text = value }, wrap())
        }, full())
        addView(DotBar(ctx, 30).apply { this.color = color; this.frac = frac },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
    }

    /** Isi halaman: [data] boleh null (belum pernah diambil); [status] = baris keterangan di atas. */
    fun build(data: FinanceData?, status: String): View {
        val page = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pal.bg)
        }
        val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(8), 0, dp(16)) }
        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(box, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        page.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // baris atas: ‹ bulan ›        warna/mono  ↻
        val cur = month ?: data?.today?.take(7) ?: Money.ym(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
            java.util.Calendar.getInstance().get(java.util.Calendar.MONTH))
        val topRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        fun nav(s: String, d: Int) = text(18f, pal.soft).apply {
            text = s; setPadding(dp(4), dp(8), dp(10), dp(8))
            setOnClickListener { month = Money.shift(cur, d); rebuild?.invoke() }
        }
        topRow.addView(nav("‹", -1), wrap())
        topRow.addView(text(16f).apply { text = Money.monthName(cur) }, wrap())
        topRow.addView(nav(" ›", 1), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topRow.addView(text(13f, pal.soft).apply {
            text = if (pal.colored) "◐ mono" else "◐ warna"
            setPadding(dp(10), dp(8), dp(10), dp(8))
            contentDescription = "ganti warna"
            setOnClickListener { onToggleColor() }
        }, wrap())
        topRow.addView(text(16f, pal.soft).apply {
            text = "↻"; setPadding(dp(10), dp(6), 0, dp(6)); contentDescription = "muat ulang"
            setOnClickListener { onRefresh() }
        }, wrap())
        box.addView(topRow, full())
        box.addView(text(11f, pal.soft).apply { text = status; setPadding(0, dp(2), 0, 0) }, full())

        if (data == null) {
            box.addView(text(14f, pal.soft).apply {
                text = "Belum ada data. Isi tautan Apps Script di Pengaturan → Finance, lalu ketuk ↻."
                setPadding(0, dp(40), 0, 0)
            }, full())
            return page
        }

        // ---------- ringkasan bulan ----------
        val (mi, mo) = data.inOut(cur)
        val (pi, po) = data.inOut(Money.shift(cur, -1))
        val net = mi - mo
        val head = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        head.addView(text(13f, pal.soft).apply {
            text = (if (net >= 0) "surplus " else "defisit ") + Money.monthName(cur).lowercase()
            setPadding(0, dp(18), 0, dp(4))
        }, full())
        head.addView(text(32f, if (pal.colored && net < 0) pal.neg else pal.ink, bold = pal.colored).apply { text = Money.rp(net) }, full())
        val ratio = if (mi > 0) mo.toFloat() / mi else 0f
        head.addView(DotBar(ctx, 30).apply { color = if (pal.colored) pal.outC else pal.ink; frac = ratio },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        head.addView(text(12f, pal.soft).apply {
            text = if (mi > 0) "${Math.round(ratio * 100)}% pemasukan terpakai untuk pengeluaran" else "belum ada pemasukan bulan ini"
            setPadding(0, dp(6), 0, 0)
        }, full())
        box.addView(head, full())

        // masuk | keluar | job
        val kpis = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(16), 0, 0) }
        fun kpi(label: String, value: String, chg: Int?, goodUp: Boolean, tint: Int, accent: Int, weight: Float): View {
            val v = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            v.addView(text(12f, pal.soft).apply { text = label }, wrap())
            v.addView(text(15f, if (pal.colored) accent else pal.ink, bold = pal.colored).apply {
                text = value; maxLines = 1; setPadding(0, dp(3), 0, dp(2))
                setAutoSizeTextTypeUniformWithConfiguration(9, 15, 1, TypedValue.COMPLEX_UNIT_SP)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(24)))
            if (chg != null) v.addView(text(11f, if (pal.colored) (if ((chg >= 0) == goodUp) pal.ok else pal.neg) else pal.soft).apply {
                text = (if (chg >= 0) "▲ " else "▼ ") + kotlin.math.abs(chg) + "%"
            }, wrap())
            return card(tint, v).also {
                it.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply { marginEnd = dp(8) }
            }
        }
        val (jOk, jCx) = data.jobMonths[cur] ?: (0 to 0)
        kpis.addView(kpi("masuk", Money.rp(mi), Money.change(mi, pi), true, pal.inTint, pal.inC, 1.25f))
        kpis.addView(kpi("keluar", Money.rp(mo), Money.change(mo, po), false, pal.outTint, pal.outC, 1.25f))
        kpis.addView(kpi("job", jOk.toString() + if (jCx > 0) " ($jCx batal)" else "", null, true, pal.jobTint, pal.warn, 0.8f))
        box.addView(kpis, full())

        // ---------- grafik ----------
        val year = cur.take(4).toInt()
        section(box, "masuk dan keluar $year")
        box.addView(DotChart(ctx).apply {
            pal = this@FinancePage.pal; typeface = tf
            values = (0 until 12).map { data.inOut(Money.ym(year, it)) }
            selected = cur.substring(5, 7).toInt() - 1
        }, full())
        box.addView(text(11f, pal.soft).apply {
            text = if (pal.colored) "● masuk   ● keluar" else "● masuk   ○ keluar"
            if (pal.colored) text = android.text.SpannableString(text).apply {
                setSpan(android.text.style.ForegroundColorSpan(pal.inC), 0, 1, 0)
                setSpan(android.text.style.ForegroundColorSpan(pal.outC), 10, 11, 0)
            }
            setPadding(0, dp(6), 0, 0)
        }, full())

        // ---------- jadwal ----------
        section(box, "jadwal")
        box.addView(text(13f, pal.soft).apply {
            text = (if (data.upcomingCount > 0) "${data.upcomingCount} job akan datang" else "tidak ada job akan datang") +
                " · sisa tagihan ${Money.rp(data.unpaid)}"
            setPadding(0, 0, 0, dp(6))
        }, full())
        if (data.upcoming.isEmpty()) box.addView(text(13f, pal.soft).apply { text = "belum ada jadwal" }, full())
        for (j in data.upcoming.take(6)) {
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(6), 0, dp(6)) }
            val today = j.date == data.today
            row.addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(text(14f, if (today && pal.colored) pal.inC else pal.ink, bold = today).apply {
                    text = Money.dayLabel(j.date); maxLines = 1
                }, LinearLayout.LayoutParams(dp(104), ViewGroup.LayoutParams.WRAP_CONTENT))
                addView(text(14f).apply {
                    text = listOf(j.jenis, j.cust).filter { it.isNotBlank() }.joinToString(" · ")
                    maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }, full())
            val (payText, payColor) = when {
                j.sisa <= 0 -> "lunas" to pal.ok
                j.paid > 0 -> "sisa ${Money.rp(j.sisa)}" to pal.warn
                else -> "belum bayar ${Money.rp(j.total)}" to pal.neg
            }
            row.addView(text(12f, if (pal.colored) payColor else pal.soft).apply {
                text = listOf(j.t1 + if (j.t2.isNotEmpty() && j.t2 != j.t1) "–" + j.t2 else "", payText, j.lok)
                    .filter { it.isNotBlank() }.joinToString("  ·  ")
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(104), dp(2), 0, 0)
            }, full())
            box.addView(row, full())
        }

        // ---------- saldo ----------
        section(box, "saldo")
        box.addView(text(22f, pal.ink, bold = pal.colored).apply { text = Money.rp(data.totalSaldo); setPadding(0, 0, 0, dp(8)) }, full())
        val acc = listOf(pal.inC, pal.outC, pal.ok, 0xFF7C5CFF.toInt(), pal.warn, 0xFF0FA5B8.toInt())
        for ((i, b) in data.bank.withIndex()) box.addView(
            leaderRow(b.first.lowercase(), Money.rp(b.second), if (b.second < 0) pal.neg else pal.ink,
                if (pal.colored) acc[i % acc.size] else null), full())
        if (data.dana.isNotEmpty()) {
            box.addView(text(12f, pal.soft).apply { text = "per sumber dana"; setPadding(0, dp(14), 0, dp(4)) }, full())
            for (d in data.dana) box.addView(leaderRow(d.first, Money.rp(d.second), if (d.second < 0) pal.neg else pal.ink), full())
        }

        // ---------- kategori ----------
        fun cats(title: String, list: List<Pair<String, Long>>?, color: Int, total: Long) {
            section(box, title)
            if (list.isNullOrEmpty()) { box.addView(text(13f, pal.soft).apply { text = "tidak ada data" }, full()); return }
            val mx = list.first().second.coerceAtLeast(1)
            for ((n, v) in list.take(6)) box.addView(barRow(n, v.toFloat() / mx,
                Money.rpk(v) + if (total > 0) "  ${Math.round(v * 100.0 / total)}%" else "", color), full())
        }
        cats("pengeluaran ${Money.monthName(cur).lowercase()}", data.catOut[cur], if (pal.colored) pal.outC else pal.ink, mo)
        cats("pemasukan ${Money.monthName(cur).lowercase()}", data.catIn[cur], if (pal.colored) pal.inC else pal.ink, mi)

        // ---------- tabungan ----------
        if (data.tabungan.isNotEmpty()) {
            section(box, "setoran tabungan ${data.today.take(4)}")
            val mx = data.tabungan.maxOf { kotlin.math.abs(it.second) }.coerceAtLeast(1)
            for ((n, v) in data.tabungan) box.addView(barRow(n, kotlin.math.abs(v).toFloat() / mx, Money.rpk(v),
                if (pal.colored) pal.inC else pal.ink), full())
        }

        // ---------- saran ----------
        val tips = Advice.tips(data, cur)
        if (tips.isNotEmpty()) {
            section(box, "saran")
            val d = ctx.resources.displayMetrics.density
            for (t in tips) {
                val c = when (t.level) {
                    Advice.Level.BAD -> pal.neg; Advice.Level.WARN -> pal.warn
                    Advice.Level.GOOD -> pal.ok; Advice.Level.INFO -> pal.inC
                }
                box.addView(LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, dp(6), 0, dp(6))
                    // tanda: mono = titik penuh (penting) / bulatan kosong (info, bagus); warna = sesuai tingkat
                    val solid = pal.colored || t.level == Advice.Level.BAD || t.level == Advice.Level.WARN
                    addView(View(ctx).apply {
                        background = if (solid) TodayDot(if (pal.colored) c else pal.ink) else RingDot(pal.ink, 1.2f * d)
                    }, LinearLayout.LayoutParams(dp(8), dp(8)).apply { topMargin = dp(5); marginEnd = dp(10) })
                    addView(text(13.5f).apply { text = t.text; setLineSpacing(0f, 1.15f) },
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }, full())
            }
            box.addView(text(11f, pal.soft).apply {
                text = "saran otomatis dari angka laporanmu, dihitung di HP. bukan nasihat keuangan profesional."
                setPadding(0, dp(10), 0, 0)
            }, full())
        }
        return page
    }

    /** Dipanggil saat bulan diganti. */
    var rebuild: (() -> Unit)? = null
}
