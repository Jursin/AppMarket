package top.app.market.install

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import top.app.market.MainActivity
import top.app.market.R
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.platform.AppStrings

// 通道管理与各形态通知构建；发出与节流由 InstallNotificationCoordinator 负责。
internal object InstallNotifications {
    const val ONGOING_ID = 4101
    const val PROGRESS_CHANNEL_ID = "package_install"
    const val ALERT_CHANNEL_ID = "install_alerts"
    const val UPDATE_ALERT_CHANNEL_ID = "update_alerts"
    const val PENDING_UPDATES_ID = 4102

    // 成功/下载完成态 3 秒后自动隐藏
    private const val AUTO_HIDE_MS = 3_000L

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                PROGRESS_CHANNEL_ID,
                AppStrings.get(R.string.install_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
        )
        manager.createNotificationChannel(
            NotificationChannel(
                ALERT_CHANNEL_ID,
                AppStrings.get(R.string.install_alert_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            )
        )
        manager.createNotificationChannel(
            NotificationChannel(
                UPDATE_ALERT_CHANNEL_ID,
                AppStrings.get(R.string.update_alert_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
        )
    }

    fun alertId(packageName: String): Int = "install_alert:$packageName".hashCode()

    fun appInForeground(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    fun preparing(context: Context): Notification =
        progressBuilder(context)
            .setContentTitle(AppStrings.get(R.string.app_name))
            .setContentText(AppStrings.get(R.string.install_notification_text))
            .setProgress(0, 0, true)
            .build()

    data class OngoingContent(
        val title: String,
        val text: String,
        val percent: Int?,
        val installing: Boolean,
        val iconUrl: String,
        val capsuleStatus: String,
        val packageName: String,
        val paused: Boolean = false,
        val toggleable: Boolean = true,
    ) {
        val shortText: String
            get() = when {
                installing || percent == null -> capsuleStatus
                else -> "$percent%"
            }
    }

    fun ongoingContent(active: List<DownloadState>): OngoingContent {
        val paused = active.all { it.phase == DownloadPhase.PAUSED }
        val downloadingCount = active.count {
            it.phase == DownloadPhase.QUEUED || it.phase == DownloadPhase.DOWNLOADING
        }
        val installingCount = active.count { it.phase == DownloadPhase.INSTALLING }
        val installing = !paused && downloadingCount == 0 && installingCount > 0
        val representative = active.firstOrNull {
            it.phase == DownloadPhase.QUEUED || it.phase == DownloadPhase.DOWNLOADING
        } ?: active.firstOrNull { it.phase == DownloadPhase.INSTALLING } ?: active.first()
        val names = active.map { it.displayName }
        val separator = AppStrings.get(R.string.name_list_separator)
        val content = if (names.size <= MAX_CHAT_NAMES) {
            names.joinToString(separator)
        } else {
            names.take(MAX_CHAT_NAMES).joinToString(separator) + AppStrings.get(R.string.name_list_suffix)
        }
        return OngoingContent(
            title = when {
                paused -> AppStrings.get(R.string.notif_island_paused, active.size)
                installing -> AppStrings.get(R.string.notif_island_installing, installingCount)
                else -> AppStrings.get(R.string.notif_island_downloading, downloadingCount)
            },
            text = content,
            percent = representative.progress?.takeIf { representative.phase != DownloadPhase.INSTALLING },
            installing = installing,
            iconUrl = representative.icon,
            capsuleStatus = shortPhaseLabel(representative.phase),
            packageName = representative.packageName,
            paused = paused,
            toggleable = active.any { it.phase != DownloadPhase.INSTALLING },
        )
    }

    private const val MAX_CHAT_NAMES = 3

    // promoteLiveUpdate=false 时走普通进度条：与超级岛互斥，避免两套胶囊机制并存打架。
    fun ongoing(
        context: Context,
        content: OngoingContent,
        largeIcon: Bitmap? = null,
        promoteLiveUpdate: Boolean = true,
    ): NotificationCompat.Builder {
        val builder = progressBuilder(context)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setContentIntent(downloadsIntent(context))
        largeIcon?.let(builder::setLargeIcon)
        if (content.toggleable) {
            builder.addAction(
                0,
                AppStrings.get(if (content.paused) R.string.resume else R.string.video_pause),
                toggleActionIntent(context),
            )
        }

        if (promoteLiveUpdate && Build.VERSION.SDK_INT >= 36) {
            applyLiveUpdate(builder, content)
        } else {
            when {
                content.installing -> builder.setProgress(0, 0, true)
                content.percent != null -> builder.setProgress(100, content.percent, false)
                else -> builder.setProgress(0, 0, true)
            }
        }
        return builder
    }

    fun awaitingConfirm(
        context: Context,
        displayName: String,
        confirmIntent: Intent?,
        largeIcon: Bitmap? = null,
    ): Notification {
        val contentIntent = if (confirmIntent != null) {
            PendingIntent.getActivity(
                context,
                displayName.hashCode(),
                Intent(confirmIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        } else {
            openAppIntent(context)
        }
        return alertBuilder(context)
            .setContentTitle(displayName)
            .setContentText(AppStrings.get(R.string.notif_awaiting_confirm))
            .setSubText(AppStrings.get(R.string.notif_tap_to_confirm))
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .apply { largeIcon?.let(::setLargeIcon) }
            .build()
    }

    fun pendingUpdates(context: Context, count: Int, names: List<String>): Notification {
        var body = names.joinToString(AppStrings.get(R.string.name_list_separator))
        if (count > names.size) body += AppStrings.get(R.string.name_list_suffix)
        val intent = updatesIntent(context)
        return NotificationCompat.Builder(context, UPDATE_ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(AppStrings.get(R.string.notif_pending_updates_title, count))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setNumber(count)
            .setContentIntent(intent)
            .addAction(0, AppStrings.get(R.string.notif_action_update), intent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    fun installSuccess(context: Context, displayName: String, largeIcon: Bitmap? = null): Notification =
        alertBuilder(context)
            .setContentTitle(displayName)
            .setContentText(AppStrings.get(R.string.notif_install_success))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setTimeoutAfter(AUTO_HIDE_MS)
            .apply { largeIcon?.let(::setLargeIcon) }
            .build()

    fun downloadComplete(context: Context, displayName: String, largeIcon: Bitmap? = null): Notification =
        alertBuilder(context)
            .setContentTitle(displayName)
            .setContentText(AppStrings.get(R.string.notif_download_complete))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setTimeoutAfter(AUTO_HIDE_MS)
            .apply { largeIcon?.let(::setLargeIcon) }
            .build()

    fun installFailed(context: Context, displayName: String, message: String, largeIcon: Bitmap? = null): Notification =
        alertBuilder(context)
            .setContentTitle(displayName)
            .setContentText(message.ifBlank { AppStrings.get(R.string.notif_install_failed) })
            .setSubText(AppStrings.get(R.string.notif_install_failed))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .apply { largeIcon?.let(::setLargeIcon) }
            .build()

    // 岛胶囊左侧用的短状态（3 字），与右侧百分比宽度平衡
    private fun shortPhaseLabel(phase: DownloadPhase): String = when (phase) {
        DownloadPhase.QUEUED -> AppStrings.get(R.string.notif_phase_short_queued)
        DownloadPhase.DOWNLOADING -> AppStrings.get(R.string.notif_phase_short_downloading)
        DownloadPhase.INSTALLING -> AppStrings.get(R.string.notif_phase_short_installing)
        DownloadPhase.PAUSED -> AppStrings.get(R.string.download_paused)
        else -> AppStrings.get(R.string.notif_phase_short_downloading)
    }

    fun toggleIntentData(context: Context): Intent =
        Intent(context, InstallNotificationActionReceiver::class.java)
            .setAction(InstallNotificationActionReceiver.ACTION_TOGGLE_PAUSE)

    private fun applyLiveUpdate(builder: NotificationCompat.Builder, content: OngoingContent) {
        val style = NotificationCompat.ProgressStyle().setStyledByProgress(true)
        when {
            content.installing -> style.setProgress(100)
            content.percent != null -> style.setProgress(content.percent)
            else -> style.setProgressIndeterminate(true)
        }
        builder.setStyle(style)
            .setShortCriticalText(content.shortText)
            .setRequestPromotedOngoing(true)
    }

    private fun toggleActionIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            "toggle_pause".hashCode(),
            toggleIntentData(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun progressBuilder(context: Context): NotificationCompat.Builder =
        NotificationCompat.Builder(context, PROGRESS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openAppIntent(context))
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                }
            }

    private fun alertBuilder(context: Context): NotificationCompat.Builder =
        NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    // 多任务下载时跳「下载中的应用」页；复用 MainActivity 的 market://downloads 深链
    private fun downloadsIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            "downloads".hashCode(),
            Intent(
                Intent.ACTION_VIEW,
                "market://downloads".toUri(),
                context,
                MainActivity::class.java,
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun updatesIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            "updates".hashCode(),
            Intent(
                Intent.ACTION_VIEW,
                "market://updates".toUri(),
                context,
                MainActivity::class.java,
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

}
