package top.app.market.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketLink
import top.app.market.domain.model.update.IgnoredUpdate
import top.app.market.platform.UiPlatform
import top.app.market.ui.screen.AboutScreen
import top.app.market.ui.screen.AppDetailScreen
import top.app.market.ui.screen.AppSourcesScreen
import top.app.market.ui.screen.DeviceProfileScreen
import top.app.market.ui.screen.DownloadingAppsScreen
import top.app.market.ui.screen.HistoricalVersionsScreen
import top.app.market.ui.screen.IgnoredAppsScreen
import top.app.market.ui.screen.InstalledAppsScreen
import top.app.market.ui.screen.InstallHistoryScreen
import top.app.market.ui.screen.InstallerSettingsScreen
import top.app.market.ui.screen.LicenseScreen
import top.app.market.ui.screen.ThemeSettingsScreen
import top.app.market.ui.screen.UpdateHistoryScreen
import top.app.market.ui.screen.UpdateSettingsScreen
import top.app.market.ui.screen.UpdatesScreen
import top.app.market.viewmodel.AppDetailViewModel
import top.app.market.viewmodel.AppUpdateViewModel
import top.app.market.viewmodel.CategoryViewModel
import top.app.market.viewmodel.DeviceProfileViewModel
import top.app.market.viewmodel.DownloadingAppsViewModel
import top.app.market.viewmodel.HistoricalVersionsViewModel
import top.app.market.viewmodel.IgnoredAppsViewModel
import top.app.market.viewmodel.InstallHistoryViewModel
import top.app.market.viewmodel.InstalledAppsViewModel
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.SearchViewModel
import top.app.market.viewmodel.ThemeSettingsViewModel
import top.app.market.viewmodel.UpdateHistoryViewModel
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
private fun PredictiveBackInterceptor(
    intercept: Boolean,
    onBack: () -> Unit,
) {
    val state = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = state,
        isBackEnabled = intercept,
        onBackCompleted = onBack,
    )
}

