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
        val latest = HashMap<Pair<String, UserHandle>, StatusBarNotification>()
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
            val cur = latest[k]
            if (cur == null || s.postTime > cur.postTime) latest[k] = s
        }
        counts = map
        call = foundCall
        previews = latest.mapValues { (_, s) -> preview(s) }.filterValues { it.text.isNotBlank() }
        notifyChange()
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
        @Volatile var previews: Map<Pair<String, UserHandle>, Preview> = emptyMap()
            private set
        @Volatile var call: Call? = null
            private set
        /** Dipanggil (di thread utama) setiap kali notifikasi berubah. */
        var onChange: (() -> Unit)? = null

        private fun notifyChange() { onChange?.invoke() }

        fun count(app: AppItem): Int = counts[app.pkg to app.user] ?: 0
        fun preview(app: AppItem): Preview? = previews[app.pkg to app.user]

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
