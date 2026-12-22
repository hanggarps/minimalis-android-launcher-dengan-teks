package id.huruf.launcher

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.UserHandle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Membaca notifikasi aktif: jumlah per aplikasi (untuk angka/titik) dan isi notifikasi
 * terbaru (untuk pratinjau pesan di bawah nama aplikasi). Tidak ada yang disimpan ke
 * penyimpanan atau dikirim ke mana pun; semuanya hanya di memori selama notifikasi ada.
 */
class NotifService : NotificationListenerService() {

    /** Isi notifikasi terbaru sebuah aplikasi. */
    class Preview(
        val text: String,
        val key: String,
        val intent: PendingIntent?,
        val autoCancel: Boolean,
    )

    /** Panggilan yang sedang berlangsung (dari notifikasi panggilan aplikasi telepon/WhatsApp). */
    class Call(
        val name: String,
        /** Waktu mulai (ms) kalau aplikasinya menampilkan durasi, selain itu 0. */
        val since: Long,
        val intent: PendingIntent?,
        val key: String,
    )

    override fun onListenerConnected() { instance = this; recount() }
    override fun onListenerDisconnected() {
        instance = null; counts = emptyMap(); previews = emptyMap(); call = null; notifyChange()
    }
    override fun onNotificationPosted(sbn: StatusBarNotification?) = recount()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = recount()

    private fun recount() {
        val list = try { activeNotifications ?: emptyArray() } catch (_: Exception) { emptyArray() }
        val map = HashMap<Pair<String, UserHandle>, Int>()
        val lines = HashMap<Pair<String, UserHandle>, ArrayList<Pair<Long, Preview>>>()
        var foundCall: Call? = null
        for (s in list) {
            val n = s.notification
            if (n.category == Notification.CATEGORY_CALL && (s.isOngoing || n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0)) {
                val ex = n.extras
                val name = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val since = if (ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)) n.`when` else 0L
                if (foundCall == null || since > 0) foundCall = Call(name, since, n.contentIntent, s.key)
            }
            if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) continue
            if (s.isOngoing) continue
            val k = s.packageName to s.user
            map[k] = (map[k] ?: 0) + 1
            lines.getOrPut(k) { ArrayList() }.addAll(linesOf(s))
        }
        counts = map
        call = foundCall
        // dua pesan terbaru per aplikasi, tanpa duplikat
        previews = lines.mapValues { (_, l) ->
            l.sortedByDescending { it.first }.map { it.second }.filter { it.text.isNotBlank() }
                .distinctBy { it.text }.take(2)
        }.filterValues { it.isNotEmpty() }
        notifyChange()
    }

    /**
     * Baris-baris pesan dari satu notifikasi. Notifikasi gaya chat (WhatsApp, Telegram, …) berisi beberapa
     * pesan; masing-masing jadi satu baris "Pengirim: isi" dengan waktunya sendiri.
     */
    private fun linesOf(s: StatusBarNotification): List<Pair<Long, Preview>> {
        val n = s.notification
        val auto = n.flags and Notification.FLAG_AUTO_CANCEL != 0
        val msgs = try { n.extras.getParcelableArray(Notification.EXTRA_MESSAGES) } catch (_: Exception) { null }
        if (msgs != null && msgs.isNotEmpty()) {
            val conv = n.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            val out = ArrayList<Pair<Long, Preview>>()
            for (m in msgs) {
                val b = m as? android.os.Bundle ?: continue
                val text = b.getCharSequence("text")?.toString()?.trim().orEmpty()
                if (text.isEmpty()) continue
                val sender = b.getCharSequence("sender")?.toString()
                    ?: (if (android.os.Build.VERSION.SDK_INT >= 28)
                        (b.getParcelable<android.app.Person>("sender_person"))?.name?.toString() else null)
                    ?: n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                val who = listOfNotNull(sender, conv?.takeIf { it != sender && sender != null }).joinToString(" @ ")
                val line = (if (who.isNotEmpty()) "$who: $text" else text).replace('\n', ' ')
                out.add(b.getLong("time", s.postTime) to Preview(line, s.key, n.contentIntent, auto))
            }
            if (out.isNotEmpty()) return out
        }
        return listOf(s.postTime to preview(s))
    }

    private fun preview(s: StatusBarNotification): Preview {
        val ex = s.notification.extras
        val title = (ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?: ex.getCharSequence(Notification.EXTRA_TITLE))?.toString()?.trim().orEmpty()
        val body = (ex.getCharSequence(Notification.EXTRA_TEXT)
            ?: ex.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString()?.trim().orEmpty()
        val text = when {
            title.isNotEmpty() && body.isNotEmpty() -> "$title: $body"
            else -> title + body
        }.replace('\n', ' ')
        val auto = s.notification.flags and Notification.FLAG_AUTO_CANCEL != 0
        return Preview(text, s.key, s.notification.contentIntent, auto)
    }

    companion object {
        @Volatile private var instance: NotifService? = null
        @Volatile var counts: Map<Pair<String, UserHandle>, Int> = emptyMap()
            private set
        @Volatile var previews: Map<Pair<String, UserHandle>, List<Preview>> = emptyMap()
            private set
        @Volatile var call: Call? = null
            private set
        /** Dipanggil (di thread utama) setiap kali notifikasi berubah. */
        var onChange: (() -> Unit)? = null

        private fun notifyChange() { onChange?.invoke() }

        fun count(app: AppItem): Int = counts[app.pkg to app.user] ?: 0
        /** Sampai dua pesan terbaru aplikasi ini, yang paling baru dulu. */
        fun previews(app: AppItem): List<Preview> = previews[app.pkg to app.user] ?: emptyList()

        /** Buka notifikasi seperti mengetuknya di panel. false = tidak bisa (pakai buka aplikasi). */
        fun open(ctx: Context, p: Preview): Boolean {
            val pi = p.intent ?: return false
            return try {
                if (Build.VERSION.SDK_INT >= 34) {
                    val o = ActivityOptions.makeBasic()
                    o.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    pi.send(ctx, 0, null, null, null, null, o.toBundle())
                } else {
                    pi.send()
                }
                if (p.autoCancel) try { instance?.cancelNotification(p.key) } catch (_: Exception) { }
                true
            } catch (_: Exception) { false }
        }

        /** Buka layar panggilan yang sedang berlangsung. */
        fun openCall(ctx: Context, c: Call): Boolean =
            open(ctx, Preview(c.name, c.key, c.intent, false))

        fun hasAccess(ctx: Context): Boolean {
            val flat = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: return false
            val me = ComponentName(ctx, NotifService::class.java)
            return flat.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
