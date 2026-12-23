package id.huruf.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.EditText
import android.widget.Toast
import java.text.Normalizer

/** Satu aplikasi yang bisa dibuka dari launcher. */
data class AppItem(
    val label: String,
    val pkg: String,
    val cls: String,
    val user: UserHandle,
    val serial: Long,
    val isWork: Boolean,
    /** Waktu pertama dipasang (ms), untuk urutan "baru dipasang". */
    val installed: Long = 0L,
    /** Aplikasi ini ditandai sebagai game oleh pembuatnya (kategori Game). */
    val game: Boolean = false,
) {
    val key: String get() = "$pkg/$cls/$serial"
}

/** Semua pengaturan, disimpan di SharedPreferences. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("huruf", Context.MODE_PRIVATE)

    private fun int(k: String, d: Int) = sp.getInt(k, d)
    private fun bool(k: String, d: Boolean) = sp.getBoolean(k, d)
    fun str(k: String): String? = sp.getString(k, null)
    fun put(k: String, v: Any?) {
        val e = sp.edit()
        when (v) {
            null -> e.remove(k)
            is Int -> e.putInt(k, v)
            is Long -> e.putLong(k, v)
            is Boolean -> e.putBoolean(k, v)
            is Float -> e.putFloat(k, v)
            is String -> e.putString(k, v)
            is Set<*> -> e.putStringSet(k, v.map { it.toString() }.toSet())
        }
        e.apply()
    }

    var homeCount get() = int("homeCount", 4); set(v) = put("homeCount", v)
    /** 0 kiri, 1 tengah, 2 kanan */
    var align get() = int("align", 0); set(v) = put("align", v)
    /** 0 kecil, 1 sedang, 2 besar, 3 sangat besar */
    var textSize get() = int("textSize", 1); set(v) = put("textSize", v)
    var font get() = int("font", 0); set(v) = put("font", v)
    /** 0 ikuti sistem, 1 gelap, 2 terang */
    var theme get() = int("theme", 1); set(v) = put("theme", v)
    /** Warna latar kustom (null = ikuti tema). */
    var bgColor: Int?
        get() = if (sp.contains("bgColor")) sp.getInt("bgColor", 0) else null
        set(v) = put("bgColor", v)
    /** Bagian atas: 0 kalender (jam kecil + kalender bulan), 1 jam besar */
    var topStyle get() = int("topStyle", 0); set(v) = put("topStyle", v)
    var batteryBar get() = bool("batteryBar", true); set(v) = put("batteryBar", v)
    /** Bentuk titik bar baterai: 0 bulat, 1 kotak, 2 hati */
    var batteryShape get() = int("batteryShape", 0); set(v) = put("batteryShape", v)
    var showClock get() = bool("showClock", true); set(v) = put("showClock", v)
    var showDate get() = bool("showDate", true); set(v) = put("showDate", v)
    var showBattery get() = bool("showBattery", false); set(v) = put("showBattery", v)
    var showStatusBar get() = bool("showStatusBar", false); set(v) = put("showStatusBar", v)
    var autoLaunch get() = bool("autoLaunch", true); set(v) = put("autoLaunch", v)
    var autoKeyboard get() = bool("autoKeyboard", true); set(v) = put("autoKeyboard", v)
    var doubleTapLock get() = bool("doubleTapLock", false); set(v) = put("doubleTapLock", v)
    var fahrenheit get() = bool("fahrenheit", false); set(v) = put("fahrenheit", v)
    /** 0 mati, 1 diam di bawah, 2 jalan-jalan */
    var catMode get() = int("catMode", if (bool("showCat", true)) 2 else 0); set(v) = put("catMode", v)
    /** Jumlah aplikasi di bar bawah (0 = tidak ada bar). */
    var dockCount get() = int("dockCount", 6); set(v) = put("dockCount", v)
    /** Bar bawah berupa teks (true) atau ikon garis (false, bawaan). */
    var dockText get() = bool("dockText", false); set(v) = put("dockText", v)
    fun dockGlyph(i: Int): String? = str("dockGlyph_$i")
    fun setDockGlyph(i: Int, v: String?) = put("dockGlyph_$i", v)
    fun dockLabel(i: Int): String? = str("dockLabel_$i")
    /** Teks di ikon kotak untuk slot bar bawah ke-[i] (null = dari nama aplikasi). */
    fun dockBadge(i: Int): String? = str("dockBadge_$i")
    fun setDockBadge(i: Int, v: String?) = put("dockBadge_$i", v?.trim()?.uppercase()?.take(4)?.ifEmpty { null })
    /** Jumlah ikon bar bawah per tab (tab 0 = Home memakai [dockCount]). */
    fun dockCountFor(tab: Int): Int = if (tab == 0) dockCount else int("dockCount_$tab", dockCount)
    fun setDockCountFor(tab: Int, n: Int) { if (tab == 0) dockCount = n else put("dockCount_$tab", n) }
    fun setDockLabel(i: Int, v: String?) = put("dockLabel_$i", v?.trim()?.ifEmpty { null })
    var notifCount get() = bool("notifCount", false); set(v) = put("notifCount", v)
    var swipeDownSearch get() = bool("swipeDownSearch", false); set(v) = put("swipeDownSearch", v)
    /** Isi notifikasi terbaru ditampilkan kecil di bawah nama aplikasi di beranda. */
    var notifPreview get() = bool("notifPreview", false); set(v) = put("notifPreview", v)
    /** Urutan laci: 0 A–Z, 1 Z–A, 2 paling sering dibuka, 3 baru dipasang. */
    var drawerSort get() = int("drawerSort", 0); set(v) = put("drawerSort", v)
    /** Strip huruf A–Z di kanan laci. */
    var drawerIndex get() = bool("drawerIndex", true); set(v) = put("drawerIndex", v)
    /** Baris musik / panggilan yang sedang berlangsung di beranda. */
    var nowPlaying get() = bool("nowPlaying", true); set(v) = put("nowPlaying", v)
    /** Dua burung pipit dot matrix yang terbang dan hinggap. */
    var birds get() = bool("birds", false); set(v) = put("birds", v)
    /** Tautan Apps Script untuk tab Finance (null = tab Finance mati). */
    var financeUrl get() = str("financeUrl"); set(v) = put("financeUrl", v)
    /** Tab Finance berwarna seperti dashboard asli (false = mono dot matrix). */
    var financeColor get() = bool("financeColor", false); set(v) = put("financeColor", v)
    /** Tab Games (daftar game) dan tab Media (pemutar musik retro). */
    var tabGames get() = bool("tabGames", true); set(v) = put("tabGames", v)
    var tabMedia get() = bool("tabMedia", true); set(v) = put("tabMedia", v)
    /** Game yang ditambah/dihapus manual dari tab Games (kunci aplikasi). */
    var gamesAdded: Set<String> get() = sp.getStringSet("gamesAdded", emptySet())!!.toSet(); set(v) = put("gamesAdded", v)
    var gamesRemoved: Set<String> get() = sp.getStringSet("gamesRemoved", emptySet())!!.toSet(); set(v) = put("gamesRemoved", v)
    /** Nomor urut di laci aplikasi. */
    var drawerNumbers get() = bool("drawerNumbers", true); set(v) = put("drawerNumbers", v)

    var weatherCity get() = str("weatherCity"); set(v) = put("weatherCity", v)
    var weatherLat get() = sp.getFloat("weatherLat", 0f); set(v) = put("weatherLat", v)
    var weatherLon get() = sp.getFloat("weatherLon", 0f); set(v) = put("weatherLon", v)
    var weatherText get() = str("weatherText"); set(v) = put("weatherText", v)
    var weatherTime get() = sp.getLong("weatherTime", 0L); set(v) = put("weatherTime", v)

    fun slot(name: String): String? = str("slot_$name")
    fun setSlot(name: String, key: String?) = put("slot_$name", key)

    var hidden: Set<String>
        get() = sp.getStringSet("hidden", emptySet())!!.toSet()
        set(v) = put("hidden", v)

    fun rename(key: String): String? = str("name_$key")
    fun setRename(key: String, name: String?) = put("name_$key", name?.trim()?.ifEmpty { null })
}

