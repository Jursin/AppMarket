package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppSource
import top.app.market.platform.UiPlatform
import top.app.market.platform.installedAppIconUri
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.component.glass.MarketSearchOverlay
import top.app.market.ui.component.glass.MarketSearchOverlayDefaults
import top.app.market.ui.theme.LocalEnableBlur
import top.app.market.ui.util.formatSize
import top.app.market.viewmodel.InstalledAppType
import top.app.market.viewmodel.InstalledAppsViewModel
import top.app.market.viewmodel.InstalledSortMode
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassSecondaryPopup
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private enum class InstalledAppsContent { Loading, PermissionRequired, Error, List }

@Composable
fun InstalledAppsScreen(
    viewModel: InstalledAppsViewModel,
    onOpenDetail: (InstalledPackage, AppSource) -> Unit,
    onBack: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var searchOverlayExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val copyValue: (String, String) -> Unit = { value, toast ->
        if (uiPlatform.copyToClipboard(value)) uiPlatform.showToast(toast)
    }
    val topBarMoreAnchor = rememberGlassPopupAnchor()
    var topBarMoreMenu by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    var sortMenuBounds by remember { mutableStateOf(Rect.Zero) }
    var primaryPopupWidth by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val enableBlur = LocalEnableBlur.current
    // 页面级 backdrop：popup 提升到根级 Box（MarketScaffold 之外）渲染，必须用它而非局部 CompositionLocal，
    // 否则 popup 拿到 null backdrop → 材质透明、顶栏玻璃状态异常。
    val glassBackdrop = rememberBlurBackdrop()
    // GlassSegmentedTabRow 的 backdrop 参数不可空；关闭模糊时仍保留控件本体，只是不采样材质。
    val fallbackTabBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val tabBackdrop = glassBackdrop ?: fallbackTabBackdrop

    val searchBarSpace = MarketSearchOverlayDefaults.BarHeight +
        MarketSearchOverlayDefaults.VerticalPadding * 2
    val searchContentPadding = PaddingValues(
        start = MarketSearchOverlayDefaults.HorizontalPadding,
        end = MarketSearchOverlayDefaults.HorizontalPadding,
        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + searchBarSpace + 12.dp,
        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + PageVerticalPadding,
    )

    // 搜索词只属于浮层：进入页面时清空 ViewModel 的过滤条件，避免上一次残留状态影响主列表。
    LaunchedEffect(Unit) { viewModel.setQuery("") }
    // 进入页面或从后台回到前台时绕过缓存重新枚举已安装应用
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.reload(showLoading = false, fresh = true) }

    val searchResults = remember(searchQuery, state.apps) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            state.apps.filter { pkg ->
                pkg.displayName.contains(trimmed, ignoreCase = true) ||
                    pkg.packageName.contains(trimmed, ignoreCase = true)
            }
        }
    }

    LaunchedEffect(topBarMoreMenu) {
        if (!topBarMoreMenu) sortMenu = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MarketScaffold(
            title = stringResource(R.string.installed_apps),
            onBack = onBack,
            backdrop = glassBackdrop,
            actions = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TooltipBox(text = stringResource(R.string.search_hint)) {
                        GlassIconButton(
                            onClick = {
                                searchQuery = ""
                                searchOverlayExpanded = true
                                sortMenu = false
                                topBarMoreMenu = false
                            },
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                                contentDescription = stringResource(R.string.search_hint),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    TooltipBox(text = stringResource(R.string.more_options)) {
                        GlassIconButton(
                            onClick = { topBarMoreMenu = true },
                            modifier = Modifier.glassPopupAnchor(topBarMoreAnchor, cornerRadius = 100.dp),
                        ) {
                            Icon(
                                imageVector = remember { MiuixIcons.Symbol.More.toImageVector() },
                                contentDescription = stringResource(R.string.more_options),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp).glassPopupAnchorContent(topBarMoreAnchor),
                            )
                        }
                    }
                }
            },
            bottomContent = {
                GlassSegmentedTabRow(
                    tabs = listOf(
                        stringResource(R.string.installed_apps_user_apps),
                        stringResource(R.string.installed_apps_system_apps),
                    ),
                    selectedIndex = if (state.appType == InstalledAppType.USER) 0 else 1,
                    onSelect = { index ->
                        viewModel.setAppType(
                            if (index == 0) InstalledAppType.USER else InstalledAppType.SYSTEM,
                        )
                    },
                    backdrop = tabBackdrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 6.dp, bottom = 12.dp),
                    surfaceAlpha = if (glassBackdrop == null) 0f else 1f,
                )
            },
        ) { innerPadding, backdropModifier, scrollBehavior ->
            val layoutDirection = LocalLayoutDirection.current
            val contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
            )
            val contentState = when {
                state.loading -> InstalledAppsContent.Loading
                state.appListPermissionRequired -> InstalledAppsContent.PermissionRequired
                state.loadFailed -> InstalledAppsContent.Error
                else -> InstalledAppsContent.List
            }
            Crossfade(
                targetState = contentState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface)
                    .then(backdropModifier),
                label = "installed-apps",
            ) { target ->
                when (target) {
                    InstalledAppsContent.Loading -> LoadingBox(Modifier.fillMaxSize().padding(contentPadding))
                    InstalledAppsContent.PermissionRequired -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding)
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.app_list_permission_required),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            style = MiuixTheme.textStyles.main,
                        )
                        Text(
                            text = stringResource(R.string.app_list_permission_refresh_hint),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            style = MiuixTheme.textStyles.body2,
                        )
                        AppButton(
                            text = stringResource(R.string.go_to_settings),
                            onClick = { uiPlatform.openAppSettings() },
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 100.dp,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        )
                        AppButton(
                            text = stringResource(R.string.retry),
                            onClick = { viewModel.reload() },
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 100.dp,
                        )
                    }

                    InstalledAppsContent.Error -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding)
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.update_check_failed),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            style = MiuixTheme.textStyles.main,
                        )
                        AppButton(
                            text = stringResource(R.string.retry),
                            onClick = { viewModel.reload() },
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 100.dp,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        )
                    }

                    // 切换应用类型/排序条件时重建列表，直接显示结果而不是逐项插入。
                    InstalledAppsContent.List -> key(
                        state.appType,
                        state.sortMode,
                        state.reverseOrder,
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .scrollEndHaptic()
                                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                                .nestedScroll(scrollBehavior.nestedScrollConnection),
                            contentPadding = contentPadding,
                        ) {
                            if (state.apps.isEmpty()) {
                                item(key = "empty") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 72.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.installed_apps_empty),
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            style = MiuixTheme.textStyles.main,
                                        )
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = state.apps,
                                    key = { _, pkg -> pkg.packageName },
                                ) { index, pkg ->
                                    CardSegmentContainer(
                                        isFirst = index == 0,
                                        isLast = index == state.apps.lastIndex,
                                    ) {
                                        InstalledAppRow(
                                            pkg = pkg,
                                            onClick = { onOpenDetail(pkg, state.preferredSource) },
                                            onCopy = copyValue,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        MarketSearchOverlay(
            expanded = searchOverlayExpanded,
            query = searchQuery,
            onDismissRequest = {
                searchOverlayExpanded = false
                searchQuery = ""
            },
            label = stringResource(R.string.installed_apps_search_hint),
            blurEnabled = enableBlur,
            searchIcon = MiuixIcons.Symbol.Search.toImageVector(),
            closeIcon = MiuixIcons.Symbol.Close1.toImageVector(),
        ) { query ->
            LaunchedEffect(query) { searchQuery = query }
            InstalledSearchResults(
                query = query,
                apps = searchResults,
                contentPadding = searchContentPadding,
                onOpenDetail = { pkg ->
                    searchOverlayExpanded = false
                    onOpenDetail(pkg, state.preferredSource)
                },
                onCopy = copyValue,
            )
        }

        // 常驻挂载 + show 参数控制：条件挂载会跳过转场动画，且销毁时会清理共享 anchor 的玻璃材质状态。
        InstalledTopBarMenuPopup(
            show = topBarMoreMenu,
            onDismissRequest = {
                if (sortMenu) sortMenu = false else topBarMoreMenu = false
            },
            anchor = topBarMoreAnchor,
            backdrop = glassBackdrop,
            stacked = sortMenu,
            sortMode = state.sortMode,
            reverseOrder = state.reverseOrder,
            onToggleReverseOrder = { viewModel.setReverseOrder(!state.reverseOrder) },
            onOpenSortMenu = { bounds ->
                sortMenuBounds = bounds
                sortMenu = true
            },
            onMeasured = { size ->
                primaryPopupWidth = with(density) { size.width.toDp() }
            },
        )
        InstalledSortPopup(
            show = sortMenu,
            onDismissRequest = { sortMenu = false },
            anchorBounds = sortMenuBounds,
            backdrop = glassBackdrop,
            materialAnchor = topBarMoreAnchor,
            sizing = if (primaryPopupWidth == 0.dp) {
                GlassPopupSizing()
            } else {
                GlassPopupSizing(minWidth = primaryPopupWidth)
            },
            sortMode = state.sortMode,
            onSortModeChange = { mode ->
                viewModel.setSortMode(mode)
                sortMenu = false
                topBarMoreMenu = false
            },
        )
    }
}

@Composable
private fun InstalledSearchResults(
    query: String,
    apps: List<InstalledPackage>,
    contentPadding: PaddingValues,
    onOpenDetail: (InstalledPackage) -> Unit,
    onCopy: (String, String) -> Unit,
) {
    if (query.isBlank()) return
    if (apps.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Text(
                text = stringResource(R.string.installed_apps_empty),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.main,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollVertical(),
        contentPadding = contentPadding,
    ) {
        itemsIndexed(
            items = apps,
            key = { _, pkg -> pkg.packageName },
        ) { index, pkg ->
            CardSegmentContainer(
                isFirst = index == 0,
                isLast = index == apps.lastIndex,
                horizontalPadding = 0.dp,
            ) {
                InstalledAppRow(
                    pkg = pkg,
                    onClick = { onOpenDetail(pkg) },
                    onCopy = onCopy,
                )
            }
        }
    }
}

/** 顶栏 ⋮ 菜单：常驻组合、由 [show] 控制显隐，保证转场动画与 anchor 玻璃状态稳定。 */
@Composable
private fun BoxScope.InstalledTopBarMenuPopup(
    show: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    stacked: Boolean,
    sortMode: InstalledSortMode,
    reverseOrder: Boolean,
    onToggleReverseOrder: () -> Unit,
    onOpenSortMenu: (Rect) -> Unit,
    onMeasured: (Size) -> Unit,
) {
    var sortRowBounds by remember { mutableStateOf(Rect.Zero) }
    GlassTransformPopup(
        show = show,
        onDismissRequest = onDismissRequest,
        anchor = anchor,
        backdrop = backdrop,
        stacked = stacked,
        onMeasured = onMeasured,
        anchorContent = {
            Icon(
                imageVector = remember { MiuixIcons.Symbol.More.toImageVector() },
                contentDescription = stringResource(R.string.more_options),
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        },
    ) {
        GlassPopupItem(
            text = stringResource(R.string.installed_apps_sort_by),
            summary = sortMode.label(),
            showArrow = true,
            arrowRotation = { -90f },
            modifier = Modifier.onGloballyPositioned { sortRowBounds = it.boundsInWindow() },
            onClick = { onOpenSortMenu(sortRowBounds) },
        )
        GlassPopupItem(
            text = stringResource(R.string.installed_apps_reverse_order),
            selected = reverseOrder,
            onClick = onToggleReverseOrder,
        )
    }
}

/** 排序方式二级菜单：从主菜单行展开，返回时回到主菜单。 */
@Composable
private fun BoxScope.InstalledSortPopup(
    show: Boolean,
    onDismissRequest: () -> Unit,
    anchorBounds: Rect,
    backdrop: Backdrop?,
    materialAnchor: GlassPopupAnchor,
    sizing: GlassPopupSizing,
    sortMode: InstalledSortMode,
    onSortModeChange: (InstalledSortMode) -> Unit,
) {
    GlassSecondaryPopup(
        show = show,
        onDismissRequest = onDismissRequest,
        anchorBounds = anchorBounds,
        backdrop = backdrop,
        materialAnchor = materialAnchor,
        sizing = sizing,
    ) {
        GlassPopupItem(
            text = stringResource(R.string.installed_apps_sort_by),
            onClick = onDismissRequest,
            showArrow = true,
            arrowRotation = { -90f },
        )
        InstalledSortMode.entries.forEach { mode ->
            GlassPopupItem(
                text = mode.label(),
                selected = mode == sortMode,
                onClick = { onSortModeChange(mode) },
            )
        }
    }
}

@Composable
private fun InstalledSortMode.label(): String = stringResource(
    when (this) {
        InstalledSortMode.NAME -> R.string.installed_apps_sort_name
        InstalledSortMode.PACKAGE -> R.string.installed_apps_sort_package
        InstalledSortMode.APK_SIZE -> R.string.installed_apps_sort_size
        InstalledSortMode.FIRST_INSTALL_TIME -> R.string.installed_apps_sort_first_install
        InstalledSortMode.LAST_UPDATE_TIME -> R.string.installed_apps_sort_last_update
    },
)

@Composable
private fun InstalledAppRow(
    pkg: InstalledPackage,
    onClick: () -> Unit,
    onCopy: (String, String) -> Unit,
) {
    val label = pkg.displayName.ifBlank { pkg.packageName }
    val versionValue = if (pkg.versionName.isNotBlank()) {
        "${pkg.versionName} (${pkg.versionCode})"
    } else {
        pkg.versionCode.toString()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            url = installedAppIconUri(pkg.packageName),
            contentDescription = label,
            size = 50.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CopyableText(
                text = label,
                style = MiuixTheme.textStyles.headline1,
                color = MiuixTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                copyValue = label,
                toast = stringResource(R.string.copied_app_name),
                onCopy = onCopy,
            )
            CopyableText(
                text = pkg.packageName,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                copyValue = pkg.packageName,
                toast = stringResource(R.string.copied_app_package),
                onCopy = onCopy,
            )
            CopyableText(
                text = versionValue,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                copyValue = versionValue,
                toast = stringResource(R.string.copied_app_version),
                onCopy = onCopy,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = formatSize(pkg.apkSizeBytes),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Image(
                modifier = Modifier
                    .size(width = 10.dp, height = 16.dp)
                    .wrapContentSize(unbounded = true)
                    .size(width = 12.dp, height = 32.dp),
                painter = rememberSymbolPainter(MiuixIcons.Symbol.Next, weight = SymbolWeights.Light),
                contentDescription = null,
                colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.onSurfaceVariantActions),
            )
        }
    }
}

@Composable
private fun CopyableText(
    text: String,
    style: TextStyle,
    color: Color,
    copyValue: String,
    toast: String,
    onCopy: (String, String) -> Unit,
    fontWeight: FontWeight? = null,
) {
    if (text.isBlank()) return
    val interactionSource = remember { MutableInteractionSource() }
    Text(
        text = text,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = MiuixIndication(color = MiuixTheme.colorScheme.onSurface),
                onClick = { onCopy(copyValue, toast) },
            )
            .padding(horizontal = 4.dp, vertical = 1.dp),
    )
}
