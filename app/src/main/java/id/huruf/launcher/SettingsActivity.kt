package id.huruf.launcher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

/** Halaman pengaturan, juga hanya teks. Dibuka dengan tekan lama di beranda. */
class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var box: LinearLayout
    private val ui = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var dark = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onDestroy() {
        io.shutdown()
        super.onDestroy()
    }

    private fun onOff(b: Boolean) = if (b) "aktif" else "mati"

    private fun render() {
        dark = Look.isDark(this, prefs)
        Look.applyBars(this, prefs)
        box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(box)
        }
        Look.padForInsets(scroll, Look.dp(this, 28), Look.dp(this, 24))
        setContentView(scroll)

        title("pengaturan")

        section("umum")
        row("Jadikan launcher utama", if (isDefaultHome()) "sudah" else "ketuk untuk memilih Huruf") {
            tryStart(Intent(Settings.ACTION_HOME_SETTINGS))
        }
        row("Jumlah aplikasi di beranda", "${prefs.homeCount.coerceAtMost(MainActivity.MAX_HOME)}") {
            choose("Jumlah aplikasi", (0..MainActivity.MAX_HOME).map { "$it" }, prefs.homeCount.coerceAtMost(MainActivity.MAX_HOME)) { prefs.homeCount = it }
        }
        row("Aplikasi di bar bawah", if (prefs.dockCount == 0) "mati" else "${prefs.dockCount}") {
            choose("Aplikasi di bar bawah", (0..6).map { if (it == 0) "Mati" else "$it" }, prefs.dockCount) { prefs.dockCount = it }
        }
        row("Tampilan bar bawah", if (prefs.dockText) "teks" else "ikon garis") {
            prefs.dockText = !prefs.dockText; render()
        }
        row("Aplikasi tersembunyi", "${prefs.hidden.size} aplikasi") { hiddenApps() }

        section("tampilan")
        row("Warna latar", Look.colorName(prefs.bgColor)) { pickBackground() }
        row("Tema", if (prefs.bgColor != null) "${Look.themeNames[prefs.theme]} (dipakai jika warna latar = ikuti tema)" else Look.themeNames[prefs.theme]) {
            choose("Tema", Look.themeNames, prefs.theme) { prefs.theme = it }
        }
        row("Huruf", Look.fontNames[prefs.font]) {
            choose("Huruf", Look.fontNames, prefs.font) { prefs.font = it }
        }
        row("Ukuran teks", Look.sizeNames[prefs.textSize]) {
            choose("Ukuran teks", Look.sizeNames, prefs.textSize) { prefs.textSize = it }
        }
        row("Posisi teks", Look.alignNames[prefs.align]) {
            choose("Posisi teks", Look.alignNames, prefs.align) { prefs.align = it }
        }
        val tops = listOf("Kalender (jam kecil di pojok)", "Jam besar")
        row("Bagian atas", tops[prefs.topStyle.coerceIn(0, 1)]) {
            choose("Bagian atas", tops, prefs.topStyle) { prefs.topStyle = it }
        }
        if (prefs.topStyle == 0) {
            toggle("Bar baterai", prefs.batteryBar) { prefs.batteryBar = it }
            if (prefs.batteryBar) {
                val shapes = listOf("● Bulat", "■ Kotak", "♥ Hati")
                row("Bentuk bar baterai", shapes[prefs.batteryShape.coerceIn(0, 2)]) {
                    choose("Bentuk bar baterai", shapes, prefs.batteryShape) { prefs.batteryShape = it }
                }
            }
        } else {
            toggle("Jam", prefs.showClock) { prefs.showClock = it }
            toggle("Tanggal", prefs.showDate) { prefs.showDate = it }
            toggle("Baterai", prefs.showBattery) { prefs.showBattery = it }
        }
        toggle("Status bar", prefs.showStatusBar) { prefs.showStatusBar = it }
        val catNames = listOf("Mati", "Diam di bawah", "Jalan-jalan")
        row("Kucing dot matrix", catNames[prefs.catMode.coerceIn(0, 2)]) {
            choose("Kucing dot matrix", catNames, prefs.catMode) { prefs.catMode = it }
        }
        toggle("Burung pipit (dua, terbang dan hinggap)", prefs.birds) { prefs.birds = it }
        fun notifState(on: Boolean) = when {
            !on -> "mati"
            NotifService.hasAccess(this) -> "aktif"
            else -> "aktif, tapi akses notifikasi belum diberikan"
        }
        row("Jumlah notifikasi di kiri nama aplikasi", notifState(prefs.notifCount)) {
            prefs.notifCount = !prefs.notifCount
            if (prefs.notifCount) askNotifAccess()
            render()
        }
        row("Pesan notifikasi singkat di samping nama aplikasi", notifState(prefs.notifPreview)) {
            prefs.notifPreview = !prefs.notifPreview
            if (prefs.notifPreview) askNotifAccess()
            render()
        }

        section("sedang berlangsung")
        row("Musik & panggilan di beranda", if (prefs.nowPlaying) "aktif" else "mati") {
            prefs.nowPlaying = !prefs.nowPlaying
            if (prefs.nowPlaying) askNotifAccess()
            render()
        }

        section("tab")
        toggle("Tab Games (daftar game)", prefs.tabGames) { prefs.tabGames = it }
        toggle("Tab Media (pemutar musik retro)", prefs.tabMedia) { prefs.tabMedia = it; if (it) askNotifAccess() }
        for ((t, name) in listOf(1 to "Finance", 2 to "Games", 3 to "Media")) {
            if (t == 1 && prefs.financeUrl == null || t == 2 && !prefs.tabGames || t == 3 && !prefs.tabMedia) continue
            val n = prefs.dockCountFor(t)
            row("Ikon bar bawah di tab $name", if (n == 0) "tidak ada" else "$n") {
                choose("Ikon bar bawah di tab $name", (0..6).map { if (it == 0) "Tidak ada" else "$it" }, n) { prefs.setDockCountFor(t, it) }
            }
        }

        section("finance")
        row("Tautan Apps Script", if (prefs.financeUrl != null) "terpasang (ketuk untuk ganti)" else "mati (ketuk untuk mengisi)") { financeUrl() }
        if (prefs.financeUrl != null) {
            row("Warna tab Finance", if (prefs.financeColor) "berwarna" else "mono dot matrix") {
                prefs.financeColor = !prefs.financeColor; render()
            }
        }

        section("cuaca")
        row("Kota", prefs.weatherCity ?: "mati (ketuk untuk mengisi)") { weatherCity() }
        if (prefs.weatherCity != null) {
            row("Satuan", if (prefs.fahrenheit) "°F" else "°C") {
                prefs.fahrenheit = !prefs.fahrenheit
                prefs.weatherTime = 0
                render()
            }
        }

        section("laci aplikasi")
        toggle("Buka otomatis jika hasil tinggal satu", prefs.autoLaunch) { prefs.autoLaunch = it }
        toggle("Keyboard langsung muncul", prefs.autoKeyboard) { prefs.autoKeyboard = it }
        val sorts = listOf("A–Z", "Z–A", "Paling sering dibuka", "Baru dipasang")
        row("Urutan aplikasi", sorts[prefs.drawerSort.coerceIn(0, 3)]) {
            choose("Urutan aplikasi", sorts, prefs.drawerSort) { prefs.drawerSort = it }
        }
        toggle("Strip huruf A–Z di kanan", prefs.drawerIndex) { prefs.drawerIndex = it }
        toggle("Nomor urut aplikasi", prefs.drawerNumbers) { prefs.drawerNumbers = it }

        section("gestur")
        row("Geser ke atas", "laci aplikasi") {}
        row("Geser ke bawah", if (prefs.swipeDownSearch) "laci aplikasi" else "notifikasi") {
            prefs.swipeDownSearch = !prefs.swipeDownSearch; render()
        }
        row("Geser ke kiri", slotName("swipeLeft")) { pickApp("swipeLeft") }
        row("Geser ke kanan", slotName("swipeRight")) { pickApp("swipeRight") }
        row(
            "Ketuk dua kali untuk kunci layar",
            when {
                !prefs.doubleTapLock -> "mati"
                LockService.active -> "aktif"
                else -> "aktif, tapi izin aksesibilitas belum diberikan"
            },
        ) {
            prefs.doubleTapLock = !prefs.doubleTapLock
            if (prefs.doubleTapLock && !LockService.active) {
                Look.dialog(this, prefs)
                    .setTitle("Izin kunci layar")
                    .setMessage(
                        "Untuk mengunci layar, nyalakan \"Huruf: kunci layar\" di menu Aksesibilitas. " +
                            "Layanan ini hanya mengunci layar dan tidak membaca isi layar.\n\n" +
                            "Kalau tombolnya abu-abu (Android 13+): buka Info aplikasi Huruf, " +
                            "ketuk ⋮ lalu \"Izinkan setelan terbatas\".",
                    )
                    .setPositiveButton("Buka Aksesibilitas") { _, _ -> tryStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                    .setNegativeButton("Nanti", null)
                    .show()
            }
            render()
        }
        row("Tekan lama di beranda", "pengaturan ini") {}

        section("tentang")
        row("Huruf 1.22", "launcher minimalis, hanya teks") {}
    }

    // ---------- Komponen ----------

    private fun text(sp: Float, color: Int) = TextView(this).apply {
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * Look.scale(prefs))
        typeface = Look.typeface(prefs)
    }

    private fun title(s: String) {
        box.addView(text(34f, Look.fg(dark)).apply {
            text = s
            setPadding(0, Look.dp(this@SettingsActivity, 24), 0, Look.dp(this@SettingsActivity, 8))
        })
    }

    private fun askNotifAccess() {
        if (NotifService.hasAccess(this)) return
        Look.dialog(this, prefs)
            .setTitle("Akses notifikasi")
            .setMessage(
                "Supaya bisa menampilkan jumlah dan pesan notifikasi, izinkan Huruf di menu Akses notifikasi. " +
                    "Isi notifikasi hanya ditampilkan di layar ini, tidak disimpan atau dikirim ke mana pun.",
            )
            .setPositiveButton("Buka pengaturan") { _, _ ->
                tryStart(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            }
            .setNegativeButton("Nanti", null)
            .show()
    }

    private fun section(s: String) {
        box.addView(text(13f, Look.dim(dark)).apply {
            text = s.uppercase()
            letterSpacing = 0.12f
            setPadding(0, Look.dp(this@SettingsActivity, 28), 0, Look.dp(this@SettingsActivity, 4))
        })
    }

    private fun row(label: String, value: String, onClick: () -> Unit) {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val v = Look.dp(this@SettingsActivity, 10)
            setPadding(0, v, 0, v)
            setOnClickListener { onClick() }
        }
        r.addView(text(18f, Look.fg(dark)).apply { text = label })
        r.addView(text(14f, Look.dim(dark)).apply { text = value })
        box.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun toggle(label: String, value: Boolean, set: (Boolean) -> Unit) =
        row(label, onOff(value)) { set(!value); render() }

    private fun choose(title: String, items: List<String>, current: Int, set: (Int) -> Unit) {
        Look.dialog(this, prefs).setTitle(title)
            .setSingleChoiceItems(items.toTypedArray(), current) { d, w -> set(w); d.dismiss(); render() }
            .show()
    }

    // ---------- Warna latar ----------

    private fun swatch(name: String, color: Int?): CharSequence {
        val sb = android.text.SpannableStringBuilder()
        if (color != null) {
            sb.append("\u2B24")
            sb.setSpan(android.text.style.ForegroundColorSpan(color or 0xFF000000.toInt()), 0, 1, 0)
            sb.setSpan(android.text.style.RelativeSizeSpan(1.4f), 0, 1, 0)
            sb.append("   ")
        }
        sb.append(name)
        return sb
    }

    private fun pickBackground() {
        val items = ArrayList<CharSequence>()
        items.add(swatch("Ikuti tema (terang/gelap)", null))
        for ((n, c) in Look.palette) items.add(swatch(n, c))
        items.add(swatch("Kustom…", prefs.bgColor ?: 0xFF3A6EA5.toInt()))
        val cur = prefs.bgColor
        val checked = when {
            cur == null -> 0
            else -> Look.palette.indexOfFirst { it.second == cur }.let { if (it >= 0) it + 1 else items.size - 1 }
        }
        Look.dialog(this, prefs).setTitle("Warna latar")
            .setSingleChoiceItems(items.toTypedArray(), checked) { d, w ->
                d.dismiss()
                when (w) {
                    0 -> { prefs.bgColor = null; render() }
                    items.size - 1 -> customColor()
                    else -> { prefs.bgColor = Look.palette[w - 1].second; render() }
                }
            }.show()
    }

    /** Pemilih warna sendiri: rona, kepekatan, kecerahan, atau kode hex. */
    private fun customColor() {
        val start = prefs.bgColor ?: 0xFF1C2A3A.toInt()
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(start, hsv)
        val pad = Look.dp(this, 20)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad / 2, pad, 0) }
        val preview = TextView(this).apply {
            gravity = android.view.Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Look.typeface(prefs)
            text = "Aa  13:42"
        }
        box.addView(preview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Look.dp(this, 90)))
        val hex = EditText(this).apply {
            setSingleLine()
            hint = "#1C2A3A"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        }
        var updating = false
        fun color() = android.graphics.Color.HSVToColor(hsv)
        fun refresh(fromHex: Boolean = false) {
            val c = color()
            val dark = Look.luminance(c) < 0.18
            preview.setBackgroundColor(c)
            preview.setTextColor(Look.mix(if (dark) 0xFFEDEDED.toInt() else 0xFF141414.toInt(), c, 0.08f))
            if (!fromHex) { updating = true; hex.setText(String.format("#%06X", c and 0xFFFFFF)); updating = false }
        }
        val bars = ArrayList<android.widget.SeekBar>()
        listOf("Rona" to 360, "Kepekatan" to 100, "Kecerahan" to 100).forEachIndexed { i, (label, max) ->
            box.addView(TextView(this).apply {
                text = label
                setPadding(0, Look.dp(this@SettingsActivity, 10), 0, 0)
            })
            val sb = android.widget.SeekBar(this).apply {
                this.max = max
                progress = if (i == 0) hsv[0].toInt() else (hsv[i] * 100).toInt()
                setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(b: android.widget.SeekBar?, v: Int, user: Boolean) {
                        if (!user) return
                        hsv[i] = if (i == 0) v.toFloat() else v / 100f
                        refresh()
                    }
                    override fun onStartTrackingTouch(b: android.widget.SeekBar?) {}
                    override fun onStopTrackingTouch(b: android.widget.SeekBar?) {}
                })
            }
            bars.add(sb)
            box.addView(sb)
        }
        box.addView(hex)
        hex.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(e: android.text.Editable?) {
                if (updating) return
                val t = e.toString().trim().removePrefix("#")
                if (t.length != 6) return
                val c = t.toLongOrNull(16)?.toInt() ?: return
                android.graphics.Color.colorToHSV(c or 0xFF000000.toInt(), hsv)
                bars[0].progress = hsv[0].toInt(); bars[1].progress = (hsv[1] * 100).toInt(); bars[2].progress = (hsv[2] * 100).toInt()
                refresh(fromHex = true)
            }
        })
        refresh()
        Look.dialog(this, prefs).setTitle("Warna kustom").setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Pakai") { _, _ -> prefs.bgColor = color() or 0xFF000000.toInt(); render() }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ---------- Aksi ----------

    private fun slotName(slot: String): String {
        val key = prefs.slot(slot) ?: return "tidak ada"
        val app = Apps.load(this).find { it.key == key } ?: return "tidak ada"
        return Apps.label(prefs, app)
    }

    private fun pickApp(slot: String) {
        val apps = Apps.load(this)
        val names = listOf("— tidak ada —") + apps.map { Apps.label(prefs, it) }
        Look.dialog(this, prefs).setTitle("Pilih aplikasi")
            .setItems(names.toTypedArray()) { _, w ->
                prefs.setSlot(slot, if (w == 0) null else apps[w - 1].key)
                render()
            }.show()
    }

    private fun hiddenApps() {
        val hidden = prefs.hidden
        val apps = Apps.load(this).filter { it.key in hidden }
        if (apps.isEmpty()) { toast("Tidak ada aplikasi tersembunyi"); return }
        val names = apps.map { Apps.label(prefs, it) }.toTypedArray()
        Look.dialog(this, prefs).setTitle("Aplikasi tersembunyi")
            .setItems(names) { _, w ->
                val app = apps[w]
                Look.dialog(this, prefs).setTitle(names[w])
                    .setItems(arrayOf("Buka", "Tampilkan lagi")) { _, a ->
                        if (a == 0) Apps.launch(this, app)
                        else { prefs.hidden = prefs.hidden - app.key; render() }
                    }.show()
            }.show()
    }

    private fun financeUrl() {
        val input = EditText(this).apply {
            hint = "https://script.google.com/macros/s/…/exec?k=…"
            setText(prefs.financeUrl ?: "")
            setSingleLine()
        }
        val frame = FrameLayout(this).apply {
            val p = Look.dp(this@SettingsActivity, 20)
            setPadding(p, p / 2, p, 0)
            addView(input)
        }
        Look.dialog(this, prefs).setTitle("Tautan Apps Script Finance").setView(frame)
            .setMessage("Tempel URL aplikasi web dari Apps Script beserta ?k=kunci. Kosongkan untuk mematikan tab Finance.")
            .setPositiveButton("Simpan") { _, _ ->
                val u = input.text.toString().trim()
                when {
                    u.isEmpty() -> { prefs.financeUrl = null; Finance.clear(this); toast("Tab Finance dimatikan") }
                    !u.startsWith("https://script.google.com/") -> toast("Tautan harus diawali https://script.google.com/")
                    !u.contains("k=") -> toast("Tautan belum memuat ?k=kunci")
                    else -> {
                        prefs.financeUrl = u; Finance.clear(this)
                        toast("Mencoba tautan…")
                        io.execute {
                            val err = Finance.fetch(applicationContext, u)
                            ui.post { toast(err ?: "Tersambung. Geser kiri atau ketuk \"finance\" di beranda."); render() }
                        }
                    }
                }
                render()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun weatherCity() {
        val input = EditText(this).apply {
            hint = "mis. Jakarta"
            setText(prefs.weatherCity ?: "")
            setSingleLine()
        }
        val frame = FrameLayout(this).apply {
            val p = Look.dp(this@SettingsActivity, 20)
            setPadding(p, p / 2, p, 0)
            addView(input)
        }
        Look.dialog(this, prefs).setTitle("Kota untuk cuaca").setView(frame)
            .setPositiveButton("Simpan") { _, _ ->
                val q = input.text.toString().trim()
                if (q.isEmpty()) { clearWeather(); return@setPositiveButton }
                toast("Mencari $q…")
                io.execute {
                    val place = try { Weather.geocode(q) } catch (_: Exception) { null }
                    ui.post {
                        if (place == null) toast("Kota tidak ditemukan atau tidak ada internet")
                        else {
                            prefs.weatherCity = place.name
                            prefs.weatherLat = place.lat.toFloat()
                            prefs.weatherLon = place.lon.toFloat()
                            prefs.weatherText = null
                            prefs.weatherTime = 0
                            toast("Cuaca: ${place.name}")
                            render()
                        }
                    }
                }
            }
            .setNeutralButton("Matikan") { _, _ -> clearWeather() }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun clearWeather() {
        prefs.weatherCity = null
        prefs.weatherText = null
        prefs.weatherTime = 0
        render()
    }

    private fun isDefaultHome(): Boolean {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packageManager.resolveActivity(i, 0)?.activityInfo?.packageName == packageName
    }

    private fun tryStart(i: Intent) {
        try { startActivity(i) } catch (_: Exception) { toast("Tidak bisa membuka pengaturan ini") }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