object Apps {
    fun load(ctx: Context): List<AppItem> {
        val la = ctx.getSystemService(LauncherApps::class.java)
        val um = ctx.getSystemService(UserManager::class.java)
        val me = Process.myUserHandle()
        val out = ArrayList<AppItem>()
        for (user in um.userProfiles) {
            val serial = um.getSerialNumberForUser(user)
            val list = try { la.getActivityList(null, user) } catch (e: Exception) { emptyList() }
            for (a in list) {
                val ci = a.componentName
                if (ci.packageName == ctx.packageName) continue
                out.add(AppItem(a.label.toString(), ci.packageName, ci.className, user, serial, user != me, a.firstInstallTime,
                    a.applicationInfo.category == android.content.pm.ApplicationInfo.CATEGORY_GAME ||
                        @Suppress("DEPRECATION") (a.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_IS_GAME != 0)))
            }
        }
        return out.sortedWith(compareBy({ norm(it.label) }, { it.isWork }))
    }

    fun launch(ctx: Context, app: AppItem): Boolean = try {
        ctx.getSystemService(LauncherApps::class.java)
            .startMainActivity(ComponentName(app.pkg, app.cls), app.user, null, null)
        bumpUsage(ctx, app)
        true
    } catch (e: Exception) {
        Toast.makeText(ctx, "Tidak bisa membuka ${app.label}", Toast.LENGTH_SHORT).show()
        false
    }

