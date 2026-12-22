package id.huruf.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/** Layanan aksesibilitas yang hanya dipakai untuk mengunci layar (ketuk dua kali). */
class LockService : AccessibilityService() {
    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    companion object {
        @Volatile private var instance: LockService? = null
        val active get() = instance != null
        fun lock(): Boolean =
            Build.VERSION.SDK_INT >= 28 &&
                instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true
    }
}
