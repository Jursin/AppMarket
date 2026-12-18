package top.app.market.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import top.app.market.R
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.util.rememberIsWideScreen
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 页面记录层（仅含滚动内容），供页内 Glass 弹层与控件采样 */
val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

val LocalSearchBarTransition = staticCompositionLocalOf<Modifier> { Modifier }

/** 侧栏折叠成顶部导航时隐藏页面标题 */
val LocalTopBarTitleAlpha = staticCompositionLocalOf { { 1f } }

@Composable
private fun rememberTopBarBandBrush(): Brush {
    val surfaceColor = MiuixTheme.colorScheme.surface
    return remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
}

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

/** 压入式子页面使用的毛玻璃、可折叠顶栏 scaffold。[content] 收到内边距、用于可滚动容器的 backdrop Modifier（供顶栏磨砂）与接入嵌套滚动的 ScrollBehavior */
@Composable
fun MarketScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    backdrop: LayerBackdrop? = rememberBlurBackdrop(),
    expandable: Boolean? = null,
    titleAlpha: () -> Float = { 1f },
    titleOnlyWhenScrolled: Boolean = false,
    bottomContent: @Composable (ScrollBehavior) -> Unit = {},
    content: @Composable (innerPadding: PaddingValues, backdropModifier: Modifier, scrollBehavior: ScrollBehavior) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    // 绘制阶段读取 contentOffset，避免逐帧重组（对齐 Demo titleAlpha 的写法）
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
                        TooltipBox(text = stringResource(R.string.back)) {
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
                    titleAlpha = LocalTopBarTitleAlpha.current,
                    actions = actions,
                )
            },
        ) { innerPadding ->
            val backdropModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
            content(innerPadding.calculateTopPadding(), backdropModifier, scrollBehavior)
        }
    }
}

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
                    titleAlpha = LocalTopBarTitleAlpha.current,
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

/** 类似 padding(top = …)，但在布局阶段读取 [top]，帧率级数值变化时只重新布局不重组（对齐 KernelSU 在折叠顶栏下的 tab 间距） */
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

/** 全局统一的垂直间距：顶栏与页面内容之间、以及页面元素堆叠之间。各页面把它计入 contentPadding，使每页开合留白一致 */
val PageVerticalPadding = 12.dp

/** 统一分区标题：包装 [SmallTitle]，上方间距 20.dp 由标题独自持有（其上方元素勿再加 bottom margin），横向 28.dp 对齐卡片行内容；紧贴顶栏时传 [topPadding]=0.dp */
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
