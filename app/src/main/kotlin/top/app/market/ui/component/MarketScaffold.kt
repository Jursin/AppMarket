@file:Suppress("UNUSED", "UNUSED_PARAMETER", "UNUSED_RECEIVER", "UNUSED_PROPERTY", "UNUSED_VARIABLE", "SameParameterValue")
package top.app.market.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirst
import androidx.compose.ui.util.fastRoundToInt
import kotlinx.coroutines.launch
import top.app.market.R
import top.app.market.ui.component.blur.progressiveBottomBarBlur
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.util.rememberIsWideScreen
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.pow

/**
 * 页面记录层（仅含滚动内容），供页内 Glass 弹层与控件采样。
 */
val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * 搜索浮层展开时作用于顶栏的 Demo 过渡（淡出、缩小、模糊），由主页统一提供。
 */
val LocalSearchBarTransition = staticCompositionLocalOf<Modifier> { Modifier }

@Composable
private fun rememberTopBarBandBrush(): Brush {
    val surfaceColor = MiuixTheme.colorScheme.surface
    return remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
}

/**
 * Glass top app bar: large collapsible title on phones; pinned compact bar on wide screens
 * where the side navigation rail replaces the bottom bar and vertical space is scarce.
 */
@Composable
fun AdaptiveTopAppBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    expandable: Boolean? = null,
    titleAlpha: () -> Float = { 1f },
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    val wideScreen = rememberIsWideScreen()
    val bandBrush = rememberTopBarBandBrush()
    GlassTopAppBar(
        title = title,
        contentModifier = modifier.then(LocalSearchBarTransition.current),
        expandable = expandable ?: !wideScreen,
        titleAlpha = titleAlpha,
        backdrop = backdrop,
        scrollBehavior = scrollBehavior,
        progressiveBlur = backdrop != null,
        bandBrush = bandBrush,
        bandOverhang = GlassTopAppBarDefaults.BandOverhang,
        navigationIcon = navigationIcon,
        actions = actions,
        bottomContent = bottomContent,
    )
}

/**
 * MIUIX top app bar variant whose expanded title area accepts arbitrary content. The measurement
 * and placement rules mirror MIUIX TopAppBarLayout so the compact title stays centered while the
 * expanded content drives the collapse range.
 */
