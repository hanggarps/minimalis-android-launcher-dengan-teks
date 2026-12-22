package id.huruf.launcher

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.UserHandle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Menghitung notifikasi aktif per aplikasi, untuk ditampilkan di samping nama aplikasi. */
class NotifService : NotificationListenerService() {

    override fun onListenerConnected() { instance = this; recount() }
    override fun onListenerDisconnected() { instance = null; counts = emptyMap(); notifyChange() }
    override fun onNotificationPosted(sbn: StatusBarNotification?) = recount()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = recount()

    private fun recount() {
        val list = try { activeNotifications ?: emptyArray() } catch (_: Exception) { emptyArray() }
        val map = HashMap<Pair<String, UserHandle>, Int>()
        for (s in list) {
            val n = s.notification
            if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) continue
            if (s.isOngoing) continue
            val k = s.packageName to s.user
            map[k] = (map[k] ?: 0) + 1
        }
        counts = map
        notifyChange()
    }

    companion object {
        @Volatile private var instance: NotifService? = null
        @Volatile var counts: Map<Pair<String, UserHandle>, Int> = emptyMap()
            private set
        /** Dipanggil (di thread utama) setiap kali jumlah berubah. */
        var onChange: (() -> Unit)? = null

        private fun notifyChange() { onChange?.invoke() }

        fun count(app: AppItem): Int = counts[app.pkg to app.user] ?: 0

        fun hasAccess(ctx: Context): Boolean {
            val flat = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: return false
            val me = ComponentName(ctx, NotifService::class.java)
            return flat.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
