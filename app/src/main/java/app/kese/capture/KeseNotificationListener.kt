package app.kese.capture

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.kese.KeseApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android tüm bildirimleri buraya iletir. Banka/SMS dışındakiler ayrıştırıcıda hemen atılır,
 * hiçbir yere yazılmaz. Bkz. PRIVACY.md
 */
class KeseNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (sbn.isOngoing) return

        val extras = n.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: return

        val capture = (application as KeseApplication).capture
        scope.launch { runCatching { capture.handle(sbn.packageName, title, text, sbn.postTime) } }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