@Composable
fun CollapsibleContentTopAppBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    color: Color = MiuixTheme.colorScheme.surface,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedContentBehindToolbar: Boolean = false,
    applyWindowInsets: Boolean = true,
    expandedContent: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val toolbarHeightPx = with(density) { TopAppBarDefaults.CollapsedHeight.roundToPx() }
    val topInsetPx = if (expandedContentBehindToolbar && applyWindowInsets) {
        WindowInsets.systemBars.getTop(density)
    } else {
        0
    }
    val collapsedHeightPx = toolbarHeightPx + topInsetPx
    val heightOffset = remember(scrollBehavior) { { scrollBehavior.state.heightOffset } }
    val collapsedFraction = remember(scrollBehavior) { { scrollBehavior.state.collapsedFraction } }
    val expandedAlpha = remember(scrollBehavior) {
        { 1f - (collapsedFraction() * 3f).coerceIn(0f, 1f) }
    }
    // 渐进模糊：对齐 Demo 的 GlassTopAppBar(progressiveBlur)。在绘制阶段读取折叠进度，
    // 展开时玻璃层透明（头图清晰）、折叠后渐显模糊；不触发组合重组。
    val progressiveBlurAlpha = remember(scrollBehavior) {
        { (scrollBehavior.state.collapsedFraction * 3f).coerceIn(0f, 1f) }
    }
    val compactContentVisible by remember(scrollBehavior) {
        derivedStateOf { scrollBehavior.state.collapsedFraction * 3f >= 1f }
    }
    val compactTitleAlpha = remember { Animatable(if (compactContentVisible) 1f else 0f) }
    val compactTitleTranslationY = remember {
        Animatable(if (compactContentVisible) 0f else 20f)
    }

    LaunchedEffect(compactContentVisible) {
        if (compactContentVisible) {
            val showSpec = spring<Float>(dampingRatio = 1f, stiffness = folmeStiffness(0.3f))
            launch { compactTitleAlpha.animateTo(1f, showSpec) }
            launch { compactTitleTranslationY.animateTo(0f, showSpec) }
        } else {
            val hideSpec = spring<Float>(dampingRatio = 1f, stiffness = folmeStiffness(0.15f))
            launch { compactTitleAlpha.animateTo(0f, hideSpec) }
            launch { compactTitleTranslationY.animateTo(20f, hideSpec) }
        }
    }

    Layout(
        content = {
            Box(
                Modifier
                    .layoutId("navigationIcon")
                    .padding(start = TopAppBarDefaults.NavigationIconPadding),
            ) {
                navigationIcon()
            }
            Box(
                Modifier
                    .layoutId("title")
                    .padding(horizontal = TopAppBarDefaults.TitlePadding)
                    .graphicsLayer {
                        alpha = compactTitleAlpha.value
                        translationY = compactTitleTranslationY.value
                    },
            ) {
                Text(
                    text = title,
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = MiuixTheme.textStyles.title3.fontSize,
                    fontWeight = FontWeight.Medium,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Box(
                Modifier
                    .layoutId("actions")
                    .padding(end = TopAppBarDefaults.ActionIconPadding),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (compactContentVisible) actions()
                }
            }
            Box(
                Modifier
                    .layoutId("expandedContent")
                    .then(
                        if (expandedContentBehindToolbar) {
                            Modifier
                        } else {
                            Modifier.padding(top = TopAppBarDefaults.CollapsedHeight)
                        },
                    )
                    .graphicsLayer { alpha = expandedAlpha() },
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, heightOffset().fastRoundToInt()) }
                        .onSizeChanged { size ->
                            val expansionHeight = if (expandedContentBehindToolbar) {
                                (size.height - collapsedHeightPx).coerceAtLeast(0)
                            } else {
                                size.height
                            }
                            val limit = -expansionHeight.toFloat()
                            if (scrollBehavior.state.heightOffsetLimit != limit) {
                                scrollBehavior.state.heightOffsetLimit = limit
                            }
                        },
                ) {
                    expandedContent()
                }
            }
        },
        modifier = modifier
            .background(color)
            .graphicsLayer { alpha = progressiveBlurAlpha() }
            .glassPanel(
                backdrop = backdrop,
                shape = GlassShape(0.dp, 0.dp, 0.dp, 0.dp),
                fallback = Modifier,
            )
            .then(
                if (!applyWindowInsets) {
                    Modifier
                } else {
                    Modifier
                        .windowInsetsPadding(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
                        )
                        .windowInsetsPadding(
                            WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                        )
                        .then(
                            if (expandedContentBehindToolbar) {
                                Modifier
                            } else {
                                Modifier.windowInsetsPadding(
                                    WindowInsets.systemBars.only(WindowInsetsSides.Top),
                                )
                            },
                        )
                },
            )
            .clipToBounds()
            .pointerInput(Unit) { detectTapGestures { } },
    ) { measurables, constraints ->
        val navigation = measurables.fastFirst { it.layoutId == "navigationIcon" }
            .measure(constraints.copy(minWidth = 0, minHeight = 0))
        val actionIcons = measurables.fastFirst { it.layoutId == "actions" }
            .measure(constraints.copy(minWidth = 0, minHeight = 0))
        val availableTitleWidth = if (constraints.maxWidth == Constraints.Infinity) {
            constraints.maxWidth
        } else {
            (constraints.maxWidth - navigation.width - actionIcons.width).coerceAtLeast(0)
        }
        val title = measurables.fastFirst { it.layoutId == "title" }
            .measure(
                constraints.copy(
                    minWidth = 0,
                    maxWidth = if (availableTitleWidth == Constraints.Infinity) {
                        availableTitleWidth
                    } else {
                        (availableTitleWidth * 0.7f).fastRoundToInt()
                    },
                    minHeight = 0,
                ),
            )
        val expanded = measurables.fastFirst { it.layoutId == "expandedContent" }
            .measure(
                constraints.copy(
                    minWidth = 0,
                    minHeight = 0,
                    maxHeight = Constraints.Infinity,
                ),
            )
        val expansion = (expanded.height - collapsedHeightPx).coerceAtLeast(0)
        val barHeight = (collapsedHeightPx + expansion + heightOffset().fastRoundToInt())
            .coerceIn(collapsedHeightPx, collapsedHeightPx + expansion)
        val verticalCenter = topInsetPx + toolbarHeightPx / 2

        layout(constraints.maxWidth, barHeight) {
            expanded.placeRelative(x = 0, y = 0)
            navigation.placeRelative(
                x = 0,
                y = verticalCenter - navigation.height / 2,
            )
            var titleX = (constraints.maxWidth - title.width) / 2
            if (titleX < navigation.width) {
                titleX = navigation.width
            } else if (titleX + title.width > constraints.maxWidth - actionIcons.width) {
                titleX = constraints.maxWidth - actionIcons.width - title.width
            }
            title.placeRelative(
                x = titleX,
                y = verticalCenter - title.height / 2,
            )
            actionIcons.placeRelative(
                x = constraints.maxWidth - actionIcons.width,
                y = verticalCenter - actionIcons.height / 2,
            )
        }
    }
}