@Composable
fun AppNavigation(
    appUpdateViewModel: AppUpdateViewModel,
    predictiveBackEnabled: Boolean = true,
    externalDetailLink: MarketLink? = null,
    externalDetailQuery: String? = null,
    onExternalDetailConsumed: (MarketLink) -> Unit = {},
    externalSearchKeyword: String? = null,
    onExternalSearchConsumed: (String) -> Unit = {},
    externalOpenDownloads: Boolean = false,
    onExternalDownloadsConsumed: () -> Unit = {},
    externalOpenUpdates: Boolean = false,
    onExternalUpdatesConsumed: () -> Unit = {},
) {
    val backStack = rememberNavBackStack<Route>(Route.Main)
    val navigator = remember { Navigator(backStack) }
    var pendingSearchKeyword by remember { mutableStateOf<String?>(null) }

    val preloadManager = koinInject<AppDetailPreloadManager>()
    val updatesViewModel = koinViewModel<UpdatesViewModel>()
    val searchViewModel = koinViewModel<SearchViewModel>()
    val installerSettingsViewModel = koinViewModel<InstallerSettingsViewModel>()
    val categoryViewModel = koinViewModel<CategoryViewModel>()
    val interceptPredictiveBack = !predictiveBackEnabled && backStack.size > 1

    LaunchedEffect(externalDetailLink, externalDetailQuery) {
        val link = externalDetailLink ?: return@LaunchedEffect
        navigator.openMarketLink(link, externalDetailQuery)
        onExternalDetailConsumed(link)
    }

    // 外部搜索链接：先回主页面，再交由主页面切页执行
    LaunchedEffect(externalSearchKeyword) {
        val keyword = externalSearchKeyword ?: return@LaunchedEffect
        navigator.popUntil { it is Route.Main }
        pendingSearchKeyword = keyword
        onExternalSearchConsumed(keyword)
    }

    LaunchedEffect(externalOpenDownloads) {
        if (!externalOpenDownloads) return@LaunchedEffect
        if (navigator.current() != Route.DownloadingApps) {
            navigator.push(Route.DownloadingApps)
        }
        onExternalDownloadsConsumed()
    }

    LaunchedEffect(externalOpenUpdates) {
        if (!externalOpenUpdates) return@LaunchedEffect
        if (navigator.current() != Route.AppUpdates) {
            navigator.push(Route.AppUpdates)
        }
        onExternalUpdatesConsumed()
    }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        NavDisplay(
            backStack = backStack,
            onBack = { navigator.pop() },
            effects = NavDisplayEffects(
                enableCornerClip = true,
                cornerClipRadius = rememberNavSystemCornerRadius(),
                dimAmount = 0.5f,
                backdropColor = MiuixTheme.colorScheme.surface,
            ),
        ) {
            entry<Route.Main> {
                MainPage(
                    navigator = navigator,
                    updatesViewModel = updatesViewModel,
                    searchViewModel = searchViewModel,
                    categoryViewModel = categoryViewModel,
                    pendingSearchKeyword = pendingSearchKeyword,
                    onPendingSearchConsumed = { pendingSearchKeyword = null },
                )
            }
            entry<Route.AppDetail> { route ->
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<AppDetailViewModel>()
                AppDetailScreen(
                    viewModel = vm,
                    appId = route.appId,
                    packageName = route.packageName,
                    externalQuery = route.externalQuery,
                    source = route.source,
                    onOpenDetail = {
                        preloadManager.rememberPreview(it)
                        navigator.push(
                            Route.AppDetail(
                                it.appId,
                                it.packageName,
                                it.displayName,
                                source = it.source,
                            )
                        )
                    },
                    onOpenHistory = { app ->
                        navigator.push(
                            Route.HistoricalVersions(
                                appId = if (app.source == AppSource.WANDOUJIA) app.appId else 0L,
                                packageName = app.packageName,
                                displayName = app.displayName,
                            )
                        )
                    },
                    onOpenDownloads = { navigator.push(Route.DownloadingApps) },
                    onBack = { navigator.pop() },
                )
            }
            entry<Route.HistoricalVersions> { route ->
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<HistoricalVersionsViewModel>()
                HistoricalVersionsScreen(
                    viewModel = vm,
                    appId = route.appId,
                    packageName = route.packageName,
                    onBack = { navigator.pop() },
                )
            }
            entry<Route.DeviceProfile>(transition = NavTransitions.Expansion) {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<DeviceProfileViewModel>()
                DeviceProfileScreen(vm, onBack = { navigator.pop() })
            }
            entry<Route.IgnoredApps> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<IgnoredAppsViewModel>()
                IgnoredAppsScreen(
                    viewModel = vm,
                    onOpenDetail = {
                        val activeSource = updatesViewModel.updateSource.value
                        navigator.push(ignoredDetailRoute(it, activeSource))
                    },
                    onBack = { navigator.pop() },
                )
            }
            entry<Route.UpdateHistory> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<UpdateHistoryViewModel>()
                UpdateHistoryScreen(
                    viewModel = vm,
                    onOpenDetail = {
                        navigator.push(
                            Route.AppDetail(
                                it.appId,
                                it.packageName,
                                it.displayName,
                                source = it.source ?: updatesViewModel.updateSource.value,
                            )
                        )
                    },
                    onBack = { navigator.pop() },
                )
            }
            entry<Route.InstallHistory> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<InstallHistoryViewModel>()
                InstallHistoryScreen(
                    viewModel = vm,
                    onOpenDetail = {
                        navigator.push(
                            Route.AppDetail(
                                it.appId,
                                it.packageName,
                                it.displayName,
                                source = it.source ?: updatesViewModel.updateSource.value,
                            )
                        )
                    },
                    onBack = { navigator.pop() },
                )
            }
            entry<Route.DownloadingApps> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<DownloadingAppsViewModel>()
                DownloadingAppsScreen(
                    viewModel = vm,
                    onOpenDetail = {
                        val source = it.source
                            ?: updatesViewModel.searchSources.value.firstOrNull()
                            ?: AppSource.Default.first()
                        navigator.push(
                            Route.AppDetail(
                                it.appId,
                                it.packageName,
                                it.displayName,
                                source = source,
                            )
                        )
                    },
                    onBack = { navigator.pop() },
                )
            }
            entry<Route.AppUpdates> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                UpdatesScreen(
                    viewModel = updatesViewModel,
                    onBack = { navigator.pop() },
                    onNavigateIgnored = { navigator.push(Route.IgnoredApps) },
                    onNavigateUpdateHistory = { navigator.push(Route.UpdateHistory) },
                    onOpenDownloads = { navigator.push(Route.DownloadingApps) },
                    onOpenDetail = {
                        preloadManager.rememberPreview(it)
                        navigator.push(
                            Route.AppDetail(
                                it.appId,
                                it.packageName,
                                it.displayName,
                                source = it.source,
                            )
                        )
                    },
                )
            }
            entry<Route.AppSources> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                AppSourcesScreen(
                    viewModel = updatesViewModel,
                    onBack = { navigator.pop() },
                    appManagementSupported = koinInject<UiPlatform>().packageInstallationSupported,
                )
            }
            entry<Route.UpdateSettings> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                UpdateSettingsScreen(
                    updatesViewModel = updatesViewModel,
                    installerSettingsViewModel = installerSettingsViewModel,
                    onBack = { navigator.pop() },
                )
            }
            entry<Route.InstallerSettings> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                InstallerSettingsScreen(installerSettingsViewModel, onBack = { navigator.pop() })
            }
            entry<Route.InstalledApps> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<InstalledAppsViewModel>()
                InstalledAppsScreen(
                    viewModel = vm,
                    onOpenDetail = { pkg, source -> navigator.openInstalledPackageDetail(pkg, source) },
                    onBack = { navigator.pop() },
                )
            }
            entry<Route.About> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val uriHandler = LocalUriHandler.current
                AboutScreen(
                    updateViewModel = appUpdateViewModel,
                    onBack = { navigator.pop() },
                    onOpenUrl = { uriHandler.openUri(it) },
                    onOpenLicenses = { navigator.push(Route.License) },
                )
            }
            entry<Route.License> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                LicenseScreen(onBack = { navigator.pop() })
            }
            entry<Route.ThemeSettings> {
                PredictiveBackInterceptor(interceptPredictiveBack, onBack = { navigator.pop() })
                val vm = koinViewModel<ThemeSettingsViewModel>()
                ThemeSettingsScreen(vm, onBack = { navigator.pop() })
            }
        }
    }
}

