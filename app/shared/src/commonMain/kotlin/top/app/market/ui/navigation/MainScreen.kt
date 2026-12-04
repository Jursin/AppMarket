package top.app.market.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.market.AppCategory
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.preference.HomePage
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.nav_apps
import top.app.market.resources.nav_games
import top.app.market.resources.nav_search
import top.app.market.resources.nav_settings
import top.app.market.resources.nav_updates
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.screen.CategoryTab
import top.app.market.ui.screen.SearchTab
import top.app.market.ui.screen.SettingsTab
import top.app.market.ui.screen.UpdatesTab
import top.app.market.ui.theme.LocalEnableNavigationBadge
import top.app.market.ui.util.rememberIsWideScreen
import top.app.market.viewmodel.CategoryViewModel
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.SearchViewModel
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.GameConsole
import top.yukonga.miuix.kmp.icon.symbol.OuterScreenApps
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt

// 主页签集合按平台能力裁剪：桌面端（无法扫描已装应用 / 安装）不含「更新」。
private enum class MainTab { Games, Apps, Updates, Search, Settings }

@Composable
fun MainPage(
    navigator: Navigator,
    updatesViewModel: UpdatesViewModel,
    searchViewModel: SearchViewModel,
    installerSettingsViewModel: InstallerSettingsViewModel,
    categoryViewModel: CategoryViewModel,
    pendingSearchKeyword: String? = null,
    onPendingSearchConsumed: () -> Unit = {},
) {
    val uiPlatform = koinInject<UiPlatform>()
    val themePreferences = koinInject<ThemePreferencesRepository>()
    val preferencesInitialized by themePreferences.initialized.collectAsStateWithLifecycle()
    val updatesState by updatesViewModel.uiState.collectAsStateWithLifecycle()
    val enabledTabs by themePreferences.enabledTabs.collectAsStateWithLifecycle()
    val appManagementSupported = uiPlatform.packageInstallationSupported
    val tabs = remember(appManagementSupported, enabledTabs) {
        buildList {
            if ("games" in enabledTabs) add(MainTab.Games)
            if ("apps" in enabledTabs) add(MainTab.Apps)
            if (appManagementSupported && "updates" in enabledTabs) add(MainTab.Updates)
            if ("search" in enabledTabs) add(MainTab.Search)
            add(MainTab.Settings)
        }.ifEmpty {
            listOf(MainTab.Settings)
        }
    }
    val searchPage = tabs.indexOf(MainTab.Search)
    fun homeIndexOf(page: HomePage): Int =
        tabs.indexOf(page.toTab()).takeIf { it >= 0 } ?: 0

    // Initial page reads the seeded value once (no launch jump); reactive for the Back target.
    val homePage by updatesViewModel.homePage.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(
        initialPage = homeIndexOf(updatesViewModel.homePage.collectAsState().value),
        pageCount = { tabs.size },
    )
    val mainPagerState = rememberMainPagerState(pagerState)
    val selectedPage = mainPagerState.selectedPage
    val isWideScreen = rememberIsWideScreen()
    var notificationPermissionRequested by remember { mutableStateOf(false) }
    var searchFocusRequestId by remember { mutableIntStateOf(0) }
    val onSearchTabClick = {
        if (searchPage >= 0) {
            if (selectedPage == searchPage && !mainPagerState.isNavigating) {
                searchFocusRequestId += 1
            } else {
                mainPagerState.animateToPage(searchPage)
            }
        }
    }
    val onTabClick: (Int, MainTab) -> Unit = { index, tab ->
        if (tab == MainTab.Search) onSearchTabClick() else mainPagerState.animateToPage(index)
    }
    val startInitialCheckAfterAppListPermission = {
        val launched = uiPlatform.requestInstalledAppsPermission {
            updatesViewModel.startInitialCheck()
        }
        if (!launched) updatesViewModel.startInitialCheck()
    }

    // 分頁集合變動（設定裡開關底欄項目）：按「分頁身份」而非索引保留選中項，
    // 被關掉的就退回首頁，避免 selectedPage 與 pager 錯位。
    var lastTabs by remember { mutableStateOf(tabs) }
    LaunchedEffect(tabs) {
        val previous = lastTabs
        if (previous == tabs) return@LaunchedEffect
        lastTabs = tabs
        val keptTab = previous.getOrNull(mainPagerState.selectedPage)
        val target = tabs.indexOf(keptTab).takeIf { it >= 0 } ?: homeIndexOf(homePage)
        mainPagerState.jumpToPage(target)
    }

    LaunchedEffect(pendingSearchKeyword) {
        val keyword = pendingSearchKeyword ?: return@LaunchedEffect
        if (searchPage >= 0) {
            mainPagerState.animateToPage(searchPage)
            if (keyword.isNotEmpty()) searchViewModel.searchWith(keyword) else searchFocusRequestId += 1
        }
        onPendingSearchConsumed()
    }

    // Keep selectedPage (nav-bar highlight + per-tab gating) in sync when the user swipes the pager,
    // not just when a tab is tapped (animateToPage).
    LaunchedEffect(mainPagerState.pagerState.currentPage) {
        mainPagerState.syncPage()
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

    MainScreenBackHandler(mainPagerState, navigator, homeIndexOf(homePage))

    val openDetail: (MarketAppInfo) -> Unit = { app ->
        // 搜索页可能给出 vivo 条目，详情要打对应源的接口
        navigator.push(Route.AppDetail(app.appId, app.packageName, app.displayName, source = app.source))
    }

    val pagerContent: @Composable (Modifier, Dp) -> Unit = { pagerModifier, bottomPadding ->
        HorizontalPager(
            modifier = pagerModifier,
            state = mainPagerState.pagerState,
            overscrollEffect = null,
            verticalAlignment = Alignment.Top,
            key = { tabs.getOrNull(it) ?: it },
        ) { page ->
            when (tabs.getOrElse(page) { MainTab.Settings }) {
                MainTab.Games -> CategoryTab(
                    category = AppCategory.GAMES,
                    viewModel = categoryViewModel,
                    bottomPadding = bottomPadding,
                    onOpenDetail = openDetail,
                    isCurrentPage = selectedPage == tabs.indexOf(MainTab.Games),
                )

                MainTab.Apps -> CategoryTab(
                    category = AppCategory.APPS,
                    viewModel = categoryViewModel,
                    bottomPadding = bottomPadding,
                    onOpenDetail = openDetail,
                    isCurrentPage = selectedPage == tabs.indexOf(MainTab.Apps),
                )

                MainTab.Updates -> UpdatesTab(
                    viewModel = updatesViewModel,
                    bottomPadding = bottomPadding,
                    onOpenDetail = openDetail,
                )

                MainTab.Search -> SearchTab(
                    viewModel = searchViewModel,
                    bottomPadding = bottomPadding,
                    onOpenDetail = openDetail,
                    isCurrentPage = selectedPage == searchPage,
                    focusRequestId = searchFocusRequestId,
                )

                MainTab.Settings -> SettingsTab(
                    updatesViewModel = updatesViewModel,
                    installerSettingsViewModel = installerSettingsViewModel,
                    bottomPadding = bottomPadding,
                    appManagementSupported = appManagementSupported,
                    onNavigateDeviceProfile = { navigator.push(Route.DeviceProfile) },
                    onNavigateInstaller = { navigator.push(Route.InstallerSettings) },
                    onNavigateIgnored = { navigator.push(Route.IgnoredApps) },
                    onNavigateUpdateHistory = { navigator.push(Route.UpdateHistory) },
                    onNavigateDownloadingApps = { navigator.push(Route.DownloadingApps) },
                    onNavigateAbout = { navigator.push(Route.About) },
                    onNavigateTheme = { navigator.push(Route.ThemeSettings) },
                )
            }
        }
    }

    if (isWideScreen) {
        val blurBackdrop = rememberBlurBackdrop()
        Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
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
                                badge = navigationBadge(tab, updatesState.updates.size),
                            )
                        },
                        selectedIndex = mainPagerState.selectedPage.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
                        onSelect = { index -> onTabClick(index, tabs[index]) },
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
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                GlassNavigationBar(
                    items = tabs.map { tab ->
                        GlassNavigationItem(
                            icon = tabIconVector(tab),
                            label = stringResource(tab.labelRes),
                            badge = navigationBadge(tab, updatesState.updates.size),
                        )
                    },
                    selectedIndex = mainPagerState.selectedPage.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
                    onSelect = { index -> onTabClick(index, tabs[index]) },
                    backdrop = blurBackdrop,
                )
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
}