@Composable
fun CollapsibleMarketScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    expandedContentBehindToolbar: Boolean = false,
    showNavigationIcon: Boolean = true,
    applyWindowInsets: Boolean = true,
    backdrop: LayerBackdrop? = rememberBlurBackdrop(),
    expandedContent: @Composable () -> Unit,
    content: @Composable (
        innerPadding: PaddingValues,
        backdropModifier: Modifier,
        scrollBehavior: ScrollBehavior,
    ) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()

    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
        Scaffold(
            topBar = {
                CollapsibleContentTopAppBar(
                    title = title,
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        if (showNavigationIcon) {
                            val layoutDirection = LocalLayoutDirection.current
                            // 对齐 Demo BackNavigationIcon：Glass 顶栏用 GlassIconButton + ChevronBackward 28dp + onSurface。
                            GlassIconButton(onClick = onBack) {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronBackward),
                                    contentDescription = stringResource(R.string.back),
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .graphicsLayer {
                                            scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                                        },
                                )
                            }
                        }
                    },
                    actions = actions,
                    expandedContentBehindToolbar = expandedContentBehindToolbar,
                    applyWindowInsets = applyWindowInsets,
                    expandedContent = expandedContent,
                )
            },
            contentWindowInsets = if (applyWindowInsets) {
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
            } else {
                WindowInsets(0)
            },
        ) { innerPadding ->
            val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
            content(innerPadding, backdropModifier, scrollBehavior)
        }
    }
}

/**
 * Blurred, collapsible-app-bar scaffold used by the pushed sub-screens.
 * The [content] receives the inner padding, a backdrop [Modifier] to apply to its scrollable
 * container (so the bars frost over it) and the [ScrollBehavior] to wire into nested scroll.
 */
@Composable
fun MarketScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    backdrop: LayerBackdrop? = rememberBlurBackdrop(),
    expandable: Boolean? = null,
    titleAlpha: () -> Float = { 1f },
    /** 仅在内容滚动到顶栏下方后渐显居中标题（配合 expandable=false 实现无大标题）。 */
    titleOnlyWhenScrolled: Boolean = false,
    bottomContent: @Composable (ScrollBehavior) -> Unit = {},
    content: @Composable (innerPadding: PaddingValues, backdropModifier: Modifier, scrollBehavior: ScrollBehavior) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    // 绘制阶段读取 contentOffset，避免逐帧重组（对齐 Demo titleAlpha 的写法）。
    val resolvedTitleAlpha: () -> Float = if (titleOnlyWhenScrolled) {
        { (-scrollBehavior.state.contentOffset / 20f).coerceIn(0f, 1f) }
    } else {
        titleAlpha
    }

    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
        Scaffold(
            modifier = modifier,
            topBar = {
                AdaptiveTopAppBar(
                    title = title,
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    expandable = expandable,
                    titleAlpha = resolvedTitleAlpha,
                    navigationIcon = {
                        val layoutDirection = LocalLayoutDirection.current
                        GlassIconButton(
                            onClick = onBack,
                            modifier = Modifier.graphicsLayer {
                                scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                            },
                        ) {
                            Icon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronBackward),
                                contentDescription = stringResource(R.string.back),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    },
                    actions = actions,
                    bottomContent = { bottomContent(scrollBehavior) },
                )
            },
        ) { innerPadding ->
            val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
            content(innerPadding, backdropModifier, scrollBehavior)
        }
    }
}

/**
 * Glass top app bar scaffold used by each bottom-navigation tab.
 * Unlike [MarketScaffold] there is no back button; the parent owns the bottom navigation bar so
 * the tab only supplies its own large top bar. The [content] receives the top inset to feed
 * into its list `contentPadding`, a backdrop [Modifier] for its scrollable container and the
 * [ScrollBehavior] to wire into nested scroll.
 */
@Composable
fun MainTabScaffold(
    title: String,
    actions: @Composable RowScope.() -> Unit = {},
    backdrop: LayerBackdrop? = rememberBlurBackdrop(),
    content: @Composable (topPadding: Dp, backdropModifier: Modifier, scrollBehavior: ScrollBehavior) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()

    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
        Scaffold(
            topBar = {
                AdaptiveTopAppBar(
                    title = title,
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    actions = actions,
                )
            },
        ) { innerPadding ->
            val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
            content(innerPadding.calculateTopPadding(), backdropModifier, scrollBehavior)
        }
    }
}

/**
 * Tab scaffold with a pinned, centered small title (no expandable large title).
 * Used by the category tabs so switching sub-categories keeps the navigation visible.
 */