    fun appInfo(ctx: Context, app: AppItem) = try {
        ctx.getSystemService(LauncherApps::class.java)
            .startAppDetailsActivity(ComponentName(app.pkg, app.cls), app.user, null, null)
    } catch (_: Exception) { }

    /** Isi bawaan bar bawah: nama pendek + paket yang dicari (yang pertama terpasang dipakai). */
    val dockDefaults = listOf(
        "Camera" to listOf("com.sec.android.app.camera", "com.google.android.GoogleCamera", "com.android.camera2", "org.codeaurora.snapcam"),
        "Galeri" to listOf("com.sec.android.gallery3d", "com.google.android.apps.photos", "com.android.gallery3d"),
        "Setting" to listOf("com.android.settings"),
        "Claude" to listOf("com.anthropic.claude"),
        "Maps" to listOf("com.google.android.apps.maps"),
        "Firefox" to listOf("org.mozilla.firefox", "org.mozilla.firefox_beta", "org.mozilla.fenix"),
    )

    /** Aplikasi di slot bar bawah ke-[i]. Slot yang belum pernah diatur memakai isi bawaan. */
    fun dockApp(p: Prefs, i: Int, apps: List<AppItem>): AppItem? {
        val key = p.slot("dock_$i")
        if (key != null) return apps.firstOrNull { it.key == key }
        val pkgs = dockDefaults.getOrNull(i)?.second ?: return null
        for (pkg in pkgs) apps.firstOrNull { it.pkg == pkg && !it.isWork }?.let { return it }
        return null
    }

    /** Nama di bar bawah: nama khusus bar, lalu nama bawaan, lalu nama aplikasi. */
    fun dockLabel(p: Prefs, i: Int, app: AppItem): String {
        p.dockLabel(i)?.let { return it }
        if (p.slot("dock_$i") == null) dockDefaults.getOrNull(i)?.let { return it.first }
        return label(p, app)
    }

    fun label(p: Prefs, app: AppItem): String =
        (p.rename(app.key) ?: app.label) + if (app.isWork) " ·kerja" else ""

