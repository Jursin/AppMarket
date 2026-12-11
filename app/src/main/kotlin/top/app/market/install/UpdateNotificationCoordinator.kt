package top.app.market.install

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import top.app.market.platform.UpdateCheckSignals

@SuppressLint("MissingPermission")
internal class UpdateNotificationCoordinator(private val context: Context) {
    private val notificationManager = NotificationManagerCompat.from(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var lastNotifiedKey: String? = null

    init {
        scope.launch {
            UpdateCheckSignals.updatesFound.collect { onUpdatesFound(it.count, it.names) }
        }
    }

    private fun onUpdatesFound(count: Int, names: List<String>) {
        if (!notificationManager.areNotificationsEnabled()) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        if (count <= 0) {
            lastNotifiedKey = null
            notificationManager.cancel(InstallNotifications.PENDING_UPDATES_ID)
            return
        }
        if (InstallNotifications.appInForeground()) return
        val key = names.sorted().joinToString("|")
        if (key == lastNotifiedKey) return
        lastNotifiedKey = key
        notificationManager.notify(
            InstallNotifications.PENDING_UPDATES_ID,
            InstallNotifications.pendingUpdates(context, count, names),
        )
    }
}
