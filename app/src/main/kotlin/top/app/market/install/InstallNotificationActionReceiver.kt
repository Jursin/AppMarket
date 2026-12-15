package top.app.market.install

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.domain.repository.UpdatePreferencesRepository

/** 处理进度通知/超级岛上的用户动作 */
class InstallNotificationActionReceiver : BroadcastReceiver(), KoinComponent {
    private val downloads: DownloadRepository by inject()
    private val sources: MarketSourceRepository by inject()
    private val prefs: UpdatePreferencesRepository by inject()
    private val notifications: InstallNotificationCoordinator by inject()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE_PAUSE -> togglePause(goAsync())
        }
    }

    // 全部暂停时恢复所有任务，否则暂停所有进行中的任务
    private fun togglePause(pendingResult: PendingResult) {
        val states = downloads.states.value.values.filter { it.phase in TogglePhases }
        if (states.isEmpty()) {
            pendingResult.finish()
            return
        }
        if (states.all { it.phase == DownloadPhase.PAUSED }) {
            notifications.beginResumeTransition()
            scope.launch {
                try {
                    states.forEach { resume(it) }
                } finally {
                    notifications.endTransitions()
                    pendingResult.finish()
                }
            }
        } else {
            notifications.beginPauseTransition()
            states.filter { it.phase != DownloadPhase.PAUSED }.forEach { downloads.cancel(it.packageName) }
            pendingResult.finish()
        }
    }

    // 恢复前重拉元数据，同版本任务会复用暂存数据续传
    private suspend fun resume(state: DownloadState) {
        val source = state.source
            ?: prefs.searchSources.value.firstOrNull()
            ?: AppSource.Default.first()
        val appInfo = MarketAppInfo(
            appId = state.appId,
            packageName = state.packageName,
            displayName = state.displayName,
            publisherName = "",
            versionName = state.versionName,
            versionCode = state.versionCode,
            icon = state.icon,
            apkSize = 0L,
            ratingScore = 0.0,
            source = source,
        )
        runCatching { sources.downloadMeta(source, appInfo, state.displayName) }
            .onSuccess { downloads.start(it) }
    }

    companion object {
        const val ACTION_TOGGLE_PAUSE = "top.app.market.action.NOTIFICATION_TOGGLE_PAUSE"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val TogglePhases = setOf(
            DownloadPhase.QUEUED,
            DownloadPhase.DOWNLOADING,
            DownloadPhase.PAUSED,
        )
    }
}