    /** Nama aplikasi + jumlah notifikasi kecil berwarna redup di sebelah kanannya. */
    /** Nama aplikasi dengan jumlah notifikasi kecil di sebelah kirinya. */
    fun labelWithCount(p: Prefs, app: AppItem, dimColor: Int, nameOverride: String? = null): CharSequence {
        val name = nameOverride ?: label(p, app)
        val n = if (p.notifCount) NotifService.count(app) else 0
        if (n <= 0) return name
        val badge = if (n > 99) "99+" else n.toString()
        val sb = android.text.SpannableStringBuilder(badge)
        sb.setSpan(android.text.style.ForegroundColorSpan(dimColor), 0, sb.length, 0)
        sb.setSpan(android.text.style.RelativeSizeSpan(0.6f), 0, sb.length, 0)
        return sb.append("  ").append(name)
    }

    /** Pesan notifikasi versi singkat: dipotong di batas kata, maksimal [max] huruf. */
    fun brief(text: String, max: Int = 26): String {
        val t = text.replace(Regex("\\s+"), " ").trim()
        if (t.length <= max) return t
        val cut = t.lastIndexOf(' ', max).takeIf { it >= max / 2 } ?: max
        return t.substring(0, cut).trimEnd(' ', ',', '.', ':', '-') + "…"
    }

    // ---- berapa kali tiap aplikasi dibuka (hanya di HP ini), untuk urutan "paling sering" ----
    private fun usage(ctx: Context) = ctx.getSharedPreferences("huruf_usage", Context.MODE_PRIVATE)
    fun bumpUsage(ctx: Context, app: AppItem) {
        val u = usage(ctx); u.edit().putInt(app.key, u.getInt(app.key, 0) + 1).apply()
    }
    fun usageCounts(ctx: Context): Map<String, Int> =
        usage(ctx).all.mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }.toMap()

    /** Huruf indeks untuk sebuah label: A–Z, atau # untuk selain huruf latin. */
    fun indexLetter(label: String): Char {
        val c = norm(label).firstOrNull()?.uppercaseChar() ?: return '#'
        return if (c in 'A'..'Z') c else '#'
    }

    fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .filter { it.isLetterOrDigit() }
}

/** Tampilan: warna, huruf, ukuran, perataan. */
object Look {
    val fontNames = listOf("Sans", "Sans tipis", "Sans ringan", "Sans rapat", "Serif", "Monospace")
    val sizeNames = listOf("Kecil", "Sedang", "Besar", "Sangat besar")
    val alignNames = listOf("Kiri", "Tengah", "Kanan")
    val themeNames = listOf("Ikuti sistem", "Gelap", "Terang")

    /** Palet warna latar siap pakai. Teks otomatis terang/gelap mengikuti latar. */
    val palette = listOf(
        "Hitam" to 0xFF000000.toInt(),
        "Arang" to 0xFF1C1C1E.toInt(),
        "Biru malam" to 0xFF0F1A2B.toInt(),
        "Hijau hutan" to 0xFF14241C.toInt(),
        "Ungu tua" to 0xFF1E1630.toInt(),
        "Merah bata" to 0xFF3A1A16.toInt(),
        "Cokelat kopi" to 0xFF2A211B.toInt(),
        "Putih" to 0xFFF7F7F5.toInt(),
        "Krem" to 0xFFF3EBDD.toInt(),
        "Abu muda" to 0xFFE4E4E1.toInt(),
        "Biru pastel" to 0xFFDCE6F2.toInt(),
        "Hijau sage" to 0xFFDDE5D6.toInt(),
        "Merah muda" to 0xFFF4E1E1.toInt(),
        "Lavender" to 0xFFE6E0F0.toInt(),
    )

    /** Warna latar pilihan pengguna (null = ikuti tema terang/gelap). Dimuat oleh [isDark]. */
    private var customBg: Int? = null