internal fun ignoredDetailRoute(entry: IgnoredUpdate, activeSource: AppSource): Route.AppDetail {
    val sameSource = entry.source == activeSource
    return Route.AppDetail(
        appId = if (sameSource) entry.appId else 0L,
        packageName = entry.packageName,
        displayName = entry.displayName,
        externalQuery = if (sameSource) null else "id=${entry.packageName}",
        source = activeSource,
    )
}

internal fun Navigator.openMarketLink(link: MarketLink, xiaomiQuery: String? = null) {
    if (link.packageName.isBlank() && link.storeAppId <= 0L) return
    val source = link.source?.takeIf { it in PackageResolvableSources } ?: AppSource.XIAOMI
    val target = Route.AppDetail(
        appId = link.storeAppId,
        packageName = link.packageName,
        displayName = link.packageName,
        externalQuery = if (source == AppSource.XIAOMI) xiaomiQuery ?: "id=${link.packageName}" else null,
        source = source,
    )
    if (current() != target) push(target)
}

/** 仅凭包名即可加载详情的来源（已用真实请求验证）。 */
private val PackageResolvableSources = setOf(
    AppSource.XIAOMI,
    AppSource.HUAWEI,
    AppSource.HONOR,
    AppSource.TAPTAP,
    AppSource.COOLAPK,
)

internal fun Navigator.openInstalledPackageDetail(
    pkg: top.app.market.domain.model.installed.InstalledPackage,
    preferredSource: AppSource,
) {
    val source = preferredSource.takeIf { it in PackageResolvableSources } ?: AppSource.XIAOMI
    val target = Route.AppDetail(
        appId = 0L,
        packageName = pkg.packageName,
        displayName = pkg.displayName.ifBlank { pkg.packageName },
        externalQuery = if (source == AppSource.XIAOMI) "id=${pkg.packageName}" else null,
        source = source,
    )
    if (current() != target) push(target)
}