private fun HomePage.toTab(): MainTab = when (this) {
    HomePage.UPDATES -> MainTab.Updates
    HomePage.SEARCH -> MainTab.Search
}

@Composable
private fun tabIconVector(tab: MainTab): ImageVector = remember(tab) {
    when (tab) {
        MainTab.Games -> MiuixIcons.Symbol.GameConsole.toImageVector()
        MainTab.Apps -> MiuixIcons.Symbol.OuterScreenApps.toImageVector()
        MainTab.Updates -> MiuixIcons.Symbol.Update.toImageVector()
        MainTab.Search -> MiuixIcons.Symbol.Search.toImageVector()
        MainTab.Settings -> MiuixIcons.Symbol.Settings.toImageVector()
    }
}

private val MainTab.labelRes
    get() = when (this) {
        MainTab.Games -> Res.string.nav_games
        MainTab.Apps -> Res.string.nav_apps
        MainTab.Updates -> Res.string.nav_updates
        MainTab.Search -> Res.string.nav_search
        MainTab.Settings -> Res.string.nav_settings
    }

@Composable
private fun navigationBadge(
    tab: MainTab,
    updateCount: Int,
): (@Composable () -> Unit)? {
    if (!LocalEnableNavigationBadge.current || tab != MainTab.Updates || updateCount <= 0) return null
    return {
        Badge {
            Text(updateCount.toString())
        }
    }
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
) {
    val isPagerBackHandlerEnabled by remember(homeIndex) {
        derivedStateOf {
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





