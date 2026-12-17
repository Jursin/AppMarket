package top.app.market.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.app.market.R
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.download.DownloadTaskKey
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.platform.UiPlatform

@Immutable
data class HistoricalVersionsUiState(
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val errorMessage: String = "",
    val items: List<HistoricalVersion> = emptyList(),
    val nextOffset: Int? = 0,
) {
    val hasMore: Boolean get() = nextOffset != null
}

class HistoricalVersionsViewModel(
    private val sources: MarketSourceRepository,
    private val downloads: DownloadRepository,
    private val uiPlatform: UiPlatform,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HistoricalVersionsUiState())
    val uiState: StateFlow<HistoricalVersionsUiState> = _uiState.asStateFlow()
    val downloadStates: StateFlow<Map<DownloadTaskKey, DownloadState>> = downloads.taskStates

    private var loadedKey: Triple<AppSource, Long, String>? = null
    private var resolvedAppId: Long = 0L
    private var currentSource: AppSource = AppSource.XIAOMI

    fun load(source: AppSource, appId: Long, packageName: String) {
        val key = Triple(source, appId, packageName)
        if (loadedKey == key || _uiState.value.loading && loadedKey != null) return
        loadedKey = key
        resolvedAppId = appId
        currentSource = source
        _uiState.value = HistoricalVersionsUiState()
        viewModelScope.launch {
            runCatchingCancellable { sources.historicalVersions(source, appId, packageName, offset = 0) }
                .onSuccess { page ->
                    resolvedAppId = page.items.firstOrNull()?.appId?.takeIf { it > 0L } ?: appId
                    _uiState.update {
                        it.copy(
                            loading = false,
                            items = page.items,
                            nextOffset = page.nextOffset,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(loading = false, errorMessage = error.message ?: uiPlatform.getString(R.string.err_history_failed))
                    }
                }
        }
    }

    fun loadMore(source: AppSource, appId: Long, packageName: String) {
        val offset = _uiState.value.nextOffset ?: return
        if (_uiState.value.loading || _uiState.value.loadingMore) return
        val targetAppId = resolvedAppId.takeIf { it > 0L } ?: appId
        _uiState.update { it.copy(loadingMore = true, errorMessage = "") }
        viewModelScope.launch {
            runCatchingCancellable { sources.historicalVersions(source, targetAppId, packageName, offset) }
                .onSuccess { page ->
                    _uiState.update { state ->
                        val known = state.items.mapTo(HashSet()) { it.versionId }
                        state.copy(
                            loadingMore = false,
                            items = state.items + page.items.filterNot { it.versionId in known },
                            nextOffset = page.nextOffset,
                            errorMessage = "",
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            loadingMore = false,
                            errorMessage = error.message ?: uiPlatform.getString(R.string.err_history_failed),
                        )
                    }
                }
        }
    }

    fun retry(source: AppSource, appId: Long, packageName: String) {
        if (_uiState.value.loading || _uiState.value.loadingMore) return
        if (_uiState.value.items.isEmpty()) {
            loadedKey = null
            load(source, appId, packageName)
        } else {
            loadMore(source, appId, packageName)
        }
    }

    fun download(version: HistoricalVersion) {
        val source = currentSource
        viewModelScope.launch {
            runCatchingCancellable { sources.historicalDownloadMeta(source, version) }
                .onSuccess { downloads.start(it, installAfterDownload = false) }
                .onFailure { uiPlatform.showToast(it.message ?: uiPlatform.getString(R.string.download_failed)) }
        }
    }

    fun pause(version: HistoricalVersion) {
        downloads.cancel(version.packageName, version.versionCode)
    }
}
