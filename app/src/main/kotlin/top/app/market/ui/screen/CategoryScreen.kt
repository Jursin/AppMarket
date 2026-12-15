package top.app.market.ui.screen

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.market.AppCategory
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppSubCategory
import top.app.market.domain.model.market.GameRanking
import top.app.market.domain.model.market.GameSubCategory
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.ui.component.AppRow
import top.app.market.ui.component.CompactMainTabScaffold
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.LocalGlassBackdrop
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.navigation.AppDetailPreloadManager
import top.app.market.ui.util.installActionText
import top.app.market.viewmodel.CategoryViewModel
import top.app.market.viewmodel.of
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun CategoryTab(
    category: AppCategory,
    viewModel: CategoryViewModel,
    bottomPadding: Dp,
    onOpenDetail: (MarketAppInfo) -> Unit,
    onOpenDownloads: () -> Unit,
    isCurrentPage: Boolean = true,
    scrollToTopTrigger: Int = 0,
) {
    val sections by viewModel.sectionStates.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val categorySource by viewModel.categorySource.collectAsStateWithLifecycle()
    val preloadManager = koinInject<AppDetailPreloadManager>()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()
    val state = sections.of(category, selection)
    val listState = rememberLazyListState()
    val pullToRefreshState = rememberPullToRefreshState()
    // 只有用户下拉手势才显示下拉刷新指示器；切 Tab 等程序化加载只在列表内显示转圈
    var manualRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(state.loading) {
        if (!state.loading) manualRefreshing = false
    }
    val dynamicOptions = categorySource == AppSource.OPPO
    val waitingForOptions = dynamicOptions && options[category] == null
    val optionList = options[category].orEmpty()

    // 切到本页（或切换子分类 / 榜单）时才发起首屏请求，避免未访问的页签空耗网络
    LaunchedEffect(category, selection, isCurrentPage) {
        if (isCurrentPage) {
            viewModel.ensureLoaded(category)
            viewModel.refreshInstalledState()
        }
    }
    val itemsByKey = remember(state.items) { state.items.associate { it.app.packageName as Any to it.app } }
    LaunchedEffect(isCurrentPage, listState, itemsByKey) {
        if (!isCurrentPage || itemsByKey.isEmpty()) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.mapNotNull { itemsByKey[it.key] } }
            .distinctUntilChanged()
            .collectLatest { visibleApps ->
                if (visibleApps.isNotEmpty()) {
                    delay(250L.milliseconds)
                    preloadManager.prefetchVisible(visibleApps)
                }
            }
    }
    LaunchedEffect(listState, category, selection) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= 0 && info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { atBottom -> if (atBottom) viewModel.loadMore(category) }
    }
    LaunchedEffect(state.epoch, selection) {
        if (state.epoch > 0) listState.scrollToItem(0)
    }
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) listState.animateScrollToItem(0)
    }

    val installText = installActionText()
    val updateText = stringResource(R.string.update)
    val openText = stringResource(R.string.open)
    val reserveText = stringResource(R.string.reserve)
    val noResults = stringResource(R.string.no_results)
    val retryText = stringResource(R.string.retry)
    val title = stringResource(if (category == AppCategory.GAMES) R.string.nav_games else R.string.nav_apps)
    val downloadsText = stringResource(R.string.downloading_apps)
    val refreshTexts = listOf(
        stringResource(R.string.pull_refresh),
        stringResource(R.string.pull_release),
        stringResource(R.string.pull_refreshing),
        stringResource(R.string.pull_refreshed),
    )

    CompactMainTabScaffold(
        title = title,
        actions = {
            TooltipBox(text = downloadsText) {
                GlassIconButton(onClick = onOpenDownloads) {
                    Icon(
                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Download),
                        contentDescription = downloadsText,
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        bottomContent = {
            // 子分类取自小米分类体系；华为只有单一应用榜
            // 游戏：TapTap 提供榜单，小米提供细分类，华为只有单一游戏榜
            when {
                category == AppCategory.APPS && !dynamicOptions &&
                        categorySource != AppSource.HUAWEI && categorySource != AppSource.COOLAPK ->
                    SelectionChips(
                        items = AppSubCategory.entries,
                        selected = selection.appSubCategory,
                        label = { stringResource(it.labelRes) },
                        onSelect = viewModel::selectSubCategory,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
                    )

                dynamicOptions && optionList.isNotEmpty() -> {
                    val selectedId = if (category == AppCategory.APPS) selection.appOption else selection.gameOption
                    SelectionChips(
                        items = optionList,
                        selected = optionList.firstOrNull { it.id == selectedId } ?: optionList.first(),
                        label = { it.name },
                        onSelect = { viewModel.selectOption(category, it.id) },
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
                    )
                }

                category == AppCategory.GAMES && categorySource == AppSource.TAPTAP ->
                    SelectionChips(
                        items = GameRanking.entries,
                        selected = selection.gameRanking,
                        label = { stringResource(it.labelRes) },
                        onSelect = viewModel::selectGameRanking,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
                    )

                category == AppCategory.GAMES && categorySource == AppSource.XIAOMI ->
                    SelectionChips(
                        items = GameSubCategory.entries,
                        selected = selection.gameSubCategory,
                        label = { stringResource(it.labelRes) },
                        onSelect = viewModel::selectGameSubCategory,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
                    )
            }
        },
    ) { topPadding, backdropModifier, scrollBehavior ->
        val contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = topPadding + PageVerticalPadding,
            bottom = bottomPadding + PageVerticalPadding,
        )
        // 分类选项与首屏列表一起加载时保持原来的全屏转圈；已有列表的刷新留在页面内
        Crossfade(
            targetState = (state.loading && state.items.isEmpty()) ||
                    (waitingForOptions && state.errorMessage.isEmpty()),
            modifier = Modifier.fillMaxSize().then(backdropModifier),
            label = "category",
        ) { fullScreenLoading ->
            if (fullScreenLoading) {
                LoadingBox(Modifier.fillMaxSize().padding(contentPadding))
            } else {
                PullToRefresh(
                    isRefreshing = manualRefreshing && state.loading,
                    onRefresh = {
                        manualRefreshing = true
                        viewModel.refresh(category)
                    },
                    pullToRefreshState = pullToRefreshState,
                    refreshTexts = refreshTexts,
                    contentPadding = PaddingValues(top = topPadding),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .scrollEndHaptic()
                            .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = contentPadding,
                    ) {
                        // 分类已就绪、仅切换 Tab/子分类时：列表内转圈，不触发下拉刷新
                        if (state.loading && state.items.isNotEmpty() && !manualRefreshing) {
                            item(key = "loading") { LoadingBox() }
                        }
                        if (state.errorMessage.isNotEmpty()) {
                            item(key = "error") {
                                Text(
                                    text = state.errorMessage,
                                    color = MiuixTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                Text(
                                    text = retryText,
                                    color = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 8.dp)
                                        .clickable { viewModel.refresh(category) },
                                )
                            }
                        } else if (!state.loading && state.items.isEmpty()) {
                            item(key = "empty") {
                                Text(
                                    text = noResults,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                        }
                        items(state.items, key = { it.app.packageName }) { item ->
                            val app = item.app
                            val packageName = app.packageName
                            val downloadState by remember(packageName) {
                                derivedStateOf { downloadStates.value[packageName] }
                            }
                            AppRow(
                                app = app,
                                modifier = Modifier,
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
                            )
                        }
                        if (state.loadingMore) {
                            item(key = "loadmore") { LoadingBox() }
                        }
                    }
                }
            }
        }
    }
}

// 一行自适应宽度的玻璃分类标签，超出屏宽时横向滑动
@Composable
private fun <T> SelectionChips(
    items: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = items.map { label(it) }
    val selectedIndex = items.indexOf(selected).coerceAtLeast(0)
    GlassScrollableTabRow(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onSelect = { onSelect(items[it]) },
        backdrop = LocalGlassBackdrop.current,
        modifier = modifier.fillMaxWidth(),
        style = GlassDefaults.Style,
        material = GlassTabRowDefaults.material(),
        stroke = GlassTabRowDefaults.stroke(),
        colors = GlassTabRowDefaults.primaryColors(),
    )
}

private val GameRanking.labelRes: Int
    @StringRes get() = when (this) {
        GameRanking.HOT -> R.string.ranking_hot
        GameRanking.NEW -> R.string.ranking_new
        GameRanking.SELL -> R.string.ranking_sell
    }

private val AppSubCategory.labelRes: Int
    @StringRes get() = when (this) {
        AppSubCategory.TOOLS -> R.string.category_tools
        AppSubCategory.MEDIA -> R.string.category_media
        AppSubCategory.SOCIAL -> R.string.category_social
        AppSubCategory.OFFICE -> R.string.category_office
        AppSubCategory.EDUCATION -> R.string.category_education
        AppSubCategory.SHOPPING -> R.string.category_shopping
        AppSubCategory.SPORTS -> R.string.category_sports
    }

private val GameSubCategory.labelRes: Int
    @StringRes get() = when (this) {
        GameSubCategory.ALL -> R.string.game_category_all
        GameSubCategory.STRATEGY -> R.string.game_category_strategy
        GameSubCategory.ACTION -> R.string.game_category_action
        GameSubCategory.RACING -> R.string.game_category_racing
        GameSubCategory.RPG -> R.string.game_category_rpg
        GameSubCategory.CARD -> R.string.game_category_card
        GameSubCategory.FIGHTING -> R.string.game_category_fighting
        GameSubCategory.KIDS -> R.string.game_category_kids
        GameSubCategory.CASUAL -> R.string.game_category_casual
        GameSubCategory.FLIGHT -> R.string.game_category_flight
        GameSubCategory.RUNNER -> R.string.game_category_runner
    }
