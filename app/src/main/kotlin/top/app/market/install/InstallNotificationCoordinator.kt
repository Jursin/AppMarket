package top.app.market.install

import top.app.market.platform.AppStrings
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import top.app.market.R
import top.app.market.data.install.HyperOsFocusCapability
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.InstallerPreferencesRepository
import rikka.shizuku.Shizuku
import java.util.concurrent.ConcurrentHashMap

// 安装通知的唯一出口。进程级单例、生命周期长于 InstallForegroundService，
// 以便提交安装后才到达的终态（成功 / 失败）在后台仍能通知到用户。
@SuppressLint("MissingPermission")
internal class InstallNotificationCoordinator(
    private val context: Context,
    private val downloads: DownloadRepository,
    private val preferences: InstallerPreferencesRepository,
    private val firewall: XmsfFirewallGate,
    private val icons: NotificationIconLoader,
) {
    private data class TrackedTask(val displayName: String, val phase: DownloadPhase, val icon: String)

    private sealed interface Event {
        data class States(val states: Map<String, DownloadState>) : Event
        data class Installed(val packageName: String) : Event
    }

    private val notificationManager = NotificationManagerCompat.from(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val tracked = HashMap<String, TrackedTask>()
    private val confirmIntents = ConcurrentHashMap<String, Intent>()
    private val userAborted = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var foregroundActive = false

    // 岛能力探测结果按会话缓存
    @Volatile
    private var focusMode: HyperOsFocusCapability.FocusMode? = null

    @Volatile
    private var focusProbed = false

    @Volatile
    private var lastCapabilityProbe = 0L
    private var lastSignature: List<String>? = null
    private var lastPhaseSignature: List<String>? = null
    private var lastOngoingTime = 0L

    init {
        InstallNotifications.createChannels(context)
        scope.launch { firewall.sweepLeakedRule() }
        scope.launch {
            merge(
                downloads.states.map { Event.States(it) },
                downloads.installedPackages.map { Event.Installed(it) },
            ).collect { event ->
                when (event) {
                    is Event.States -> onStates(event.states)
                    is Event.Installed -> onInstalled(event.packageName)
                }
            }
        }
    }

    fun foregroundNotification(): Notification {
        val active = downloads.states.value.values.filter { it.phase in ActivePhases }
        if (active.isEmpty()) return InstallNotifications.preparing(context)
        return InstallNotifications.ongoing(context, InstallNotifications.ongoingContent(active)).build()
    }

    fun onForegroundChanged(active: Boolean) {
        foregroundActive = active
        if (active) {
            lastSignature = null
            lastPhaseSignature = null
            lastOngoingTime = 0L
            if (SystemClock.elapsedRealtime() - lastCapabilityProbe > CAPABILITY_PROBE_INTERVAL_MS) {
                focusProbed = false
            }
        } else {
            notificationManager.cancel(InstallNotifications.ONGOING_ID)
        }
    }

    suspend fun handleUserConfirmation(packageName: String, displayName: String, confirmIntent: Intent?): Boolean {
        confirmIntent?.let { confirmIntents[packageName] = it }
        val autoLaunch = runCatching { preferences.autoLaunchConfirmUi() }.getOrDefault(true)
        if (autoLaunch && confirmIntent != null && appInForeground()) {
            val launched = runCatching {
                context.startActivity(Intent(confirmIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (launched) return true
        }
        val icon = downloads.states.value[packageName]?.icon?.let { icons.remoteIcon(it) }
        notificationManager.notify(
            InstallNotifications.alertId(packageName),
            InstallNotifications.awaitingConfirm(context, displayName, confirmIntent, icon),
        )
        return false
    }

    /** 用户在系统确认页主动取消：抑制紧随其后的失败态通知。 */
    fun onUserAborted(packageName: String) {
        userAborted.add(packageName)
    }

    private suspend fun onStates(states: Map<String, DownloadState>) {
        states.forEach { [packageName, state] ->
            val previous = tracked[packageName]?.phase
            tracked[packageName] = TrackedTask(state.displayName, state.phase, state.icon)
            if (previous != state.phase) {
                onPhaseTransition(packageName, previous, state)
            }
        }
        // 已从状态表消失且不再等待系统安装结果的条目直接清理
        tracked.entries.removeAll { [packageName, task] ->
            packageName !in states && task.phase !in PendingResultPhases
        }
        updateOngoing(states.values.filter { it.phase in ActivePhases }.sortedBy { it.packageName })
    }

    private suspend fun onPhaseTransition(packageName: String, previous: DownloadPhase?, state: DownloadState) {
        when (state.phase) {
            DownloadPhase.QUEUED, DownloadPhase.DOWNLOADING, DownloadPhase.INSTALLING -> {
                // 重试 / 新任务：清掉遗留的确认或失败通知
                cancelAlert(packageName)
                userAborted.remove(packageName)
            }

            DownloadPhase.FAILED -> postFailure(state)

            DownloadPhase.DOWNLOADED -> when {
                state.errorMessage.isNotBlank() -> postFailure(state)
                previous == DownloadPhase.QUEUED || previous == DownloadPhase.DOWNLOADING -> {
                    val icon = icons.remoteIcon(state.icon)
                    postAlert(
                        packageName = packageName,
                        notification = InstallNotifications.downloadComplete(context, state.displayName, icon),
                        islandTitle = state.displayName,
                        islandContent = AppStrings.get(R.string.notif_download_complete),
                        islandStatus = AppStrings.get(R.string.notif_download_complete),
                        kind = MiIslandExtras.Kind.SUCCESS,
                        icon = icon,
                    )
                }

                // 用户从等待确认态取消：只撤掉确认通知
                else -> cancelAlert(packageName)
            }

            DownloadPhase.PAUSED -> cancelAlert(packageName)
            DownloadPhase.AWAITING_USER_ACTION -> Unit // 确认通知由 handleUserConfirmation 负责
        }
    }

    private suspend fun onInstalled(packageName: String) {
        val task = tracked.remove(packageName) ?: return
        confirmIntents.remove(packageName)
        userAborted.remove(packageName)
        cancelAlert(packageName)
        if (appInForeground()) return
        val icon = icons.installedIcon(packageName) ?: icons.remoteIcon(task.icon)
        postAlert(
            packageName = packageName,
            notification = InstallNotifications.installSuccess(context, packageName, task.displayName, icon),
            islandTitle = task.displayName,
            islandContent = AppStrings.get(R.string.notif_install_success),
            islandStatus = AppStrings.get(R.string.notif_install_success),
            kind = MiIslandExtras.Kind.SUCCESS,
            icon = icon,
        )
    }

    private suspend fun postFailure(state: DownloadState) {
        confirmIntents.remove(state.packageName)
        if (userAborted.remove(state.packageName)) {
            cancelAlert(state.packageName)
            return
        }
        if (appInForeground()) {
            cancelAlert(state.packageName)
            return
        }
        val icon = icons.remoteIcon(state.icon)
        postAlert(
            packageName = state.packageName,
            notification = InstallNotifications.installFailed(context, state.displayName, state.errorMessage, icon),
            islandTitle = state.displayName,
            islandContent = state.errorMessage.ifBlank { AppStrings.get(R.string.notif_install_failed) },
            islandStatus = AppStrings.get(R.string.notif_install_failed),
            kind = MiIslandExtras.Kind.FAILED,
            icon = icon,
        )
    }

    private suspend fun updateOngoing(active: List<DownloadState>) {
        if (!foregroundActive || active.isEmpty()) return
        val signature = active.map { "${it.packageName}:${it.phase}:${it.progress}" }
        if (signature == lastSignature) return
        val phaseSignature = active.map { "${it.packageName}:${it.phase}" }
        val now = SystemClock.elapsedRealtime()
        if (phaseSignature == lastPhaseSignature && now - lastOngoingTime < ONGOING_MIN_INTERVAL_MS) return
        lastSignature = signature
        lastPhaseSignature = phaseSignature
        lastOngoingTime = now

        val content = InstallNotifications.ongoingContent(active)
        val appIcon = content.iconUrl.takeIf { it.isNotBlank() }?.let { icons.remoteIcon(it) }
        val focus = resolveFocus()
        val kind = if (content.installing) MiIslandExtras.Kind.INSTALLING else MiIslandExtras.Kind.DOWNLOADING
        val actions = content.cancelablePackage?.let { packageName ->
            listOf(
                MiIslandExtras.Action(
                    title = AppStrings.get(R.string.notif_action_cancel),
                    pendingIntent = InstallNotifications.cancelIntent(context, packageName),
                    intentUri = InstallNotifications.cancelIntentData(context, packageName)
                        .toUri(Intent.URI_INTENT_SCHEME),
                )
            )
        } ?: emptyList()
        // 挂岛载荷时不申请 Live Update 晋升，二者互斥
        val builder = InstallNotifications.ongoing(context, content, appIcon, promoteLiveUpdate = focus == null)
        if (focus != null) {
            builder.addExtras(MiIslandExtras.pics(context, kind, appIcon, actions))
        }
        val notification = builder.build()
        if (focus != null) {
            notification.extras.putString(
                "miui.focus.param",
                MiIslandExtras.param(
                    mode = focus,
                    kind = kind,
                    status = content.capsuleStatus,
                    title = content.text,
                    content = content.title,
                    percent = content.percent,
                    actions = actions,
                ),
            )
        }
        notify(InstallNotifications.ONGOING_ID, notification, focus != null)
    }

    private suspend fun postAlert(
        packageName: String,
        notification: Notification,
        islandTitle: String,
        islandContent: String,
        islandStatus: String,
        kind: MiIslandExtras.Kind,
        icon: Bitmap? = null,
    ) {
        val focus = resolveFocus()
        if (focus != null) {
            val actions = notification.contentIntent?.let { contentIntent ->
                listOf(
                    MiIslandExtras.Action(
                        title = AppStrings.get(R.string.notif_action_open),
                        pendingIntent = contentIntent,
                        intentUri = Intent(Intent.ACTION_MAIN)
                            .addCategory(Intent.CATEGORY_LAUNCHER)
                            .setPackage(packageName)
                            .toUri(Intent.URI_INTENT_SCHEME),
                    )
                )
            } ?: emptyList()
            notification.extras.putAll(MiIslandExtras.pics(context, kind, icon, actions))
            notification.extras.putString(
                "miui.focus.param",
                MiIslandExtras.param(
                    mode = focus,
                    kind = kind,
                    status = islandStatus,
                    title = islandTitle,
                    content = islandContent,
                    percent = null,
                    actions = actions,
                ),
            )
        }
        notify(InstallNotifications.alertId(packageName), notification, focus != null)
    }

    private suspend fun notify(id: Int, notification: Notification, needsBypass: Boolean) {
        if (!notificationManager.areNotificationsEnabled()) return
        if (needsBypass && firewall.available()) {
            firewall.blockDuring { notificationManager.notify(id, notification) }
        } else {
            notificationManager.notify(id, notification)
        }
    }

    // 设备支持焦点通知/超级岛且 Shizuku 已授权时挂载岛载荷；发岛一律断 xmsf 网绕过白名单校验
    private fun resolveFocus(): HyperOsFocusCapability.FocusMode? {
        if (!shizukuAuthorized()) return null
        if (!focusProbed) {
            focusMode = HyperOsFocusCapability.detectMode(context)
            focusProbed = true
            lastCapabilityProbe = SystemClock.elapsedRealtime()
        }
        return focusMode
    }

    private fun shizukuAuthorized(): Boolean = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    private fun cancelAlert(packageName: String) {
        notificationManager.cancel(InstallNotifications.alertId(packageName))
    }

    private fun appInForeground(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    private companion object {
        const val ONGOING_MIN_INTERVAL_MS = 500L
        const val CAPABILITY_PROBE_INTERVAL_MS = 60_000L
        val ActivePhases = setOf(DownloadPhase.QUEUED, DownloadPhase.DOWNLOADING, DownloadPhase.INSTALLING)
        val PendingResultPhases = setOf(DownloadPhase.INSTALLING, DownloadPhase.AWAITING_USER_ACTION)
    }
}