    fun luminance(c: Int): Double {
        fun ch(v: Int): Double { val x = v / 255.0; return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
        return 0.2126 * ch(Color.red(c)) + 0.7152 * ch(Color.green(c)) + 0.0722 * ch(Color.blue(c))
    }

    /** Campur dua warna; t = 0 → a, t = 1 → b. */
    fun mix(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt(),
    )

    fun isDark(ctx: Context, p: Prefs): Boolean {
        customBg = p.bgColor
        customBg?.let { return luminance(it) < 0.18 }
        return when (p.theme) {
            1 -> true
            2 -> false
            else -> (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
    }

    fun bg(dark: Boolean) = customBg ?: if (dark) Color.BLACK else 0xFFF7F7F5.toInt()
    fun fg(dark: Boolean): Int {
        val base = if (dark) 0xFFEDEDED.toInt() else 0xFF141414.toInt()
        // di latar berwarna, teks diberi sedikit rona latar supaya menyatu
        return customBg?.let { mix(base, it, 0.08f) } ?: base
    }
    fun dim(dark: Boolean): Int = customBg?.let { mix(fg(dark), it, 0.5f) }
        ?: if (dark) 0xFF7A7A7A.toInt() else 0xFF8A8A8A.toInt()

    fun colorName(c: Int?): String = when (c) {
        null -> "ikuti tema"
        else -> palette.firstOrNull { it.second == c }?.first ?: String.format("kustom #%06X", c and 0xFFFFFF)
    }

    fun typeface(p: Prefs): Typeface = when (p.font) {
        1 -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
        2 -> Typeface.create("sans-serif-light", Typeface.NORMAL)
        3 -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        4 -> Typeface.SERIF
        5 -> Typeface.MONOSPACE
        else -> Typeface.SANS_SERIF
    }

    fun scale(p: Prefs) = listOf(0.8f, 1f, 1.2f, 1.45f).getOrElse(p.textSize) { 1f }

    fun gravity(p: Prefs) = when (p.align) {
        1 -> Gravity.CENTER_HORIZONTAL
        2 -> Gravity.END
        else -> Gravity.START
    }

    fun dialog(ctx: Context, p: Prefs): AlertDialog.Builder = AlertDialog.Builder(
        ctx,
        if (isDark(ctx, p)) android.R.style.Theme_DeviceDefault_Dialog_Alert
        else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert,
    )

    fun dp(ctx: Context, v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    /** Layar penuh tepi-ke-tepi, status bar bisa disembunyikan, ikon bar mengikuti tema. */
    @Suppress("DEPRECATION")
    fun applyBars(a: Activity, p: Prefs) {
        val dark = isDark(a, p)
        val w = a.window
        w.statusBarColor = Color.TRANSPARENT
        w.navigationBarColor = Color.TRANSPARENT
        w.decorView.setBackgroundColor(bg(dark))
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false)
            val c = w.insetsController ?: return
            c.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (p.showStatusBar) c.show(WindowInsets.Type.statusBars())
            else c.hide(WindowInsets.Type.statusBars())
            val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            c.setSystemBarsAppearance(if (dark) 0 else light, light)
        } else {
            var f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            if (!p.showStatusBar) f = f or View.SYSTEM_UI_FLAG_FULLSCREEN
            if (!dark) f = f or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            w.decorView.systemUiVisibility = f
        }
    }

    /** Padding mengikuti status bar, navigasi, dan keyboard. */
    @Suppress("DEPRECATION")
    fun padForInsets(v: View, extraH: Int, extraV: Int) {
        v.setOnApplyWindowInsetsListener { view, ins ->
            val l: Int; val t: Int; val r: Int; val b: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val i = ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime() or WindowInsets.Type.displayCutout())
                l = i.left; t = i.top; r = i.right; b = i.bottom
            } else {
                l = ins.systemWindowInsetLeft; t = ins.systemWindowInsetTop
                r = ins.systemWindowInsetRight; b = ins.systemWindowInsetBottom
            }
            view.setPadding(l + extraH, t + extraV, r + extraH, b + extraV)
            ins
        }
        v.requestApplyInsets()
    }

    fun styleInput(e: EditText, dark: Boolean) {
        e.setTextColor(fg(dark))
        e.setHintTextColor(dim(dark))
    }
}
