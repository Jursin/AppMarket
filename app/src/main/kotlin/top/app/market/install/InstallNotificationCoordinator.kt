package top.app.market.install

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import top.app.market.R
import top.app.market.data.install.HyperOsFocusCapability
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.InstallerPreferencesRepository
import top.app.market.platform.AppStrings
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
    private val userAborted = ConcurrentHashMap.newKeySet<String>()

    // 已成功的应用短暂忽略迟到的旧失败态，避免已划走的失败通知被重新顶出来
    private val succeededAt = ConcurrentHashMap<String, Long>()

    // 队列/恢复瞬间状态可能暂时没有 progress，沿用最近一次已知进度避免进度环跳到满或归零
    private val lastPercent = ConcurrentHashMap<String, Int>()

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

    @Volatile
    private var pauseTransition = false

    @Volatile
    private var resumeTransition = false

    @Volatile
    private var transitionDeadline = 0L

    private val binderListener = Shizuku.OnBinderReceivedListener {
        focusProbed = false
        scope.launch { refreshOngoing() }
    }

    init {
        InstallNotifications.createChannels(context)
        runCatching { Shizuku.addBinderReceivedListener(binderListener) }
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
        val active = activeStates()
        if (active.isEmpty()) return InstallNotifications.preparing(context)
        val content = InstallNotifications.ongoingContent(active)
        val appIcon = icons.installedIcon(content.packageName)
        // 进前台先用无岛占位，岛载荷统一由 updateOngoing 走防火墙门禁补挂
        return buildOngoing(active, content, appIcon, focus = null, liveUpdate = resolveFocus() == null)
    }

    fun hasActiveTasks(): Boolean = activeStates().isNotEmpty()

    fun beginPauseTransition() {
        pauseTransition = true
        transitionDeadline = SystemClock.elapsedRealtime() + TRANSITION_TIMEOUT_MS
    }

    fun beginResumeTransition() {
        resumeTransition = true
        transitionDeadline = SystemClock.elapsedRealtime() + TRANSITION_TIMEOUT_MS
    }

    fun endTransitions() {
        val pending = pauseTransition || resumeTransition
        pauseTransition = false
        resumeTransition = false
        if (pending) scope.launch { refreshOngoing() }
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
            scope.launch { updateOngoing(activeStates()) }
        } else if (activeStates().isEmpty()) {
            clearOngoing()
        }
    }

    private fun activeStates(): List<DownloadState> =
        downloads.states.value.values.filter { it.phase in ActivePhases }.sortedBy { it.packageName }

    private fun clearOngoing() {
        notificationManager.cancel(InstallNotifications.ONGOING_ID)
        lastSignature = null
        lastPhaseSignature = null
        lastPercent.clear()
        pauseTransition = false
        resumeTransition = false
    }

    suspend fun handleUserConfirmation(packageName: String, displayName: String, confirmIntent: Intent?): Boolean {
        val autoLaunch = runCatching { preferences.autoLaunchConfirmUi() }.getOrDefault(true)
        if (autoLaunch && confirmIntent != null && InstallNotifications.appInForeground()) {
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
        val active = states.values.filter { it.phase in ActivePhases }.sortedBy { it.packageName }
        if (active.isEmpty() && !foregroundActive) {
            clearOngoing()
            return
        }
        updateOngoing(active)
    }

    private suspend fun onPhaseTransition(packageName: String, previous: DownloadPhase?, state: DownloadState) {
        when (state.phase) {
            DownloadPhase.QUEUED, DownloadPhase.DOWNLOADING, DownloadPhase.INSTALLING -> {
                // 重试 / 新任务：清掉遗留的确认或失败通知
                cancelAlert(packageName)
                userAborted.remove(packageName)
                succeededAt.remove(packageName)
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
        val task = tracked.remove(packageName)
        userAborted.remove(packageName)
        succeededAt[packageName] = SystemClock.elapsedRealtime()
        cancelAlert(packageName)
        val icon = icons.installedIcon(packageName) ?: task?.let { icons.remoteIcon(it.icon) }
        val displayName = task?.displayName?.takeIf { it.isNotBlank() } ?: installedAppLabel(packageName)
        postAlert(
            packageName = packageName,
            notification = InstallNotifications.installSuccess(context, displayName, icon),
            islandTitle = displayName,
            islandContent = AppStrings.get(R.string.notif_install_success),
            islandStatus = AppStrings.get(R.string.notif_install_success),
            kind = MiIslandExtras.Kind.SUCCESS,
            icon = icon,
        )
    }

    private fun installedAppLabel(packageName: String): String = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0)
        }
        pm.getApplicationLabel(info).toString()
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: packageName

    private suspend fun postFailure(state: DownloadState) {
        val succeeded = succeededAt[state.packageName]
        if (succeeded != null && SystemClock.elapsedRealtime() - succeeded < STALE_FAILURE_WINDOW_MS) return
        if (userAborted.remove(state.packageName)) {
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
        if (active.isEmpty()) {
            pauseTransition = false
            resumeTransition = false
            return
        }
        if (!foregroundActive && active.any { it.phase != DownloadPhase.PAUSED }) return
        if (pauseTransition || resumeTransition) {
            val expired = SystemClock.elapsedRealtime() > transitionDeadline
            if (expired) {
                pauseTransition = false
                resumeTransition = false
            } else if (pauseTransition && active.any { it.phase == DownloadPhase.QUEUED || it.phase == DownloadPhase.DOWNLOADING }) {
                return
            } else if (resumeTransition && active.any { it.phase == DownloadPhase.PAUSED }) {
                return
            } else {
                pauseTransition = false
                resumeTransition = false
            }
        }
        val signature = active.map { "${it.packageName}:${it.phase}:${it.progress}" }
        if (signature == lastSignature) return
        val phaseSignature = active.map { "${it.packageName}:${it.phase}" }
        val now = SystemClock.elapsedRealtime()
        if (phaseSignature == lastPhaseSignature && now - lastOngoingTime < ONGOING_MIN_INTERVAL_MS) return
        lastSignature = signature
        lastPhaseSignature = phaseSignature
        lastOngoingTime = now

        lastPercent.keys.retainAll(active.mapTo(HashSet()) { it.packageName })
        active.forEach { state -> state.progress?.let { lastPercent[state.packageName] = it } }
        val content = InstallNotifications.ongoingContent(active).let { base ->
            val percent = base.percent ?: if (base.installing) null else lastPercent[base.packageName]
            if (percent == base.percent) base else base.copy(percent = percent)
        }
        val appIcon = content.iconUrl.takeIf { it.isNotBlank() }?.let { icons.remoteIcon(it) }
            ?: icons.installedIcon(content.packageName)
        val focus = resolveFocus()
        val notification = buildOngoing(active, content, appIcon, focus)
        notify(InstallNotifications.ONGOING_ID, notification, focus != null)
    }

    private suspend fun refreshOngoing() {
        lastSignature = null
        lastPhaseSignature = null
        lastOngoingTime = 0L
        updateOngoing(activeStates())
    }

    private fun buildOngoing(
        active: List<DownloadState>,
        content: InstallNotifications.OngoingContent,
        appIcon: Bitmap?,
        focus: HyperOsFocusCapability.FocusMode?,
        liveUpdate: Boolean = focus == null,
    ): Notification {
        val kind = when {
            content.installing -> MiIslandExtras.Kind.INSTALLING
            content.paused -> MiIslandExtras.Kind.PAUSED
            else -> MiIslandExtras.Kind.DOWNLOADING
        }
        val actions = if (active.any { it.phase != DownloadPhase.INSTALLING }) {
            listOf(
                MiIslandExtras.Action(
                    title = AppStrings.get(if (content.paused) R.string.resume else R.string.video_pause),
                    intentUri = InstallNotifications.toggleIntentData(context).toUri(Intent.URI_INTENT_SCHEME),
                    type = MiIslandExtras.TYPE_PROGRESS,
                ),
            )
        } else {
            emptyList()
        }
        // 挂岛载荷时不申请 Live Update 晋升，二者互斥
        val builder = InstallNotifications.ongoing(context, content, appIcon, promoteLiveUpdate = liveUpdate)
        if (focus != null) {
            builder.addExtras(MiIslandExtras.pics(context, kind, appIcon))
            builder.addExtras(MiIslandExtras.islandExtras(alert = false))
        }
        val notification = builder.build()
        if (focus != null) {
            notification.extras.putString(
                "miui.focus.param",
                MiIslandExtras.param(
                    mode = focus,
                    kind = kind,
                    status = content.capsuleStatus,
                    chatTitle = content.title,
                    chatContent = content.text,
                    percent = content.percent,
                    actions = actions,
                ),
            )
        }
        return notification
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
            val actions = if (kind == MiIslandExtras.Kind.SUCCESS) {
                context.packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    listOf(
                        MiIslandExtras.Action(
                            title = AppStrings.get(R.string.notif_action_open),
                            intentUri = launch.toUri(Intent.URI_INTENT_SCHEME),
                            type = MiIslandExtras.TYPE_TEXT,
                            intentType = 1,
                        ),
                    )
                } ?: emptyList()
            } else {
                emptyList()
            }
            notification.extras.putAll(MiIslandExtras.pics(context, kind, icon))
            notification.extras.putAll(MiIslandExtras.islandExtras(alert = true))
            notification.extras.putString(
                "miui.focus.param",
                MiIslandExtras.param(
                    mode = focus,
                    kind = kind,
                    status = islandStatus,
                    chatTitle = islandTitle,
                    chatContent = islandContent,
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
        if (focusProbed) focusMode?.let { return it }
        val mode = HyperOsFocusCapability.detectMode(context) ?: return null
        focusMode = mode
        focusProbed = true
        lastCapabilityProbe = SystemClock.elapsedRealtime()
        return mode
    }

    private fun shizukuAuthorized(): Boolean = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    private fun cancelAlert(packageName: String) {
        notificationManager.cancel(InstallNotifications.alertId(packageName))
    }

    private companion object {
        const val ONGOING_MIN_INTERVAL_MS = 500L
        const val CAPABILITY_PROBE_INTERVAL_MS = 60_000L
        const val TRANSITION_TIMEOUT_MS = 5_000L
        const val STALE_FAILURE_WINDOW_MS = 10_000L
        val ActivePhases = setOf(
            DownloadPhase.QUEUED,
            DownloadPhase.DOWNLOADING,
            DownloadPhase.PAUSED,
            DownloadPhase.INSTALLING,
        )
        val PendingResultPhases = setOf(DownloadPhase.INSTALLING, DownloadPhase.AWAITING_USER_ACTION)
    }
}
