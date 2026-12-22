package id.huruf.launcher

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.AlarmClock
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.GestureDetector
import android.media.session.MediaController
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsetsController
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors
import kotlin.math.abs

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var root: FrameLayout
    private lateinit var home: LinearLayout
    private lateinit var appsBox: LinearLayout
    private lateinit var info: TextView
    private lateinit var drawer: LinearLayout
    private lateinit var drawerTitle: TextView
    private lateinit var search: EditText
    private lateinit var list: ListView
    private lateinit var sortBtn: TextView
    private lateinit var index: AlphaIndex
    private lateinit var gestures: GestureDetector

    private val ui = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val adapter = AppAdapter()
    private var allApps: List<AppItem> = emptyList()
    private var shown: List<AppItem> = emptyList()
    private val homeAppViews = ArrayList<View>()
    private val homeRows = ArrayList<View>()
    private var calInset = 0
    private var nowRow: LinearLayout? = null
    private var wave: WaveView? = null
    private var nowText: TextView? = null
    private var nowSub: TextView? = null
    private var nowCtrls: View? = null
    private var playBtn: GlyphView? = null
    private val now by lazy { NowPlaying(this) }
    private var nowMode: NowPlaying.Mode? = null
    private var nowMedia: NowPlaying.Media? = null
    private var nowPoll = 0
    private var drawerOpen = false
    /** Tab yang sedang dibuka: [TAB_HOME], [TAB_FIN], [TAB_GAMES], [TAB_MEDIA]. */
    private var tab = TAB_HOME
    private val onTab get() = tab != TAB_HOME
    private val financeOpen get() = tab == TAB_FIN
    private var tabView: View? = null
    private var mediaPage: MediaPage? = null
    private var mediaPoll = 0
    private var finPage: FinancePage? = null
    private var finStatus = ""
    private var finLoading = false
    private var homeTabs: View? = null
    private var lastFinTry = 0L
    private var pickSlot: String? = null
    private var flung = false
    private var dark = true
    private var cat: CatView? = null
    private var stage: CatStage? = null
    private var birds: BirdStage? = null
    private val topViews = ArrayList<View>()
    private lateinit var dock: LinearLayout
    private val dockViews = ArrayList<View>()
    private var batteryText: TextView? = null
    private var builtDay = -1
    private var batteryBar: BatteryBar? = null
    private val tickReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context?, i: Intent?) {
            when (i?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
                    if (level >= 0) {
                        val pct = level * 100 / scale
                        batteryBar?.update(pct, charging)
                        val suffix = when {
                            charging && pct >= 100 -> " · penuh"
                            charging -> " · mengisi"
                            else -> ""
                        }
                        // angka persen tetap, keterangan mengisi lebih kecil dan redup
                        batteryText?.text = android.text.SpannableStringBuilder("$pct%").apply {
                            if (suffix.isNotEmpty()) {
                                val st = length
                                append(suffix)
                                setSpan(android.text.style.RelativeSizeSpan(0.72f), st, length, 0)
                                setSpan(android.text.style.ForegroundColorSpan(Look.dim(dark)), st, length, 0)
                            }
                        }
                    }
                }
                else -> {
                    // ganti hari: bangun ulang kalender
                    val day = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
                    if (builtDay != -1 && day != builtDay && !drawerOpen) build()
                }
            }
        }
    }

    private val appsChanged = object : LauncherApps.Callback() {
        override fun onPackageRemoved(p: String, u: UserHandle) = loadApps()
        override fun onPackageAdded(p: String, u: UserHandle) = loadApps()
        override fun onPackageChanged(p: String, u: UserHandle) = loadApps()
        override fun onPackagesAvailable(p: Array<out String>, u: UserHandle, r: Boolean) = loadApps()
        override fun onPackagesUnavailable(p: Array<out String>, u: UserHandle, r: Boolean) = loadApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        root = FrameLayout(this)
        setContentView(root)
        gestures = GestureDetector(this, HomeGestures())
        getSystemService(LauncherApps::class.java).registerCallback(appsChanged)
        loadApps()
    }

    override fun onDestroy() {
        getSystemService(LauncherApps::class.java).unregisterCallback(appsChanged)
        io.shutdown()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        build()
        refreshWeather()
        registerReceiver(tickReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        })
        NotifService.onChange = {
            ui.post {
                renderHome()
                if (drawerOpen) adapter.notifyDataSetChanged()
                nowPoll = 0
            }
        }
        nowPoll = 0
        ui.removeCallbacks(nowTick)
        ui.post(nowTick)
    }

    // ---------- Musik / panggilan yang sedang berlangsung ----------

    private val nowTick: Runnable = object : Runnable {
        override fun run() {
            if (nowRow == null) return
            // cek sesi setiap ~1 detik, animasi setiap 60 ms
            if (nowPoll <= 0) { refreshNow(); nowPoll = 16 }
            nowPoll--
            val mode = nowMode
            if (mode != null && !drawerOpen) {
                val active = mode == NowPlaying.Mode.CALL || nowMedia?.playing == true
                now.fill(wave!!, android.os.SystemClock.uptimeMillis(), mode, active)
                wave!!.step()
            }
            ui.postDelayed(this, if (mode != null) 60L else 1000L)
            if (mode == null) nowPoll = 0
        }
    }

    private fun refreshNow() {
        val call = NotifService.call
        val media = if (call == null) now.current() else null
        nowMode = when { call != null -> NowPlaying.Mode.CALL; media != null -> NowPlaying.Mode.MUSIC; else -> null }
        nowMedia = media
        val t = nowText ?: return
        val sub = nowSub!!
        when {
            call != null -> {
                t.text = "☎  " + call.name.ifEmpty { "Panggilan" }
                sub.text = if (call.since > 0) {
                    val sec = ((System.currentTimeMillis() - call.since) / 1000).coerceAtLeast(0)
                    "%d:%02d".format(sec / 60, sec % 60)
                } else "sedang menelepon"
                nowCtrls?.visibility = View.GONE
            }
            media != null -> {
                t.text = media.title.ifBlank { "Sedang diputar" }
                sub.text = media.artist.ifBlank { if (media.playing) "diputar" else "dijeda" }
                t.alpha = if (media.playing) 1f else 0.6f
                nowCtrls?.visibility = View.VISIBLE
                playBtn?.glyph = if (media.playing) GlyphView.Glyph.PAUSE else GlyphView.Glyph.PLAY
            }
        }
        nowRow?.visibility = if (nowMode != null) View.VISIBLE else View.GONE
    }

    private fun openNow() {
        val call = NotifService.call
        if (call != null) { NotifService.openCall(this, call); return }
        val m = nowMedia ?: return
        val pi = m.controller.sessionActivity
        val ok = pi != null && try { pi.send(); true } catch (_: Exception) { false }
        if (!ok) packageManager.getLaunchIntentForPackage(m.pkg)?.let { tryStart(it) }
    }

    override fun onPause() {
        NotifService.onChange = null
        ui.removeCallbacks(mediaTick)
        ui.removeCallbacks(nowTick)
        try { unregisterReceiver(tickReceiver) } catch (_: Exception) { }
        super.onPause()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Tombol beranda ditekan saat sudah di beranda.
        closeDrawer()
        closeTab()
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (drawerOpen) closeDrawer()
        else if (onTab) closeTab()
        // Di beranda, tombol kembali tidak melakukan apa-apa.
    }

    // ---------- Membangun tampilan ----------

    private fun build() {
        dark = Look.isDark(this, prefs)
        Look.applyBars(this, prefs)
        root.removeAllViews()
        drawerOpen = false
        pickSlot = null
        Look.padForInsets(root, Look.dp(this, 28), Look.dp(this, 20))
        buildHome()
        stage = if (prefs.catMode == 2) CatStage(this).apply {
            dotColor = Look.fg(dark)
            ledgeViews = { homeAppViews + topViews }
            passThrough = { x, y -> onHomeRow(x, y) }
        } else null
        stage?.let { st ->
            root.addView(st, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            // lantai kucing = bagian atas bar bawah
            dock.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val lp = st.layoutParams as FrameLayout.LayoutParams
                val want = if (v.height > 0) v.height + Look.dp(this, 4) else 0
                if (lp.bottomMargin != want) { lp.bottomMargin = want; st.layoutParams = lp }
            }
        }
        // dua burung pipit: hinggap di atas tulisan atau turun ke lantai di atas bar bawah
        birds = if (prefs.birds) BirdStage(this).apply {
            dotColor = Look.fg(dark)
            ledgeViews = { homeAppViews + topViews }
        } else null
        birds?.let { bs ->
            root.addView(bs, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            dock.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val lp = bs.layoutParams as FrameLayout.LayoutParams
                val want = if (v.height > 0) v.height + Look.dp(this, 2) else 0
                if (lp.bottomMargin != want) { lp.bottomMargin = want; bs.layoutParams = lp }
            }
        }
        buildDrawer()
        renderHome()
        tabView = null
        if (onTab && tab in tabsAvailable()) openTab(tab) else tab = TAB_HOME
    }

    // ---------- Tab: Home / Finance / Games / Media ----------

    /** Tab yang tersedia, urut kiri ke kanan. */
    private fun tabsAvailable(): List<Int> = listOfNotNull(
        TAB_HOME,
        TAB_FIN.takeIf { prefs.financeUrl != null },
        TAB_GAMES.takeIf { prefs.tabGames },
        TAB_MEDIA.takeIf { prefs.tabMedia },
    )

    /**
     * Blok tab memanjang selebar deretan ikon bar bawah, tepat di atasnya. Tab aktif terisi penuh dengan
     * ikon dan nama; tab lain hanya ikon (supaya empat tab tetap muat).
     */
    private fun tabRow(active: Int, fg: Int, dim: Int, bg: Int): View = LinearLayout(this).apply {
        val d = resources.displayMetrics.density
        orientation = LinearLayout.HORIZONTAL
        val pad = Look.dp(this@MainActivity, 3)
        setPadding(pad, pad, pad, pad)
        background = GradientDrawable().apply {
            cornerRadius = 14 * d
            setStroke(Math.max(1, (1 * d).toInt()), dim)
        }
        val tabs = tabsAvailable()
        val few = tabs.size <= 2
        for (t in tabs) {
            val on = t == active
            val (label, g) = TAB_INFO.getValue(t)
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                val ink = if (on) bg else dim
                if (on) background = GradientDrawable().apply { cornerRadius = 11 * d; setColor(fg) }
                addView(GlyphView(this@MainActivity).apply {
                    glyph = g; color = ink; iconSizePx = Look.dp(this@MainActivity, 18)
                }, LinearLayout.LayoutParams(Look.dp(this@MainActivity, 20), Look.dp(this@MainActivity, 20)))
                if (on || few) addView(text(14f, ink, fixed = true).apply {
                    text = label; maxLines = 1
                }, wrap().apply { marginStart = Look.dp(this@MainActivity, 8) })
                setOnClickListener { openTab(t) }
                contentDescription = label
            }, LinearLayout.LayoutParams(0, Look.dp(this@MainActivity, 36), if (on && !few) 2.2f else 1f))
        }
    }

    /** Pasang ulang blok tab (warna mengikuti tab yang aktif). */
    private fun refreshTabs() {
        val old = homeTabs ?: return
        val i = home.indexOfChild(old)
        if (i < 0) return
        val pal = if (financeOpen && prefs.financeColor) FinPalette.COLOR else FinPalette.mono(dark)
        val v = tabRow(tab, pal.ink, pal.soft, pal.bg)
        v.layoutParams = old.layoutParams
        home.removeViewAt(i)
        home.addView(v, i)
        homeTabs = v
    }

    private fun dockFg() = if (financeOpen && prefs.financeColor) FinPalette.COLOR.ink else Look.fg(dark)
    private fun dockDim() = if (financeOpen && prefs.financeColor) FinPalette.COLOR.soft else Look.dim(dark)

    /** Daftar job di satu tanggal (dari kalender beranda). */
    private fun showDayJobs(date: String, list: List<FinanceData.Job>) {
        val msg = list.joinToString("\n\n") { j ->
            val time = j.t1 + if (j.t2.isNotEmpty() && j.t2 != j.t1) "–" + j.t2 else ""
            val pay = when {
                j.sisa <= 0 -> "lunas"
                j.paid > 0 -> "sisa " + Money.rp(j.sisa)
                else -> "belum bayar " + Money.rp(j.total)
            }
            listOf(listOf(time, j.jenis).filter { it.isNotBlank() }.joinToString("  "), j.cust, j.lok, pay)
                .filter { it.isNotBlank() }.joinToString("\n")
        }
        Look.dialog(this, prefs).setTitle(Money.dayLabel(date)).setMessage(msg)
            .setPositiveButton("Buka Finance") { _, _ -> openTab(TAB_FIN) }
            .setNegativeButton("Tutup", null).show()
    }

    private fun openTab(t: Int) {
        if (t == TAB_HOME) { closeTab(); return }
        if (t !in tabsAvailable()) return
        closeDrawer()
        tab = t
        renderTab()
        if (t == TAB_FIN && Finance.cacheAgeMs(this) > 10 * 60_000L) loadFinance()
    }

    /** Geser kiri/kanan: tab berikutnya / sebelumnya. */
    private fun stepTab(dir: Int): Boolean {
        val tabs = tabsAvailable()
        val i = tabs.indexOf(tab)
        val j = i + dir
        if (i < 0 || j !in tabs.indices) return false
        openTab(tabs[j]); return true
    }

    /** Bangun isi tab yang aktif di atas beranda; blok tab dan bar bawah tetap di tempatnya. */
    private fun renderTab() {
        mediaPage = null
        ui.removeCallbacks(mediaTick)
        val colored = financeOpen && prefs.financeColor
        val v: View = when (tab) {
            TAB_FIN -> {
                val pg = FinancePage(this, prefs, dark, onRefresh = { finStatus = ""; loadFinance() }, onToggleColor = {
                    prefs.financeColor = !prefs.financeColor; renderTab()
                })
                pg.month = finPage?.month
                finPage = pg
                pg.rebuild = { renderTab() }
                val data = Finance.cached(this)
                val status = when {
                    finLoading -> "mengambil data…"
                    finStatus.isNotEmpty() -> finStatus
                    data != null -> "data per " + data.stamp.replace('T', ' ')
                    else -> ""
                }
                pg.build(data, status)
            }
            TAB_GAMES -> gamesView()
            else -> {
                val mp = MediaPage(this, prefs, dark) { m -> openMediaSource(m) }
                mediaPage = mp
                mp.build().also {
                    mp.update(now.current())
                    mediaPoll = 0
                    ui.post(mediaTick)
                }
            }
        }
        tabView?.let { root.removeView(it) }
        tabView = v
        root.addView(v, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        fitTab()
        refreshTabs()
        renderDock()
        stage?.visibility = View.GONE
        birds?.visibility = View.GONE
        if (colored) {
            window.decorView.setBackgroundColor(FinPalette.COLOR.bg)
            if (Build.VERSION.SDK_INT >= 30) {
                val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                window.insetsController?.setSystemBarsAppearance(light, light)
            }
        } else Look.applyBars(this, prefs)
    }

    private fun loadFinance() {
        val url = prefs.financeUrl ?: return
        if (finLoading) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastFinTry < 30_000L && finStatus.isNotEmpty()) return  // baru saja gagal: tunggu ↻
        lastFinTry = now
        finLoading = true; finStatus = ""
        if (financeOpen) renderTab()
        io.execute {
            val err = Finance.fetch(applicationContext, url)
            ui.post {
                finLoading = false
                finStatus = err ?: ""
                // data baru: bangun ulang beranda supaya tanda jadwal di kalender ikut diperbarui
                if (err == null && !drawerOpen && !isFinishing) build()
                else if (financeOpen) renderTab()
            }
        }
    }

    private fun closeTab() {
        if (!onTab) return
        tab = TAB_HOME
        mediaPage = null
        ui.removeCallbacks(mediaTick)
        tabView?.let { root.removeView(it) }
        tabView = null
        stage?.visibility = View.VISIBLE
        birds?.visibility = View.VISIBLE
        Look.applyBars(this, prefs)
        refreshTabs()
        renderDock()
    }

    /** Batas bawah halaman tab = sedikit di atas blok tab. */
    private fun fitTab() {
        val v = tabView ?: return
        val tabs = homeTabs ?: return
        if (home.height == 0 || tabs.top == 0) { home.post { fitTab() }; return }
        val lp = v.layoutParams as FrameLayout.LayoutParams
        val want = home.height - tabs.top + Look.dp(this, 8)
        if (lp.bottomMargin != want) { lp.bottomMargin = want; v.layoutParams = lp }
    }

    // ---------- Tab Media ----------

    private val mediaTick: Runnable = object : Runnable {
        override fun run() {
            val mp = mediaPage ?: return
            if (mediaPoll <= 0) { mp.update(now.current()); mediaPoll = 20 }
            mediaPoll--
            if (!drawerOpen) mp.tick()
            ui.postDelayed(this, 50L)
        }
    }

    /** Buka aplikasi musik: sesi yang aktif, atau aplikasi musik pilihan (dipilih sekali). */
    private fun openMediaSource(m: NowPlaying.Media?) {
        if (m != null) {
            val ok = m.controller.sessionActivity?.let { try { it.send(); true } catch (_: Exception) { false } } ?: false
            if (!ok) packageManager.getLaunchIntentForPackage(m.pkg)?.let { tryStart(it) }
            return
        }
        val app = allApps.find { it.key == prefs.slot("media_app") }
        if (app != null) Apps.launch(this, app) else openDrawer("media_app")
    }

    // ---------- Tab Games ----------

    private fun gameList(): List<AppItem> {
        val added = prefs.gamesAdded; val removed = prefs.gamesRemoved; val hidden = prefs.hidden
        return allApps.filter { (it.game || it.key in added) && it.key !in removed && it.key !in hidden }
            .sortedBy { Apps.norm(Apps.label(prefs, it)) }
    }

    private fun gamesView(): View {
        val fg = Look.fg(dark); val dim = Look.dim(dark)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, Look.dp(this@MainActivity, 8), 0, Look.dp(this@MainActivity, 16)) }
        val games = gameList()
        box.addView(text(12f, dim, fixed = true).apply {
            text = "GAMES  ·  ${games.size}"; letterSpacing = 0.12f
            setPadding(0, 0, 0, Look.dp(this@MainActivity, 14))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        if (games.isEmpty()) box.addView(text(14f, dim).apply {
            text = "Belum ada game terdeteksi. Ketuk + tambah game untuk memilih sendiri."
        }, wrap())
        for ((i, app) in games.withIndex()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val pv = Look.dp(this@MainActivity, 9)
                setPadding(0, pv, 0, pv)
                addView(text(13f, dim, fixed = true).apply { text = "%02d".format(i + 1) },
                    LinearLayout.LayoutParams(Look.dp(this@MainActivity, 34), ViewGroup.LayoutParams.WRAP_CONTENT))
                addView(text(24f, fg).apply {
                    text = Apps.label(prefs, app); maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                setOnClickListener { Apps.launch(this@MainActivity, app) }
                setOnLongClickListener {
                    Look.dialog(this@MainActivity, prefs).setTitle(Apps.label(prefs, app))
                        .setItems(arrayOf("Hapus dari Games", "Info aplikasi")) { _, w ->
                            if (w == 0) {
                                prefs.gamesAdded = prefs.gamesAdded - app.key
                                if (app.game) prefs.gamesRemoved = prefs.gamesRemoved + app.key
                                renderTab()
                            } else Apps.appInfo(this@MainActivity, app)
                        }.show()
                    true
                }
            }
            box.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        box.addView(text(14f, dim).apply {
            text = "+ tambah game"
            setPadding(0, Look.dp(this@MainActivity, 16), 0, Look.dp(this@MainActivity, 8))
            setOnClickListener { openDrawer("game_add") }
        }, wrap())
        return ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setBackgroundColor(Look.bg(dark))
            addView(box, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
    }

    /** Teks dengan huruf pilihan. [fixed] = ukuran tidak ikut pengaturan "Ukuran teks". */
    private fun text(sizeSp: Float, color: Int = Look.fg(dark), fixed: Boolean = false) = TextView(this).apply {
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (fixed) sizeSp else sizeSp * Look.scale(prefs))
        typeface = Look.typeface(prefs)
        includeFontPadding = false
    }

    private fun buildHome() {
        topViews.clear()
        batteryBar = null
        batteryText = null
        builtDay = -1
        val g = Look.gravity(prefs)
        home = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = g
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = g
            setPadding(0, Look.dp(this@MainActivity, if (prefs.topStyle == 0) 12 else 24), 0, 0)
        }
        if (prefs.topStyle == 0) buildCalendarTop(top, g) else {
            if (prefs.showClock) {
                val clock = TextClock(this).apply {
                    format12Hour = "h:mm"
                    format24Hour = "HH:mm"
                    setTextColor(Look.fg(dark))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 56f * Look.scale(prefs))
                    typeface = Look.typeface(prefs)
                    includeFontPadding = false
                    setOnClickListener { tryStart(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
                }
                top.addView(clock, wrap())
                topViews.add(clock)
            }
            if (prefs.showDate) {
                val date = TextClock(this).apply {
                    format12Hour = "EEEE, d MMMM"
                    format24Hour = "EEEE, d MMMM"
                    setTextColor(Look.fg(dark))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * Look.scale(prefs))
                    typeface = Look.typeface(prefs)
                    setPadding(0, Look.dp(this@MainActivity, 6), 0, 0)
                    setOnClickListener {
                        tryStart(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))
                    }
                }
                top.addView(date, wrap())
                topViews.add(date)
            }
        }
        // baris cuaca rata dengan kalender (gaya kalender) atau dengan tepi (gaya jam besar)
        val infoInset = if (prefs.topStyle == 0) calInset else 0
        info = text(14f, Look.dim(dark)).apply { setPadding(infoInset, Look.dp(this@MainActivity, 6), 0, 0) }
        top.addView(info, wrap())
        // musik atau panggilan yang sedang berlangsung: gelombang dot matrix + judul / nama
        if (prefs.nowPlaying) {
            val w = WaveView(this).apply { color = Look.fg(dark) }
            // judul di atas, penyanyi / durasi di bawah
            val t = text(13f, Look.fg(dark), fixed = true).apply {
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            }
            val sub = text(11f, Look.dim(dark), fixed = true).apply {
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            }
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(Look.dp(this@MainActivity, 12), 0, Look.dp(this@MainActivity, 4), 0)
                addView(t, wrap()); addView(sub, wrap())
            }
            fun ctl(gl: GlyphView.Glyph, desc: String, act: (MediaController) -> Unit) = GlyphView(this).apply {
                glyph = gl
                color = Look.fg(dark)
                iconSizePx = Look.dp(this@MainActivity, 18)
                val pd = Look.dp(this@MainActivity, 7)
                setPadding(pd, pd, pd, pd)
                contentDescription = desc
                setOnClickListener {
                    nowMedia?.controller?.let { c -> try { act(c) } catch (_: Exception) { } }
                    nowPoll = 4 // perbarui status sebentar lagi
                }
            }
            val ctrls = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(ctl(GlyphView.Glyph.PREV, "lagu sebelumnya") { it.transportControls.skipToPrevious() }, wrap())
                playBtn = ctl(GlyphView.Glyph.PAUSE, "putar atau jeda") { c ->
                    if (c.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING) c.transportControls.pause()
                    else c.transportControls.play()
                }
                addView(playBtn, wrap())
                addView(ctl(GlyphView.Glyph.NEXT, "lagu berikutnya") { it.transportControls.skipToNext() }, wrap())
            }
            nowRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(infoInset, Look.dp(this@MainActivity, 10), 0, 0)
                visibility = View.GONE
                addView(w, LinearLayout.LayoutParams(Look.dp(this@MainActivity, 90), Look.dp(this@MainActivity, 28)))
                addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(ctrls, wrap())
                setOnClickListener { openNow() }
            }
            texts.setOnClickListener { openNow() }
            top.addView(nowRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            wave = w; nowText = t; nowSub = sub; nowCtrls = ctrls
            nowPoll = 0
        } else { nowRow = null; wave = null; nowText = null }
        home.addView(top, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        appsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL or g
        }
        home.addView(appsBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        cat = if (prefs.catMode == 1) CatView(this).apply { dotColor = Look.fg(dark) } else null
        cat?.let { home.addView(it, wrap()) }
        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        homeTabs = null
        if (tabsAvailable().size > 1) {
            val tabs = tabRow(TAB_HOME, Look.fg(dark), Look.dim(dark), Look.bg(dark))
            homeTabs = tabs
            home.addView(tabs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = Look.dp(this@MainActivity, 8)
            })
            // tepi kiri/kanan blok = tepi ikon pertama dan terakhir di bar bawah
            dock.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val t = homeTabs ?: return@addOnLayoutChangeListener
                val n = dock.childCount
                val inset = if (n > 0 && v.width > 0) {
                    val icon = (dockViews.firstOrNull() as? GlyphView)?.iconSizePx ?: Look.dp(this, 24)
                    ((v.width / n - icon) / 2).coerceAtLeast(0)
                } else 0
                val lp = t.layoutParams as LinearLayout.LayoutParams
                if (lp.leftMargin != inset) {
                    lp.leftMargin = inset; lp.rightMargin = inset
                    v.post { t.layoutParams = lp }
                }
            }
        }
        home.addView(dock, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(home, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        updateInfo()
    }

    /**
     * Gaya kalender: tanggal + jam kecil di pojok, kalender bulan, bar baterai.
     * Semua teks memakai [text] yang sama dengan nama aplikasi, jadi hurufnya selalu seragam.
     * Lebar blok = lebar tabel kalender (7 kolom), jadi baris tanggal tidak melebihinya.
     */
    private fun buildCalendarTop(top: LinearLayout, g: Int) {
        val sc = 1f   // kalender, jam & baterai berukuran tetap
        // kalender selebar layar (dikurangi margin kiri-kanan beranda), 7 kolom sama lebar
        val dm = resources.displayMetrics
        val avail = minOf(dm.widthPixels, dm.heightPixels).let { if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) dm.widthPixels / 2 else dm.widthPixels } - Look.dp(this, 28) * 2
        val cellW = (avail / 7).coerceIn(Look.dp(this, 36), Look.dp(this, 64))
        val rowH = (cellW * 0.56f).toInt().coerceIn(Look.dp(this, 24), Look.dp(this, 30))
        val inset = cellW / 4
        calInset = inset
        val openCal = View.OnClickListener {
            tryStart(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))
        }
        val block = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // baris atas: tanggal (kiri) + jam kecil (kanan), selebar kalender
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(inset, 0, inset, 0)
        }
        fun clockText(f12: String, f24: String) = TextClock(this).apply {
            format12Hour = f12
            format24Hour = f24
            setTextColor(Look.fg(dark))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f * sc)
            typeface = Look.typeface(prefs)
            includeFontPadding = false
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val date = clockText("EEEE, d MMMM", "EEEE, d MMMM").apply { setOnClickListener(openCal) }
        val clock = clockText("h:mm a", "HH:mm").apply {
            setPadding(Look.dp(this@MainActivity, 8), 0, 0, 0)
            setOnClickListener { tryStart(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
        }
        header.addView(date, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(clock, wrap())
        block.addView(header, LinearLayout.LayoutParams(cellW * 7, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = Look.dp(this@MainActivity, 8)
        })
        topViews.add(date)

        // tabel kalender
        val cal = java.util.Calendar.getInstance()
        builtDay = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val today = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val days = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
        val firstDow = cal.firstDayOfWeek
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
        val lead = (cal.get(java.util.Calendar.DAY_OF_WEEK) - firstDow + 7) % 7
        val names = java.text.DateFormatSymbols.getInstance(java.util.Locale.getDefault()).shortWeekdays

        fun cell(label: String, color: Int) = text(16f, color, fixed = true).apply {
            text = label
            gravity = Gravity.CENTER
            maxLines = 1
        }
        fun newRow() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }.also {
            block.addView(it, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, rowH))
        }
        val head = newRow()
        for (i in 0 until 7) {
            val dow = (firstDow - 1 + i) % 7 + 1
            head.addView(cell(names[dow].trim().take(1).uppercase(), Look.dim(dark)), LinearLayout.LayoutParams(cellW, rowH))
        }
        topViews.add(head)
        var row = newRow()
        repeat(lead) { row.addView(View(this), LinearLayout.LayoutParams(cellW, rowH)) }
        // jadwal motret dari tab Finance: titik kecil di bawah tanggal, ketuk untuk melihat
        val jobDays = if (prefs.financeUrl != null) Finance.cached(this)?.jobsByDate().orEmpty() else emptyMap()
        val ym = "%04d-%02d".format(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)
        val markPx = 1.6f * resources.displayMetrics.density
        for (d in 1..days) {
            if ((lead + d - 1) % 7 == 0 && d != 1) row = newRow()
            val v = if (d == today) cell(d.toString(), Look.bg(dark)).apply { background = TodayDot(Look.fg(dark)) }
                else cell(d.toString(), if (d < today) Look.dim(dark) else Look.fg(dark))
            val key = "$ym-%02d".format(d)
            jobDays[key]?.let { list ->
                val mark = JobMark(if (d == today) Look.bg(dark) else if (d < today) Look.dim(dark) else Look.fg(dark), markPx)
                v.background = v.background?.let { android.graphics.drawable.LayerDrawable(arrayOf(it, mark)) } ?: mark
                v.setOnClickListener { showDayJobs(key, list) }
            }
            row.addView(v, LinearLayout.LayoutParams(cellW, rowH))
        }
        block.setOnClickListener(openCal)

        // bar baterai + persen
        if (prefs.batteryBar) {
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(inset, 0, inset, 0)
            }
            // titik baterai mengisi lebar kalender, menyisakan tempat untuk angka persen
            val dotPitch = ((cellW * 7 - inset * 2 - Look.dp(this, 128)) / 20f).coerceIn(Look.dp(this, 6).toFloat(), Look.dp(this, 11).toFloat())
            val bb = BatteryBar(this).apply { fg = Look.fg(dark); textScale = sc; shape = prefs.batteryShape; pitchPx = dotPitch }
            val pct = text(15f, fixed = true).apply {
                setPadding(Look.dp(this@MainActivity, 10), 0, 0, 0)
                maxLines = 1
                setSingleLine()
                ellipsize = null
            }
            line.addView(bb, wrap())
            line.addView(pct, wrap())
            block.addView(line, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = Look.dp(this@MainActivity, 8)
            })
            batteryBar = bb
            batteryText = pct
            topViews.add(line)
        }
        top.addView(block, wrap())
    }

    private fun wrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun renderHome() {
        if (!::appsBox.isInitialized) return
        appsBox.removeAllViews()
        homeAppViews.clear()
        homeRows.clear()
        val byKey = allApps.associateBy { it.key }
        val withPreview = prefs.notifPreview
        val withCount = prefs.notifCount
        val v = Look.dp(this, 10)
        val dotSize = Look.dp(this, 24)
        val dotGap = Look.dp(this, 12)
        val firstMsgs = ArrayList<View>()
        val secondMsgs = ArrayList<View>()
        for (i in 0 until prefs.homeCount.coerceAtMost(MAX_HOME)) {
            val slot = "home_$i"
            val app = prefs.slot(slot)?.let { byKey[it] }
            val open = View.OnClickListener { if (app != null) Apps.launch(this@MainActivity, app) else openDrawer(slot) }
            val menu = View.OnLongClickListener { slotMenu(slot, app); true }
            val msgs = if (withPreview && app != null) NotifService.previews(app) else emptyList()
            // baris nama: [bulatan]  Nama
            val head = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Look.gravity(prefs) or Gravity.CENTER_VERTICAL
            }
            if (withCount) {
                // bulatan penuh berisi jumlah (seperti tanggal hari ini), atau bulatan kosong kalau tidak ada
                val n = app?.let { NotifService.count(it) } ?: 0
                val badge = text(if (n > 99) 8f else if (n > 9) 10f else 12f, Look.bg(dark), fixed = true).apply {
                    gravity = Gravity.CENTER
                    if (n > 0) {
                        text = if (n > 99) "99+" else n.toString()
                        background = TodayDot(Look.fg(dark))
                        typeface = android.graphics.Typeface.create(typeface, android.graphics.Typeface.BOLD)
                    } else {
                        text = ""
                        background = RingDot(Look.dim(dark), 1.5f * resources.displayMetrics.density)
                    }
                    visibility = if (app != null) View.VISIBLE else View.INVISIBLE
                    setOnClickListener(open); setOnLongClickListener(menu)
                }
                head.addView(badge, LinearLayout.LayoutParams(dotSize, dotSize).apply { marginEnd = dotGap })
            }
            val t = text(26f, if (app == null) Look.dim(dark) else Look.fg(dark)).apply {
                text = if (app == null) "pilih aplikasi" else Apps.label(prefs, app)
                alpha = if (app == null) 0.6f else 1f
                maxLines = 1
                setPadding(0, v, 0, if (msgs.isEmpty()) v else Look.dp(this@MainActivity, 2))
                setOnClickListener(open); setOnLongClickListener(menu)
            }
            head.addView(t, wrap())
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Look.gravity(prefs)
                addView(head, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            // pesan di bawah nama, rata dengan nama
            val indent = if (withCount) dotSize + dotGap else 0
            for ((k, pv) in msgs.withIndex()) {
                val m = text(13f, Look.dim(dark)).apply {
                    text = pv.text
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    gravity = Look.gravity(prefs)
                    setPadding(indent, Look.dp(this@MainActivity, 1), 0,
                        if (k == msgs.size - 1) v else Look.dp(this@MainActivity, 1))
                    setOnClickListener {
                        if (NotifService.open(this@MainActivity, pv)) Apps.bumpUsage(this@MainActivity, app!!)
                        else Apps.launch(this@MainActivity, app!!)
                    }
                    setOnLongClickListener(menu)
                }
                row.addView(m, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                if (k == 0) firstMsgs.add(m) else secondMsgs.add(m)
            }
            appsBox.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            homeAppViews.add(t)
            homeRows.add(row)
        }
        // kalau tidak muat: sembunyikan pesan kedua dulu (dari bawah), lalu pesan pertama
        if (firstMsgs.isNotEmpty()) appsBox.post {
            var over = (0 until appsBox.childCount).sumOf { appsBox.getChildAt(it).height } - appsBox.height
            for (m in secondMsgs.asReversed() + firstMsgs.asReversed()) {
                if (over <= 0) break
                over -= m.height
                m.visibility = View.GONE
            }
        }
        renderDock()
    }

    private fun renderDock() {
        dock.removeAllViews()
        dockViews.clear()
        val n = prefs.dockCount
        dock.visibility = if (n > 0) View.VISIBLE else View.GONE
        // tab Finance punya deretan ikon sendiri (slot 10, 11, …), diatur seperti bar bawah biasa
        val base = tab * 10
        for (k in 0 until n) {
            val i = base + k
            val slot = "dock_$i"
            val app = Apps.dockApp(prefs, i, allApps)
            val label = app?.let { Apps.dockLabel(prefs, i, it) }
            val v: View = if (prefs.dockText) {
                text(13f, if (app == null) dockDim() else dockFg()).apply {
                    text = if (app == null) "+" else Apps.labelWithCount(prefs, app, dockDim(), label)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    val pv = Look.dp(this@MainActivity, 16)
                    setPadding(Look.dp(this@MainActivity, 2), pv, Look.dp(this@MainActivity, 2), pv)
                }
            } else {
                GlyphView(this).apply {
                    color = if (app == null) dockDim() else dockFg()
                    iconSizePx = (Look.dp(this@MainActivity, 24) * Look.scale(prefs)).toInt()
                    if (app == null) { glyph = GlyphView.Glyph.LETTER; letter = "+" }
                    else {
                        val chosen = prefs.dockGlyph(i)?.let { n -> GlyphView.Glyph.entries.firstOrNull { it.name == n } }
                        glyph = if (chosen == null || chosen == GlyphView.Glyph.AUTO) GlyphView.guess(app.pkg) else chosen
                        letter = (label ?: app.label).trim().take(1).uppercase()
                        badge = prefs.notifCount && NotifService.count(app) > 0
                    }
                    contentDescription = label ?: "tambah aplikasi"
                }
            }
            v.setOnClickListener { if (app != null) Apps.launch(this, app) else openDrawer(slot) }
            v.setOnLongClickListener { dockMenu(i, app); true }
            dock.addView(v, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            dockViews.add(v)
        }
    }

    private fun dockMenu(i: Int, app: AppItem?) {
        val slot = "dock_$i"
        if (app == null) { openDrawer(slot); return }
        val items = arrayOf("Ganti aplikasi", "Ganti ikon", "Ganti nama di bar", "Info aplikasi", "Kosongkan")
        Look.dialog(this, prefs).setTitle(Apps.dockLabel(prefs, i, app)).setItems(items) { _, w ->
            when (w) {
                0 -> openDrawer(slot)
                1 -> {
                    val glyphs = GlyphView.Glyph.entries.filter { it.pickable }
                    val cur = prefs.dockGlyph(i)?.let { n -> glyphs.indexOfFirst { it.name == n } }?.takeIf { it >= 0 } ?: 0
                    Look.dialog(this, prefs).setTitle("Ikon")
                        .setSingleChoiceItems(glyphs.map { it.title }.toTypedArray(), cur) { d, g ->
                            prefs.setDockGlyph(i, glyphs[g].name); d.dismiss(); renderDock()
                        }.show()
                }
                2 -> {
                    val input = EditText(this).apply { setText(Apps.dockLabel(prefs, i, app)); setSingleLine(); selectAll() }
                    val box = FrameLayout(this).apply {
                        val pad = Look.dp(this@MainActivity, 20); setPadding(pad, pad / 2, pad, 0); addView(input)
                    }
                    Look.dialog(this, prefs).setTitle("Nama di bar bawah").setView(box)
                        .setPositiveButton("Simpan") { _, _ -> prefs.setDockLabel(i, input.text.toString()); renderDock() }
                        .setNeutralButton("Nama asli") { _, _ -> prefs.setDockLabel(i, Apps.label(prefs, app)); renderDock() }
                        .setNegativeButton("Batal", null).show()
                }
                3 -> Apps.appInfo(this, app)
                4 -> { prefs.setSlot(slot, ""); prefs.setDockLabel(i, null); prefs.setDockGlyph(i, null); renderDock() }
            }
        }.show()
    }

    private fun buildDrawer() {
        drawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setBackgroundColor(Look.bg(dark))
        }
        drawerTitle = text(13f, Look.dim(dark)).apply { visibility = View.GONE }
        drawer.addView(drawerTitle, wrap())
        search = EditText(this).apply {
            hint = "cari aplikasi…"
            background = null
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_GO
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f * Look.scale(prefs))
            typeface = Look.typeface(prefs)
            gravity = Look.gravity(prefs)
            setPadding(0, Look.dp(this@MainActivity, 12), 0, Look.dp(this@MainActivity, 12))
            Look.styleInput(this, dark)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) = filter()
            })
            setOnEditorActionListener { _, _, _ -> shown.firstOrNull()?.let { choose(it) }; true }
        }
        sortBtn = text(14f, Look.dim(dark), fixed = true).apply {
            val ph = Look.dp(this@MainActivity, 12)
            setPadding(ph, ph, 0, ph)
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            setOnClickListener { sortMenu() }
            contentDescription = "urutan aplikasi"
        }
        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(search, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(sortBtn, wrap())
            addView(GlyphView(this@MainActivity).apply {
                glyph = GlyphView.Glyph.SETTINGS
                color = Look.dim(dark)
                iconSizePx = Look.dp(this@MainActivity, 20)
                val ph = Look.dp(this@MainActivity, 12)
                setPadding(ph, ph, 0, ph)
                contentDescription = "pengaturan"
                setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
            }, wrap())
        }
        drawer.addView(searchRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        list = ListView(this).apply {
            adapter = this@MainActivity.adapter
            divider = null
            isVerticalScrollBarEnabled = false
            selector = android.graphics.drawable.ColorDrawable(0)
            overScrollMode = View.OVER_SCROLL_NEVER
            setOnItemClickListener { _, _, pos, _ -> choose(shown[pos]) }
            setOnItemLongClickListener { _, _, pos, _ -> appMenu(shown[pos]); true }
        }
        val closer = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 == null) return false
                val dy = e2.y - e1.y
                if (dy > Look.dp(this@MainActivity, 80) && abs(dy) > abs(e2.x - e1.x) && !list.canScrollVertically(-1)) {
                    closeDrawer(); return true
                }
                return false
            }
        })
        list.setOnTouchListener { _, ev -> closer.onTouchEvent(ev); false }
        // daftar + strip huruf di kanan (menumpuk; daftar diberi jarak kanan agar tidak tertutup)
        index = AlphaIndex(this).apply {
            fg = Look.fg(dark); dim = Look.dim(dark); typeface = Look.typeface(prefs)
            setPadding(0, Look.dp(this@MainActivity, 8), 0, Look.dp(this@MainActivity, 8))
            onPick = { ch ->
                val pos = Letters.nearestPresent(ch, shown.map { Apps.indexLetter(Apps.label(prefs, it)) })
                if (pos >= 0) list.setSelection(pos)
            }
        }
        val listBox = FrameLayout(this).apply {
            addView(list, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(index, FrameLayout.LayoutParams(Look.dp(this@MainActivity, 76), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END))
        }
        drawer.addView(listBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(drawer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    // ---------- Laci aplikasi ----------

    private fun openDrawer(slot: String?) {
        if (onTab) {
            tabView?.visibility = View.GONE
            Look.applyBars(this, prefs)
        }
        pickSlot = slot
        drawerTitle.text = when {
            slot == null -> ""
            slot.startsWith("home_") -> "pilih aplikasi untuk beranda"
            slot.startsWith("dock_") -> "pilih aplikasi untuk bar bawah"
            slot == "game_add" -> "pilih game untuk tab Games"
            slot == "media_app" -> "pilih aplikasi musik"
            slot == "swipeLeft" -> "pilih aplikasi untuk geser kiri"
            else -> "pilih aplikasi untuk geser kanan"
        }
        drawerTitle.visibility = if (slot == null) View.GONE else View.VISIBLE
        search.setText("")
        filter()
        list.setSelection(0)
        drawer.visibility = View.VISIBLE
        home.visibility = View.GONE
        stage?.visibility = View.GONE
        birds?.visibility = View.GONE
        drawerOpen = true
        if (prefs.autoKeyboard) {
            search.requestFocus()
            ui.postDelayed({
                getSystemService(InputMethodManager::class.java).showSoftInput(search, InputMethodManager.SHOW_IMPLICIT)
            }, 80)
        }
    }

    private fun closeDrawer() {
        if (!::drawer.isInitialized || !drawerOpen) return
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(search.windowToken, 0)
        search.clearFocus()
        drawer.visibility = View.GONE
        home.visibility = View.VISIBLE
        drawerOpen = false
        pickSlot = null
        if (onTab) renderTab()   // kembali ke tab yang tadi dibuka (warna & bar ikut lagi)
        else {
            stage?.visibility = View.VISIBLE
            birds?.visibility = View.VISIBLE
        }
    }

    private fun filter() {
        if (!::search.isInitialized) return
        val q = Apps.norm(search.text.toString())
        val hidden = prefs.hidden
        val visible = allApps.filter { it.key !in hidden }
        val byName = compareBy<AppItem> { Apps.norm(Apps.label(prefs, it)) }
        shown = if (q.isEmpty()) when (prefs.drawerSort) {
            1 -> visible.sortedWith(byName.reversed())
            2 -> Apps.usageCounts(this).let { u -> visible.sortedWith(compareByDescending<AppItem> { u[it.key] ?: 0 }.then(byName)) }
            3 -> visible.sortedWith(compareByDescending<AppItem> { it.installed }.then(byName))
            else -> visible.sortedWith(byName)
        } else {
            visible.mapNotNull { a ->
                val n = Apps.norm(Apps.label(prefs, a))
                val initials = Apps.label(prefs, a).split(' ', '-', '.').mapNotNull { w -> w.firstOrNull()?.lowercaseChar() }.joinToString("")
                when {
                    n.startsWith(q) -> 0 to a
                    n.contains(q) -> 1 to a
                    initials.startsWith(q) -> 2 to a
                    else -> null
                }
            }.sortedWith(compareBy({ it.first }, { Apps.norm(Apps.label(prefs, it.second)) })).map { it.second }
        }
        adapter.notifyDataSetChanged()
        sortBtn.text = "⇅ " + SORT_NAMES[prefs.drawerSort.coerceIn(0, 3)]
        sortBtn.visibility = if (q.isEmpty()) View.VISIBLE else View.GONE
        // strip huruf hanya berguna saat urutan abjad dan tidak sedang mencari
        val alpha = prefs.drawerIndex && q.isEmpty() && prefs.drawerSort <= 1 && shown.size > 12
        index.visibility = if (alpha) View.VISIBLE else View.GONE
        if (alpha) index.present = shown.map { Apps.indexLetter(Apps.label(prefs, it)) }.toSet()
        val endPad = if (alpha) Look.dp(this, 36) else 0
        list.setPadding(0, 0, endPad, 0)
        list.clipToPadding = false
        if (q.isNotEmpty() && shown.size == 1 && prefs.autoLaunch && pickSlot == null) choose(shown[0])
    }

    private fun sortMenu() {
        val labels = arrayOf("A–Z", "Z–A", "Paling sering dibuka", "Baru dipasang")
        Look.dialog(this, prefs).setTitle("Urutkan aplikasi")
            .setSingleChoiceItems(labels, prefs.drawerSort.coerceIn(0, 3)) { d, w ->
                prefs.drawerSort = w; d.dismiss(); filter(); list.setSelection(0)
            }.show()
    }

        private fun choose(app: AppItem) {
        val slot = pickSlot
        if (slot == "game_add") {
            prefs.gamesAdded = prefs.gamesAdded + app.key
            prefs.gamesRemoved = prefs.gamesRemoved - app.key
            closeDrawer()
            return
        }
        if (slot != null) {
            prefs.setSlot(slot, app.key)
            if (slot.startsWith("dock_")) slot.removePrefix("dock_").toInt().let { prefs.setDockLabel(it, null); prefs.setDockGlyph(it, null) }
            closeDrawer()
            renderHome()
            if (!slot.startsWith("home_")) toast("Disimpan")
        } else {
            if (Apps.launch(this, app)) ui.postDelayed({ closeDrawer() }, 300)
        }
    }

    private inner class AppAdapter : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(p: Int) = shown[p]
        override fun getItemId(p: Int) = p.toLong()
        override fun getView(p: Int, convert: View?, parent: ViewGroup?): View {
            // gaya daftar isi buku: Nama · · · · · · 3
            val row = (convert as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Look.gravity(prefs)
                val v = Look.dp(this@MainActivity, 12)
                setPadding(0, v, 0, v)
                // nomor urut di kiri, lebar tetap supaya nama-nama tetap sejajar
                addView(text(14f, Look.dim(dark)).apply { gravity = Gravity.END },
                    LinearLayout.LayoutParams((Look.dp(this@MainActivity, 26) * Look.scale(prefs)).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        marginEnd = Look.dp(this@MainActivity, 14)
                    })
                addView(text(22f).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }, wrap())
                addView(LeaderView(this@MainActivity).apply { color = Look.dim(dark) },
                    LinearLayout.LayoutParams(0, Look.dp(this@MainActivity, 4), 1f).apply {
                        marginStart = Look.dp(this@MainActivity, 10); marginEnd = Look.dp(this@MainActivity, 10)
                    })
                addView(text(16f, Look.dim(dark)), wrap())
            }
            val app = shown[p]
            val n = if (prefs.notifCount) NotifService.count(app) else 0
            (row.getChildAt(0) as TextView).apply {
                text = (p + 1).toString()
                visibility = if (prefs.drawerNumbers) View.VISIBLE else View.GONE
            }
            (row.getChildAt(1) as TextView).text = Apps.label(prefs, app)
            row.getChildAt(2).visibility = if (n > 0) View.VISIBLE else View.GONE
            (row.getChildAt(3) as TextView).apply {
                text = if (n > 99) "99+" else n.toString()
                visibility = if (n > 0) View.VISIBLE else View.GONE
            }
            return row
        }
    }

    // ---------- Menu tekan lama ----------

    private fun slotMenu(slot: String, app: AppItem?) {
        if (app == null) { openDrawer(slot); return }
        val items = arrayOf("Ganti aplikasi", "Ganti nama", "Info aplikasi", "Kosongkan")
        Look.dialog(this, prefs).setTitle(Apps.label(prefs, app)).setItems(items) { _, w ->
            when (w) {
                0 -> openDrawer(slot)
                1 -> renameDialog(app)
                2 -> Apps.appInfo(this, app)
                3 -> { prefs.setSlot(slot, null); renderHome() }
            }
        }.show()
    }

    private fun appMenu(app: AppItem) {
        val items = arrayOf("Ganti nama", "Sembunyikan", "Info aplikasi", "Copot (uninstall)")
        Look.dialog(this, prefs).setTitle(Apps.label(prefs, app)).setItems(items) { _, w ->
            when (w) {
                0 -> renameDialog(app)
                1 -> { prefs.hidden = prefs.hidden + app.key; filter(); renderHome(); toast("Disembunyikan. Tampilkan lagi di Pengaturan.") }
                2 -> Apps.appInfo(this, app)
                3 -> tryStart(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")))
            }
        }.show()
    }

    private fun renameDialog(app: AppItem) {
        val input = EditText(this).apply {
            setText(prefs.rename(app.key) ?: app.label)
            setSingleLine()
            selectAll()
        }
        val box = FrameLayout(this).apply {
            val pad = Look.dp(this@MainActivity, 20)
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }
        Look.dialog(this, prefs).setTitle("Ganti nama").setView(box)
            .setPositiveButton("Simpan") { _, _ -> prefs.setRename(app.key, input.text.toString()); filter(); renderHome() }
            .setNeutralButton("Nama asli") { _, _ -> prefs.setRename(app.key, null); filter(); renderHome() }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ---------- Gestur beranda ----------

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (drawerOpen) return super.dispatchTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) birds?.scareAt(ev.rawX, ev.rawY)
        flung = false
        gestures.onTouchEvent(ev)
        if (flung) {
            // Gestur sudah dipakai: batalkan klik pada teks di bawah jari.
            val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    /** Apakah titik layar ini ada di salah satu baris aplikasi beranda (jumlah, nama, atau pesan)? */
    private fun onHomeRow(rawX: Float, rawY: Float): Boolean {
        val r = Rect()
        return homeRows.any { it.getGlobalVisibleRect(r) && r.contains(rawX.toInt(), rawY.toInt()) }
    }

    private fun onAppText(e: MotionEvent): Boolean {
        val r = Rect()
        if (stage?.hitCat(e.rawX, e.rawY) == true) return true
        return (homeAppViews + homeRows + dockViews + listOfNotNull(cat)).any { it.getGlobalVisibleRect(r) && r.contains(e.rawX.toInt(), e.rawY.toInt()) }
    }

    private inner class HomeGestures : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true

        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
            if (e1 == null) return false
            val dx = e2.x - e1.x
            val dy = e2.y - e1.y
            val min = Look.dp(this@MainActivity, 70)
            if (onTab) {
                // di tab lain: geser kiri/kanan pindah tab; geser atas-bawah untuk menggulir
                if (abs(dx) > abs(dy) && abs(dx) > min) { flung = true; if (!stepTab(if (dx < 0) 1 else -1) && dx > 0) closeTab() }
                return flung
            }
            if (abs(dy) > abs(dx)) {
                if (dy < -min) { flung = true; openDrawer(null) }
                else if (dy > min) { flung = true; if (prefs.swipeDownSearch) openDrawer(null) else expandNotifications() }
            } else {
                if (dx < -min && tabsAvailable().size > 1 && prefs.slot("swipeLeft") == null) { flung = true; stepTab(1) }
                else if (dx < -min) { flung = true; swipeApp("swipeLeft") }
                else if (dx > min) { flung = true; swipeApp("swipeRight") }
            }
            return flung
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (onTab) return false
            if (prefs.doubleTapLock && !onAppText(e)) lockScreen()
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            if (onTab) return
            if (!onAppText(e)) startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
        }
    }

    private fun swipeApp(slot: String) {
        val key = prefs.slot(slot)
        val app = allApps.find { it.key == key }
        if (app != null) Apps.launch(this, app) else openDrawer(slot)
    }

    @SuppressLint("WrongConstant")
    private fun expandNotifications() {
        try {
            val sb = getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sb)
        } catch (_: Exception) { }
    }

    private fun lockScreen() {
        if (LockService.lock()) return
        if (android.os.Build.VERSION.SDK_INT < 28) {
            toast("Kunci layar butuh Android 9 atau lebih baru"); return
        }
        toast("Aktifkan \"Huruf: kunci layar\" di Aksesibilitas")
        tryStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    // ---------- Data ----------

    private fun loadApps() {
        io.execute {
            val loaded = try { Apps.load(this) } catch (_: Exception) { emptyList() }
            ui.post {
                allApps = loaded
                renderHome()
                if (drawerOpen) filter()
            }
        }
    }

    private fun updateInfo() {
        val parts = ArrayList<String>()
        if (prefs.showBattery && prefs.topStyle != 0) {
            val b = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (b != null) {
                val level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val st = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                if (level >= 0) {
                    val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
                    parts.add("${level * 100 / scale}%" + if (charging) " ⚡" else "")
                }
            }
        }
        val city = prefs.weatherCity
        val w = prefs.weatherText
        if (city != null && w != null) parts.add("$w · $city")
        info.text = parts.joinToString("   ")
        info.visibility = if (parts.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun refreshWeather() {
        if (prefs.weatherCity == null) return
        if (System.currentTimeMillis() - prefs.weatherTime < 30 * 60 * 1000L) return
        val lat = prefs.weatherLat.toDouble()
        val lon = prefs.weatherLon.toDouble()
        val f = prefs.fahrenheit
        io.execute {
            val t = try { Weather.current(lat, lon, f) } catch (_: Exception) { null } ?: return@execute
            ui.post {
                prefs.weatherText = t
                prefs.weatherTime = System.currentTimeMillis()
                updateInfo()
            }
        }
    }

    private fun tryStart(i: Intent) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { toast("Tidak ada aplikasi yang cocok") }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    companion object {
        const val MAX_HOME = 6
        /** Slot bar bawah untuk tab Finance mulai dari nomor ini. */
        const val FIN_DOCK = 10
        const val TAB_HOME = 0
        const val TAB_FIN = 1
        const val TAB_GAMES = 2
        const val TAB_MEDIA = 3
        val TAB_INFO = mapOf(
            TAB_HOME to ("Home" to GlyphView.Glyph.HOME),
            TAB_FIN to ("Finance" to GlyphView.Glyph.MONEY),
            TAB_GAMES to ("Games" to GlyphView.Glyph.GAME),
            TAB_MEDIA to ("Media" to GlyphView.Glyph.CASSETTE),
        )
        val SORT_NAMES = listOf("A–Z", "Z–A", "Sering", "Baru")
    }
}
