@file:Suppress("UNUSED", "UNUSED_PARAMETER", "UNUSED_RECEIVER", "UNUSED_PROPERTY", "UNUSED_VARIABLE", "SameParameterValue")
package top.app.market.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.market.AppCategory
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.platform.UiPlatform
import top.app.market.ui.component.LocalSearchBarTransition
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.screen.CategoryTab
import top.app.market.ui.screen.ProfileTab
import top.app.market.ui.screen.SearchOverlay
import top.app.market.ui.theme.LocalEnableBlur
import top.app.market.ui.util.rememberIsWideScreen
import top.app.market.viewmodel.CategoryViewModel
import top.app.market.viewmodel.SearchViewModel
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.GameConsole
import top.yukonga.miuix.kmp.icon.symbol.OuterScreenApps
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt

// 更新入口已移入「我的」；应用与游戏两页固定显示。
private enum class MainTab { Games, Apps, Profile }

// 横屏 rail 收起态占位（外边距 + 图标列宽），搜索浮层据此避让
private val WideScreenRailClearance = GlassNavigationRailDefaults.Margin + 72.dp

@Composable
fun MainPage(
    navigator: Navigator,
    updatesViewModel: UpdatesViewModel,
    searchViewModel: SearchViewModel,
    categoryViewModel: CategoryViewModel,
    pendingSearchKeyword: String? = null,
    onPendingSearchConsumed: () -> Unit = {},
) {
    val uiPlatform = koinInject<UiPlatform>()
    val themePreferences = koinInject<ThemePreferencesRepository>()
    val preloadManager = koinInject<AppDetailPreloadManager>()
    val preferencesInitialized by themePreferences.initialized.collectAsStateWithLifecycle()
    val appManagementSupported = uiPlatform.packageInstallationSupported
    val tabs = listOf(MainTab.Apps, MainTab.Games, MainTab.Profile)
    val homeIndex = 0
    val pagerState = rememberPagerState(
        initialPage = homeIndex,
        pageCount = { tabs.size },
    )
    val mainPagerState = rememberMainPagerState(pagerState)
    val selectedPage = mainPagerState.selectedPage
    val isWideScreen = rememberIsWideScreen()
    var notificationPermissionRequested by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    val searchBarAlpha = rememberGlassSearchBarAlpha(searchExpanded)
    val searchTransition = Modifier.glassSearchBarTransition(
        expanded = searchExpanded,
        blurEnabled = LocalEnableBlur.current,
    ) { searchBarAlpha.value }
    val openSearch = { searchExpanded = true }
    val scrollToTopTriggers = remember(tabs.size) { List(tabs.size) { mutableIntStateOf(0) } }
    val onTabClick: (Int) -> Unit = { index ->
        if (index == mainPagerState.selectedPage) {
            scrollToTopTriggers.getOrNull(index)?.let { it.intValue++ }
        } else {
            mainPagerState.animateToPage(index)
        }
    }
    val startInitialCheckAfterAppListPermission = {
        val launched = uiPlatform.requestInstalledAppsPermission {
            updatesViewModel.startInitialCheck()
        }
        if (!launched) updatesViewModel.startInitialCheck()
    }

    LaunchedEffect(pendingSearchKeyword) {
        val keyword = pendingSearchKeyword ?: return@LaunchedEffect
        searchExpanded = true
        if (keyword.isNotEmpty()) searchViewModel.searchWith(keyword)
        onPendingSearchConsumed()
    }

    // Keep selectedPage (nav-bar highlight + per-tab gating) in sync when the user swipes the pager,
    // not just when a tab is tapped (animateToPage).
    LaunchedEffect(mainPagerState.pagerState.currentPage) {
        mainPagerState.syncPage()
    }

    // 进入「我的」页时检查更新（前台固定节流）
    LaunchedEffect(mainPagerState.selectedPage) {
        if (tabs.getOrNull(mainPagerState.selectedPage) == MainTab.Profile) {
            updatesViewModel.refreshForegroundIfDue()
        }
    }

    // Update checking (and its permission dance) only applies where app management is supported.
    LaunchedEffect(Unit) {
        if (appManagementSupported && !notificationPermissionRequested) {
            notificationPermissionRequested = true
            val launched = uiPlatform.requestPostNotificationsPermission {
                startInitialCheckAfterAppListPermission()
            }
            if (!launched) startInitialCheckAfterAppListPermission()
        }
    }

    MainScreenBackHandler(mainPagerState, navigator, homeIndex, enabled = !searchExpanded)

    val openDetail: (MarketAppInfo) -> Unit = { app ->
        preloadManager.rememberPreview(app)
        // 搜索页可能给出 vivo 条目，详情要打对应源的接口
        navigator.push(Route.AppDetail(app.appId, app.packageName, app.displayName, source = app.source))
    }

    val pagerContent: @Composable (Modifier, Dp) -> Unit = { pagerModifier, bottomPadding ->
        HorizontalPager(
            modifier = pagerModifier,
            state = mainPagerState.pagerState,
            overscrollEffect = null,
            userScrollEnabled = false,
            verticalAlignment = Alignment.Top,
            key = { tabs.getOrNull(it) ?: it },
        ) { page ->
            when (tabs.getOrElse(page) { MainTab.Profile }) {
                MainTab.Games -> CategoryTab(
                    category = AppCategory.GAMES,
                    viewModel = categoryViewModel,
                    bottomPadding = bottomPadding,
                    onOpenDetail = openDetail,
                    onOpenDownloads = { navigator.push(Route.DownloadingApps) },
                    isCurrentPage = selectedPage == tabs.indexOf(MainTab.Games),
                    scrollToTopTrigger = scrollToTopTriggers[tabs.indexOf(MainTab.Games)].intValue,
                )

                MainTab.Apps -> CategoryTab(
                    category = AppCategory.APPS,
                    viewModel = categoryViewModel,
                    bottomPadding = bottomPadding,
                    onOpenDetail = openDetail,
                    onOpenDownloads = { navigator.push(Route.DownloadingApps) },
                    isCurrentPage = selectedPage == tabs.indexOf(MainTab.Apps),
                    scrollToTopTrigger = scrollToTopTriggers[tabs.indexOf(MainTab.Apps)].intValue,
                )

                MainTab.Profile -> ProfileTab(
                    updatesViewModel = updatesViewModel,
                    scrollToTopTrigger = scrollToTopTriggers[tabs.indexOf(MainTab.Profile)].intValue,
                    bottomPadding = bottomPadding,
                    appManagementSupported = appManagementSupported,
                    installationSupported = appManagementSupported,
                    onNavigateUpdates = { navigator.push(Route.AppUpdates) },
                    onNavigateSources = { navigator.push(Route.AppSources) },
                    onNavigateUpdateSettings = { navigator.push(Route.UpdateSettings) },
                    onNavigateInstaller = { navigator.push(Route.InstallerSettings) },
                    onNavigateInstalledApps = { navigator.push(Route.InstalledApps) },
                    onNavigateAppearance = { navigator.push(Route.ThemeSettings) },
                    onNavigateAbout = { navigator.push(Route.About) },
                    onNavigateDeviceProfile = { navigator.push(Route.DeviceProfile) },
                )
            }
        }
    }

    CompositionLocalProvider(LocalSearchBarTransition provides searchTransition) {
        Box(Modifier.fillMaxSize()) {
            if (isWideScreen) {
                val blurBackdrop = rememberBlurBackdrop()
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = searchBarAlpha.value }
                        .then(if (searchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                ) { _ ->
                    Box(Modifier.fillMaxSize()) {
                        if (preferencesInitialized) {
                            val railState = rememberGlassNavigationRailState(
                                initialExpanded = themePreferences.navRailExpanded.collectAsState().value,
                            )
                            LaunchedEffect(railState.expanded) {
                                themePreferences.setNavRailExpanded(railState.expanded)
                            }
                            val density = LocalDensity.current
                            pagerContent(
                                Modifier
                                    .fillMaxSize()
                                    .then(if (blurBackdrop != null) Modifier.layerBackdrop(blurBackdrop) else Modifier)
                                    // 按 morph progress 预留起始空间，避免展开面板遮挡内容；
                                    // rail 是覆盖层，自身处理安全区。
                                    .layout { measurable, constraints ->
                                        val inset = with(density) {
                                            ((GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth).toPx() * railState.progress)
                                        }.roundToInt()
                                        val maxChildWidth = (constraints.maxWidth - inset).coerceAtLeast(0)
                                        val placeable = measurable.measure(
                                            Constraints(
                                                minWidth = constraints.minWidth.coerceAtMost(maxChildWidth),
                                                maxWidth = maxChildWidth,
                                                minHeight = constraints.minHeight,
                                                maxHeight = constraints.maxHeight,
                                            ),
                                        )
                                        layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(inset, 0) }
                                    }
                                    // The rail already absorbed the start-side cutout/nav-bar insets; the end
                                    // side has no rail, so pad it here (and mark it consumed for descendants).
                                    .consumeWindowInsets(
                                        WindowInsets.displayCutout.union(WindowInsets.navigationBars)
                                            .only(WindowInsetsSides.Start),
                                    )
                                    .windowInsetsPadding(
                                        WindowInsets.systemBars.union(WindowInsets.displayCutout)
                                            .only(WindowInsetsSides.End),
                                    ),
                                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                            )
                            GlassNavigationRail(
                                items = tabs.map { tab ->
                                    GlassNavigationItem(
                                        icon = tabIconVector(tab),
                                        label = stringResource(tab.labelRes),
                                    )
                                },
                                secondaryItems = listOf(
                                    GlassNavigationItem(
                                        icon = MiuixIcons.Symbol.Search.toImageVector(),
                                        label = stringResource(R.string.nav_search),
                                    )
                                ),
                                selectedIndex = tabs.indexOf(tabs.getOrNull(mainPagerState.selectedPage))
                                    .coerceAtLeast(0),
                                onSelect = { index ->
                                    if (index < tabs.size) onTabClick(index) else openSearch()
                                },
                                backdrop = blurBackdrop,
                                state = railState,
                            )
                        } else {
                            pagerContent(
                                Modifier.fillMaxSize(),
                                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                            )
                        }
                    }
                }
            } else {
                val blurBackdrop = rememberBlurBackdrop()
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = searchBarAlpha.value }
                        .then(if (searchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.Horizontal),
                                )
                                .padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            GlassNavigationBar(
                                items = tabs.map { tab ->
                                    GlassNavigationItem(
                                        icon = tabIconVector(tab),
                                        label = stringResource(tab.labelRes),
                                    )
                                },
                                selectedIndex = tabs.indexOf(tabs.getOrNull(mainPagerState.selectedPage))
                                    .coerceAtLeast(0),
                                onSelect = { index -> onTabClick(index) },
                                backdrop = blurBackdrop,
                                modifier = Modifier.layout { measurable, constraints ->
                                    val actionWidth =
                                        (GlassNavigationBarDefaults.Height + GlassNavigationBarDefaults.ActionSpacing).roundToPx()
                                    val available = constraints.maxWidth - actionWidth +
                                            (10.dp * (tabs.size - 1) - 6.dp).roundToPx()
                                    val width = if (constraints.hasBoundedWidth && available > 400.dp.roundToPx()) {
                                        constraints.constrainWidth(344.dp.roundToPx() + actionWidth)
                                    } else {
                                        constraints.maxWidth
                                    }
                                    val placeable = measurable.measure(
                                        constraints.copy(minWidth = width, maxWidth = width),
                                    )
                                    layout(placeable.width, placeable.height) {
                                        placeable.placeRelative(0, 0)
                                    }
                                },
                                trailingAction = {
                                    TooltipBox(text = stringResource(R.string.nav_search)) {
                                        GlassIconButton(
                                            onClick = openSearch,
                                            backdrop = blurBackdrop,
                                            size = GlassNavigationBarDefaults.Height,
                                            shadow = GlassShadows.Float,
                                        ) {
                                            Icon(
                                                imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                                                contentDescription = stringResource(R.string.nav_search),
                                                tint = MiuixTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(28.dp),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    },
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (blurBackdrop != null) Modifier.layerBackdrop(blurBackdrop) else Modifier),
                    ) {
                        pagerContent(
                            Modifier.fillMaxSize(),
                            padding.calculateBottomPadding(),
                        )
                    }
                }
            }
            SearchOverlay(
                expanded = searchExpanded,
                onDismissRequest = { searchExpanded = false },
                viewModel = searchViewModel,
                bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                onOpenDetail = openDetail,
                modifier = if (isWideScreen) {
                    Modifier.padding(start = WideScreenRailClearance)
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
private fun tabIconVector(tab: MainTab): ImageVector = remember(tab) {
    when (tab) {
        MainTab.Games -> MiuixIcons.Symbol.GameConsole.toImageVector()
        MainTab.Apps -> MiuixIcons.Symbol.OuterScreenApps.toImageVector()
        MainTab.Profile -> MiuixIcons.Symbol.ContactsCircle.toImageVector()
    }
}

private val MainTab.labelRes
    get() = when (this) {
        MainTab.Games -> R.string.nav_games
        MainTab.Apps -> R.string.nav_apps
        MainTab.Profile -> R.string.nav_profile
    }

@Stable
class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return
        navJob?.cancel()
        selectedPage = targetIndex
        isNavigating = true
        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                pagerState.springAnimateToPage(targetIndex)
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) selectedPage = pagerState.currentPage
                }
            }
        }
    }

    /** 分頁集合變動後直接跳到目標頁（無動畫），並重設選中狀態。 */
    suspend fun jumpToPage(targetIndex: Int) {
        navJob?.cancel()
        isNavigating = false
        val index = targetIndex.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
        selectedPage = index
        pagerState.scrollToPage(index)
    }

    /** Sync [selectedPage] to the pager after a manual swipe (when not animating a tab tap). */
    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) selectedPage =
            pagerState.currentPage
    }
}

