package top.app.market.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.app.market.R
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.installed.PackageChange
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.isDownloadBlocked
import top.app.market.domain.model.market.isReservation
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.domain.repository.PackageRepository
import top.app.market.platform.AppStrings
import top.app.market.platform.UiPlatform
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.model.actionKind
import top.app.market.ui.navigation.AppDetailPreloadManager

private fun appNotListedMessage(): String = AppStrings.get(R.string.err_app_not_listed)

@Immutable
data class AppDetailUiState(
    val loading: Boolean = true,
    val errorMessage: String = "",
    val detail: AppDetail? = null,
    /** Primary action for [detail]; derived from the app's resolved installed version (no I/O). */
    val actionKind: AppActionKind? = null,
    /** True while [detail] is built from list-row preview data waiting on full details. */
    val isPlaceholder: Boolean = false,
    val loadingMoreComments: Boolean = false,
    val commentsExhausted: Boolean = false,
)

class AppDetailViewModel(
    private val sources: MarketSourceRepository,
    private val packages: PackageRepository,
    private val downloads: DownloadRepository,
    private val uiPlatform: UiPlatform,
    private val preloadManager: AppDetailPreloadManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppDetailUiState())
    val uiState: StateFlow<AppDetailUiState> = _uiState.asStateFlow()

    val downloadStates: StateFlow<Map<String, DownloadState>> = downloads.states

    // in-flight 去重靠 job 而非布尔标记：失败后必须允许重新加载，否则错误态永久卡死
    private var loadJob: Job? = null
    private var installedRefreshJob: Job? = null
    private var loadMoreJob: Job? = null
    private var commentsPage = 0
    private var commentsCursor: String? = null
    private val pendingDownloads = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            packages.changes.collect { change ->
                refreshInstalledState(change)
            }
        }
    }

    fun load(
        appId: Long,
        packageName: String,
        externalQuery: String? = null,
        source: AppSource = AppSource.XIAOMI,
    ) {
        if (loadJob?.isActive == true) return
        if (_uiState.value.detail != null && !_uiState.value.isPlaceholder) return
        loadMoreJob?.cancel()
        commentsPage = 0
        commentsCursor = null
        _uiState.update { it.copy(loadingMoreComments = false, commentsExhausted = false) }

        val prefetched = preloadManager.getPrefetched(source, packageName, appId)
        if (prefetched != null) {
            _uiState.update {
                it.copy(
                    loading = false,
                    errorMessage = "",
                    detail = prefetched,
                    actionKind = prefetched.app.actionKind(),
                    isPlaceholder = false,
                )
            }
            loadJob = viewModelScope.launch {
                val resolved = runCatchingCancellable { prefetched.withInstalledState() }.getOrDefault(prefetched)
                _uiState.update { state ->
                    state.copy(
                        detail = resolved,
                        actionKind = resolved.app.actionKind(),
                        isPlaceholder = false,
                    )
                }
                loadOptionalSections(source, resolved)
            }
            return
        }

        val preview = preloadManager.peekPreview(source, packageName, appId)
        if (_uiState.value.detail == null && preview != null) {
            _uiState.update {
                it.copy(
                    loading = true,
                    errorMessage = "",
                    detail = preview.asPlaceholderDetail(),
                    actionKind = preview.actionKind(),
                    isPlaceholder = true,
                )
            }
        } else if (_uiState.value.detail == null) {
            _uiState.update { it.copy(loading = true, errorMessage = "", isPlaceholder = false) }
        }

        loadJob = viewModelScope.launch {
            try {
                val detail = sources.appDetail(source, appId, packageName, externalQuery).withInstalledState()
                preloadManager.putDetail(detail)
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessage = "",
                        detail = detail,
                        actionKind = detail.app.actionKind(),
                        isPlaceholder = false,
                    )
                }
                loadOptionalSections(source, detail)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                val hasPlaceholder = _uiState.value.isPlaceholder && _uiState.value.detail != null
                if (hasPlaceholder) {
                    _uiState.update { it.copy(loading = false) }
                    uiPlatform.showToast(error.message ?: appNotListedMessage())
                } else {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            errorMessage = error.message ?: appNotListedMessage(),
                            isPlaceholder = false,
                        )
                    }
                }
            }
        }
    }

    private fun MarketAppInfo.asPlaceholderDetail(): AppDetail = AppDetail(
        app = this,
        brief = "",
        introduction = "",
        changeLog = changeLog,
        category = category,
        ageClassification = "",
        downloadCount = downloadCount,
        registrationNum = "",
        privacyUrl = "",
        screenshots = emptyList(),
        comments = emptyList(),
    )

    private fun loadOptionalSections(source: AppSource, detail: AppDetail) {
        // 首屏发布后再补评论
        if (detail.comments.isNotEmpty()) {
            commentsCursor = null
            _uiState.update {
                it.copy(
                    commentsExhausted = commentsExhausted(
                        hasMore = null,
                        count = detail.comments.size,
                        totalCount = maxOf(detail.commentCount, detail.comments.size.toLong()),
                    ),
                )
            }
            return
        }
        viewModelScope.launch {
            runCatchingCancellable { sources.appComments(source, detail.app) }
                .onSuccess { comments ->
                    commentsPage = 0
                    commentsCursor = comments.nextCursor
                    val total = maxOf(comments.totalCount, comments.items.size.toLong())
                    updateCurrentDetail(detail) {
                        it.copy(
                            comments = comments.items,
                            commentCount = maxOf(it.commentCount, comments.totalCount),
                        )
                    }
                    _uiState.update { it.copy(commentsExhausted = commentsExhausted(comments.hasMore, comments.items.size, total)) }
                }
        }
    }

    // 滚动到底部时追加下一页
    fun loadMoreComments() {
        val state = _uiState.value
        val detail = state.detail ?: return
        if (state.loadingMoreComments || state.commentsExhausted) return
        if (loadMoreJob?.isActive == true) return
        val nextPage = commentsPage + 1
        _uiState.update { it.copy(loadingMoreComments = true) }
        loadMoreJob = viewModelScope.launch {
            try {
                val more = sources.appComments(detail.app.source, detail.app, nextPage, commentsCursor)
                val existing = _uiState.value.detail?.comments.orEmpty()
                val merged = (existing + more.items).distinctBy { it.userName to it.content }
                val added = merged.size - existing.size
                commentsPage = nextPage
                commentsCursor = more.nextCursor
                val total = maxOf(detail.commentCount, more.totalCount, merged.size.toLong())
                val exhausted = added <= 0 || commentsExhausted(more.hasMore, merged.size, total)
                _uiState.update { current ->
                    val d = current.detail
                    if (d == null || d.app.packageName != detail.app.packageName) {
                        current.copy(loadingMoreComments = false, commentsExhausted = true)
                    } else {
                        current.copy(
                            detail = d.copy(
                                comments = merged,
                                commentCount = maxOf(d.commentCount, more.totalCount),
                            ),
                            loadingMoreComments = false,
                            commentsExhausted = exhausted,
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update { it.copy(loadingMoreComments = false, commentsExhausted = true) }
                uiPlatform.showToast(error.message ?: appNotListedMessage())
            }
        }
    }

    private fun commentsExhausted(hasMore: Boolean?, count: Int, totalCount: Long): Boolean =
        count == 0 || hasMore == false || (hasMore == null && count.toLong() >= totalCount)

    // 第三方商店不认识本机，需自行补全已安装版本
    private suspend fun AppDetail.withInstalledState(): AppDetail {
        val name = app.packageName
        val installedVersionCode = packages.freshInstalledVersionCode(name) ?: 0L
        if (installedVersionCode <= 0L) return this
        return copy(
            app = app.copy(
                installedVersionCode = installedVersionCode,
                installedVersionName = packages.installedVersionName(name).orEmpty(),
            )
        )
    }

    // 回到前台时绕过缓存重查安装状态
    fun refreshInstalledState() {
        val packageName = _uiState.value.detail?.app?.packageName ?: return
        installedRefreshJob?.cancel()
        installedRefreshJob = viewModelScope.launch {
            val code = runCatchingCancellable { packages.freshInstalledVersionCode(packageName) }.getOrNull() ?: 0L
            val versionName = if (code > 0L) {
                runCatchingCancellable { packages.installedVersionName(packageName) }.getOrNull().orEmpty()
            } else {
                ""
            }
            updateInstalledState(packageName, code, versionName)
        }
    }

    private fun updateInstalledState(packageName: String, versionCode: Long, versionName: String) {
        _uiState.update { state ->
            val detail = state.detail ?: return@update state
            if (detail.app.packageName != packageName) return@update state
            val app = detail.app.copy(
                installedVersionCode = versionCode,
                installedVersionName = versionName,
            )
            state.copy(detail = detail.copy(app = app), actionKind = app.actionKind())
        }
    }

    private fun updateCurrentDetail(expected: AppDetail, transform: (AppDetail) -> AppDetail) {
        _uiState.update { state ->
            val current = state.detail
            if (current == null ||
                current.app.appId != expected.app.appId ||
                current.app.packageName != expected.app.packageName
            ) {
                state
            } else {
                state.copy(detail = transform(current))
            }
        }
    }

    private fun refreshInstalledState(change: PackageChange) {
        updateInstalledState(change.packageName, change.installedVersionCode ?: 0L, change.installedVersionName)
    }

    fun install(app: MarketAppInfo) {
        if (app.isReservation() || app.isDownloadBlocked()) return
        if (!pendingDownloads.add(app.packageName)) return
        viewModelScope.launch {
            try {
                runCatchingCancellable { downloadMeta(app, app.actionKind() == AppActionKind.UPDATE) }
                    .onSuccess { downloads.start(it) }
                    .onFailure { uiPlatform.showToast(it.message ?: uiPlatform.getString(R.string.download_failed)) }
            } finally {
                pendingDownloads.remove(app.packageName)
            }
        }
    }

    fun redownload(app: MarketAppInfo) {
        if (app.isDownloadBlocked()) return
        if (!pendingDownloads.add(app.packageName)) return
        viewModelScope.launch {
            try {
                runCatchingCancellable { downloadMeta(app, update = false) }
                    .onSuccess { downloads.start(it, installAfterDownload = false) }
                    .onFailure { uiPlatform.showToast(it.message ?: uiPlatform.getString(R.string.download_failed)) }
            } finally {
                pendingDownloads.remove(app.packageName)
            }
        }
    }

    private suspend fun downloadMeta(app: MarketAppInfo, update: Boolean) =
        if (update) sources.downloadUpdateMeta(app.source, app)
        else sources.downloadMeta(app.source, app, app.displayName)

    fun openApp(app: MarketAppInfo) {
        // OPPO/三星/华为的 openLink 只是商店深链回退，不是已安装应用的启动目标
        val opened = if (app.source.capabilities.prefersOpenLinkLaunch) {
            packages.openLink(app.openLink) || packages.openApp(app.packageName)
        } else {
            packages.openApp(app.packageName) || packages.openLink(app.openLink)
        }
        if (!opened) {
            uiPlatform.showToast(app.packageName)
        }
    }

    fun installDownloaded(packageName: String) = downloads.install(packageName)
    fun cancelDownload(packageName: String) = downloads.cancel(packageName)
}
