package top.app.market.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.ui.component.AppRow
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.glass.MarketSearchOverlay
import top.app.market.ui.component.glass.MarketSearchOverlayDefaults
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.navigation.AppDetailPreloadManager
import top.app.market.ui.theme.LocalEnableBlur
import top.app.market.ui.util.installActionText
import top.app.market.viewmodel.SearchUiState
import top.app.market.viewmodel.SearchViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.time.Duration.Companion.milliseconds

private const val SEARCH_INPUT_DEBOUNCE_MS = 400L

@Composable
fun SearchOverlay(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    viewModel: SearchViewModel,
    bottomPadding: Dp,
    onOpenDetail: (MarketAppInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val preloadManager = koinInject<AppDetailPreloadManager>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()
    val overlayListState = rememberLazyListState()

    LaunchedEffect(expanded) {
        if (expanded) viewModel.refreshInstalledState()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshInstalledState() }

    val itemsByKey = remember(state.results) { state.results.associate { it.app.packageName as Any to it.app } }
    LaunchedEffect(overlayListState, itemsByKey) {
        if (itemsByKey.isEmpty()) return@LaunchedEffect
        snapshotFlow { overlayListState.layoutInfo.visibleItemsInfo.mapNotNull { itemsByKey[it.key] } }
            .distinctUntilChanged()
            .collectLatest { visibleApps ->
                if (visibleApps.isNotEmpty()) {
                    delay(250L.milliseconds)
                    preloadManager.prefetchVisible(visibleApps)
                }
            }
    }
    val enableBlur = LocalEnableBlur.current
    // 仅用于历史项点击回填输入框：不跟随实时输入，避免防抖期间把输入框回退到旧词。
    var historyQuery by remember { mutableStateOf<String?>(null) }

    // Infinite scroll: fire on entering the bottom zone; distinctUntilChanged stops a stale "at bottom"
    // from re-firing after a new search.
    LaunchedEffect(overlayListState) {
        snapshotFlow {
            val info = overlayListState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= 0 && info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { atBottom -> if (atBottom) viewModel.loadMore() }
    }
    // Reset scroll to top on every completed search (epoch changes even for a same-keyword re-search).
    LaunchedEffect(state.searchEpoch) {
        if (state.searchEpoch > 0) overlayListState.scrollToItem(0)
    }

    val searchBarSpace = MarketSearchOverlayDefaults.BarHeight +
        MarketSearchOverlayDefaults.VerticalPadding * 2
    val overlayContentPadding = PaddingValues(
        start = 12.dp,
        end = 12.dp,
        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + searchBarSpace + 12.dp,
        bottom = bottomPadding + PageVerticalPadding,
    )
    MarketSearchOverlay(
        expanded = expanded,
        query = historyQuery,
        onDismissRequest = {
            onDismissRequest()
            viewModel.commitSearchHistory()
            historyQuery = null
        },
        label = stringResource(R.string.search_hint_apps_games),
        scrollOffset = {
            when {
                overlayListState.layoutInfo.totalItemsCount == 0 -> 0f
                overlayListState.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                else -> overlayListState.firstVisibleItemScrollOffset.toFloat()
            }
        },
        topInsets = WindowInsets.statusBars,
        blurEnabled = enableBlur,
        horizontalInsetsModifier = modifier,
        searchIcon = MiuixIcons.Symbol.Search.toImageVector(),
        closeIcon = MiuixIcons.Symbol.Close1.toImageVector(),
    ) { query ->
        LaunchedEffect(query) {
            if (query.isBlank()) {
                viewModel.clearSearch()
            } else {
                delay(SEARCH_INPUT_DEBOUNCE_MS.milliseconds)
                viewModel.searchLive(query)
            }
        }
        Crossfade(
            targetState = state.loading && state.results.isEmpty(),
            modifier = Modifier.fillMaxSize(),
            label = "search-overlay",
        ) { fullScreenLoading ->
            if (fullScreenLoading) {
                LoadingBox(Modifier.fillMaxSize().padding(overlayContentPadding))
            } else {
                SearchResultsList(
                    state = state,
                    listState = overlayListState,
                    downloadStates = downloadStates,
                    contentPadding = overlayContentPadding,
                    viewModel = viewModel,
                    onSearchHistory = { item ->
                        historyQuery = item
                        viewModel.searchWith(item)
                    },
                    onOpenDetail = onOpenDetail,
                )
            }
        }
    }
}

@Composable
private fun SearchResultsList(
    state: SearchUiState,
    listState: LazyListState,
    downloadStates: State<Map<String, DownloadState>>,
    contentPadding: PaddingValues,
    viewModel: SearchViewModel,
    onSearchHistory: (String) -> Unit,
    onOpenDetail: (MarketAppInfo) -> Unit,
) {
    val installText = installActionText()
    val updateText = stringResource(R.string.update)
    val openText = stringResource(R.string.open)
    val reserveText = stringResource(R.string.reserve)
    val noResults = stringResource(R.string.no_results)
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollVertical(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = contentPadding,
    ) {
        // Compact spinner only for a re-search (results present) — a fresh search uses the centered
        // full-screen one; the gate also prevents a stray spinner mid-Crossfade (loading true, no results).
        if (state.loading && state.results.isNotEmpty()) item(key = "loading") { LoadingBox() }
        if (state.errorMessage.isNotEmpty()) {
            item(key = "error") {
                Text(
                    state.errorMessage,
                    color = MiuixTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else if (state.showNoResults) {
            item(key = "empty") {
                Text(
                    noResults,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        if (state.results.isEmpty() && state.keyword.isBlank() && state.history.isNotEmpty()) {
            item(key = "history") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.search_history),
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = MiuixIcons.Symbol.Delete.toImageVector(),
                            contentDescription = stringResource(R.string.clear_history),
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.CenterVertically)
                                .clickable(
                                    interactionSource = null,
                                    indication = null,
                                    onClick = viewModel::clearHistory,
                                ),
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.history.forEach { item ->
                            val selected = state.selectedHistory == item
                            Box(
                                modifier = Modifier
                                    .squircleSurface(
                                        color = MiuixTheme.colorScheme.surfaceContainer,
                                        cornerRadius = 14.dp,
                                    )
                                    .combinedClickable(
                                        onClick = { onSearchHistory(item) },
                                        onLongClick = { viewModel.selectHistory(item) },
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(item, style = MiuixTheme.textStyles.body1)
                                    AnimatedVisibility(
                                        visible = selected,
                                        enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                                        exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
                                    ) {
                                        Icon(
                                            imageVector = remember { MiuixIcons.Symbol.Close1.toImageVector() },
                                            contentDescription = stringResource(R.string.delete),
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier
                                                .clickable(
                                                    interactionSource = null,
                                                    indication = null,
                                                    onClick = { viewModel.removeHistory(item) },
                                                )
                                                .padding(start = 8.dp)
                                                .size(13.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        items(state.results, key = { it.app.packageName }) { item ->
            val app = item.app
            val packageName = app.packageName
            val downloadState by remember(packageName) {
                derivedStateOf { downloadStates.value[packageName] }
            }
            AppRow(
                app = app,
                modifier = Modifier.animateItem(placementSpec = null),
                actionText = when (item.actionKind) {
                    AppActionKind.INSTALL -> installText
                    AppActionKind.UPDATE -> updateText
                    AppActionKind.OPEN -> openText
                    AppActionKind.RESERVE -> reserveText
                },
                actionKind = item.actionKind,
                downloadState = downloadState,
                onOpenDetail = { onOpenDetail(app) },
                onAction = { viewModel.onAction(item) },
                onResumeDownload = { viewModel.download(app, item.actionKind == AppActionKind.UPDATE) },
                onInstallDownloaded = viewModel::installDownloaded,
                onCancel = viewModel::cancelDownload,
                showSearchTags = true,
                showVersion = false,
                showSourceTag = state.sources.size > 1,
            )
        }

        if (state.loadingMore) {
            item(key = "loadmore") { LoadingBox() }
        }
    }
}