private suspend fun PagerState.springAnimateToPage(target: Int) {
    if (target !in 0 until pageCount) return
    var shouldSnapToTarget = false
    scroll(MutatePriority.UserInput) {
        val pageSize = layoutInfo.pageSize + layoutInfo.pageSpacing
        val distance = target - currentPage - currentPageOffsetFraction
        val scrollPixels = distance * pageSize
        if (abs(scrollPixels) <= 0.5f) return@scroll

        var consumedScroll = 0f
        var skipScroll = false
        Animatable(0f).animateTo(
            targetValue = scrollPixels,
            animationSpec = PagerNavigationSpringSpec,
        ) {
            if (skipScroll) return@animateTo

            val delta = value - consumedScroll
            if (abs(delta) > 0.5f) {
                val consumed = scrollBy(delta)
                consumedScroll += consumed
                if (abs(delta - consumed) > 0.1f) {
                    shouldSnapToTarget = true
                    skipScroll = true
                }
            } else {
                consumedScroll = value
            }

            if (abs(velocity) < 0.1f && abs(scrollPixels - consumedScroll) < 1.0f) {
                skipScroll = true
            }
        }

        val remaining = scrollPixels - consumedScroll
        if (abs(remaining) > 0.5f) {
            scrollBy(remaining)
        }
    }

    if (shouldSnapToTarget || currentPage != target) {
        scrollToPage(target)
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): MainPagerState =
    remember(pagerState, coroutineScope) { MainPagerState(pagerState, coroutineScope) }

@Composable
private fun MainScreenBackHandler(
    mainState: MainPagerState,
    navigator: Navigator,
    homeIndex: Int,
    enabled: Boolean = true,
) {
    val isPagerBackHandlerEnabled by remember(homeIndex, enabled) {
        derivedStateOf {
            enabled &&
                    navigator.current() is Route.Main &&
                    navigator.backStackSize() == 1 &&
                    mainState.selectedPage != homeIndex
        }
    }
    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = isPagerBackHandlerEnabled,
        onBackCompleted = { mainState.animateToPage(homeIndex) },
    )
}