@Composable
fun CompactMainTabScaffold(
    title: String,
    actions: @Composable RowScope.() -> Unit = {},
    backdrop: LayerBackdrop? = rememberBlurBackdrop(),
    bottomContent: @Composable () -> Unit = {},
    content: @Composable (topPadding: Dp, backdropModifier: Modifier, scrollBehavior: ScrollBehavior) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val bandBrush = rememberTopBarBandBrush()

    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
        Scaffold(
            topBar = {
                GlassTopAppBar(
                    title = title,
                    contentModifier = LocalSearchBarTransition.current,
                    expandable = false,
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    progressiveBlur = backdrop != null,
                    bandBrush = bandBrush,
                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                    actions = actions,
                    bottomContent = bottomContent,
                )
            },
        ) { innerPadding ->
            val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
            content(innerPadding.calculateTopPadding(), backdropModifier, scrollBehavior)
        }
    }
}

/** Feed top bar: collapsing glass large title with the latest progressive blur band. */
@Composable
fun HidingMainTabScaffold(
    title: String,
    modifier: Modifier = Modifier,
    bottomTransitionHeight: Dp = 0.dp,
    actions: @Composable RowScope.() -> Unit = {},
    backdrop: LayerBackdrop? = rememberBlurBackdrop(),
    content: @Composable (topPadding: Dp, backdropModifier: Modifier, scrollBehavior: ScrollBehavior) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val surfaceColor = MiuixTheme.colorScheme.surface
    val bandBrush = rememberTopBarBandBrush()

    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
        Scaffold(
            modifier = modifier,
            topBar = {
                GlassTopAppBar(
                    title = title,
                    contentModifier = LocalSearchBarTransition.current,
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    progressiveBlur = backdrop != null,
                    bandBrush = bandBrush,
                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                    actions = actions,
                )
            },
        ) { innerPadding ->
            val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
            Box(modifier = Modifier.fillMaxSize()) {
                content(innerPadding.calculateTopPadding(), backdropModifier, scrollBehavior)
                if (bottomTransitionHeight > 0.dp) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(bottomTransitionHeight)
                            .then(
                                backdrop?.let { Modifier.progressiveBottomBarBlur(it) }
                                    ?: Modifier.background(
                                        Brush.verticalGradient(
                                            0f to surfaceColor.copy(alpha = 0f),
                                            1f to surfaceColor.copy(alpha = 0.8f),
                                        ),
                                    ),
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Like `padding(top = …)` but reads [top] in the layout phase, so a frame-rate value relayouts
 * instead of recomposing. Mirrors KernelSU's tab-bar spacing under collapsible top bars.
 */
fun Modifier.deferredTopPadding(top: () -> Dp): Modifier = layout { measurable, constraints ->
    val topPx = top().roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(
        Constraints(
            minWidth = constraints.minWidth,
            maxWidth = constraints.maxWidth,
            minHeight = (constraints.minHeight - topPx).coerceAtLeast(0),
            maxHeight = if (constraints.maxHeight == Constraints.Infinity) {
                Constraints.Infinity
            } else {
                (constraints.maxHeight - topPx).coerceAtLeast(0)
            },
        ),
    )
    val width = constraints.constrainWidth(placeable.width)
    val height = constraints.constrainHeight(placeable.height + topPx)
    layout(width, height) {
        placeable.place(0, topPx)
    }
}

/**
 * folmeSpring(damping = 1f, response = r) 的 Compose 原生等价：临界阻尼 + 由响应周期换算刚度。
 */
private fun folmeStiffness(response: Float): Float = (kotlin.math.TAU / response).pow(2).toFloat()

/**
 * Uniform vertical gap used app-wide: between the app bars and scrollable page content, and
 * between stacked page elements. Screens add it to their content padding so every page opens
 * and closes with the same breathing room.
 */
val PageVerticalPadding = 12.dp

/**
 * Section header used across every screen. Wraps Miuix [SmallTitle] with a single, uniform
 * `insideMargin` so the top gap above every section title is identical app-wide regardless of what
 * precedes it — 20.dp, slightly larger than [PageVerticalPadding] to set groups apart. To keep
 * that gap uniform, the element directly above a [SectionTitle] must not add its own bottom
 * margin — the title alone owns the spacing (28.dp horizontal keeps the text aligned with
 * card-row content, which sits at 12.dp card margin + 16.dp inner inset). A title that sits
 * directly under the top bar should pass [topPadding] = 0.dp — there the page's
 * [PageVerticalPadding] content inset alone provides the gap.
 */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = 20.dp,
) {
    SmallTitle(
        text = text,
        modifier = modifier,
        insideMargin = PaddingValues(start = 28.dp, top = topPadding, end = 28.dp, bottom = 8.dp),
    )
}
