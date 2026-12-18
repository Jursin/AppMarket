package top.app.market.data.download

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.app.market.data.platform.debugLog
import top.app.market.data.remote.xiaomi.epochMillis
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.update.UpdateHistoryEntry
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.PackageRepository
import top.app.market.domain.repository.UpdateHistoryRepository

/** 更新日志入库前的截断长度，控制单键 JSON 体积 */
private const val MaxChangeLogLength = 500

internal class RecordingDownloadRepositoryImpl(
    private val delegate: PlatformDownloadDataSource,
    private val packages: PackageRepository,
    private val history: UpdateHistoryRepository,
    private val scope: CoroutineScope,
) : DownloadRepository by delegate {

    init {
        scope.launch {
            delegate.installedPackages.collect { packageName ->
                runCatching { history.commitPending(packageName) }
                    .onFailure { debugLog("UpdateHistory") { "commit $packageName failed: $it" } }
            }
        }
        scope.launch {
            runCatching { reconcilePending() }
                .onFailure { debugLog("UpdateHistory") { "reconcile pending failed: $it" } }
        }
    }

    override fun start(meta: DownloadMeta, installAfterDownload: Boolean) {
        if (!installAfterDownload) {
            delegate.start(meta, installAfterDownload = false)
            return
        }
        scope.launch {
            // 已有进行中的任务时 DownloadCenter 会拒绝本次请求（暂停任务除外——恢复时改用新 meta），
            val existing = delegate.states.value[meta.packageName]
            if (existing == null || existing.isPaused) {
                val previous = runCatching { packages.installedVersionName(meta.packageName) }.getOrNull()
                runCatching {
                    history.markPending(
                        UpdateHistoryEntry(
                            appId = meta.appId,
                            packageName = meta.packageName,
                            displayName = meta.displayName,
                            versionName = meta.versionName,
                            versionCode = meta.versionCode,
                            previousVersionName = previous.orEmpty(),
                            icon = meta.icon,
                            changeLog = meta.changeLog.take(MaxChangeLogLength),
                            installedAt = epochMillis(),
                            source = meta.source,
                        )
                    )
                }.onFailure { debugLog("UpdateHistory") { "mark ${meta.packageName} pending failed: $it" } }
            }
            // 在存储可用时，pending 先于 start 落盘；历史故障不阻断下载主流程
            delegate.start(meta, installAfterDownload)
        }
    }

    override fun clear(packageName: String) {
        scope.launch {
            runCatching { history.removePending(packageName) }
                .onFailure { debugLog("UpdateHistory") { "remove $packageName pending failed: $it" } }
            delegate.clear(packageName)
        }
    }

    private suspend fun reconcilePending() {
        val pending = history.pendingEntries()
        if (pending.isEmpty()) return
        val installed = packages.installedVersionCodes(pending.map { it.packageName })
        pending.forEach { entry ->
            val installedCode = installed[entry.packageName] ?: return@forEach
            when {
                installedCode == entry.versionCode ->
                    // 同版本重下载型 pending 无法区分「死进程期间真装了」与「从未安装」，宁可不记也不造假条目
                    if (entry.previousVersionName == entry.versionName) {
                        history.removePending(entry.packageName)
                    } else {
                        history.commitPending(entry.packageName)
                    }

                installedCode > entry.versionCode -> history.removePending(entry.packageName)
            }
        }
    }
}
