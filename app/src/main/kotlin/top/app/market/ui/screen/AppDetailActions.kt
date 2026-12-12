package top.app.market.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import top.app.market.R
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppScreenshot
import top.app.market.domain.model.market.ScreenshotOrientation
import top.app.market.ui.component.AppActionButton
import top.app.market.ui.component.AppAsyncImage
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.component.LocalGlassBackdrop
import top.app.market.ui.component.UpdateAllProgressButton
import top.app.market.ui.component.appOutlinedButtonBorder
import top.app.market.ui.component.appOutlinedButtonColors
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.util.animatedRect
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun DetailSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Zero vertical inside margin: the list's 20.dp item spacing and this column's 8.dp gap
        // own the vertical rhythm, matching the app-wide SectionTitle look.
        SmallTitle(
            text = title,
            insideMargin = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
        )
        content()
    }
}

@Composable
internal fun AppDetailHeading(
    detail: AppDetail,
    onSaveImage: (String, String) -> Unit,
) {
    Row(
        modifier = Modifier
            .padding(top = 12.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SaveableImageBox(
            url = detail.app.icon,
            fileName = "${detail.app.packageName}_icon",
            onSaveImage = onSaveImage,
        ) {
            AppIcon(
                url = detail.app.icon,
                contentDescription = detail.app.displayName,
                size = 68.dp,
            )
        }
        Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = detail.app.displayName,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                color = MiuixTheme.colorScheme.onSurface,
                style = MiuixTheme.textStyles.title2.copy(lineHeight = 30.sp),
                maxLines = 1,
            )
            Text(
                text = detail.app.publisherName.ifBlank { detail.app.packageName },
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                style = MiuixTheme.textStyles.body2.copy(lineHeight = 18.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun DetailActionButton(
    packageName: String,
    actionText: String,
    actionKind: AppActionKind,
    downloadStateProvider: State<DownloadState?>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onAction: () -> Unit,
    onResumeDownload: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancel: (String) -> Unit,
    cornerRadius: Dp = 100.dp,
    filled: Boolean = false,
) {
    val downloadState = downloadStateProvider.value
    if (filled) {
        val active = downloadState?.phase in setOf(
            DownloadPhase.QUEUED, DownloadPhase.DOWNLOADING, DownloadPhase.PAUSED,
            DownloadPhase.INSTALLING, DownloadPhase.AWAITING_USER_ACTION,
        )
        val label = when {
            downloadState == null -> actionText
            downloadState.isComplete -> stringResource(R.string.install)
            active -> when (downloadState.phase) {
                DownloadPhase.PAUSED -> stringResource(R.string.resume)
                DownloadPhase.INSTALLING -> stringResource(R.string.btn_installing)
                DownloadPhase.AWAITING_USER_ACTION -> stringResource(R.string.btn_pending)
                DownloadPhase.QUEUED -> stringResource(R.string.btn_connecting)
                else -> downloadState.progress?.let { stringResource(R.string.btn_progress, it.toFloat()) }
                    ?: stringResource(R.string.btn_connecting)
            }
            else -> actionText
        }
        UpdateAllProgressButton(
            label = label,
            fraction = if (active || downloadState?.isComplete == true) {
                (downloadState?.progress ?: 100).coerceIn(0, 100) / 100f
            } else 0f,
            downloading = active,
            enabled = enabled && actionKind != AppActionKind.RESERVE,
            onClick = {
                when {
                    downloadState?.isPaused == true -> onResumeDownload()
                    downloadState?.isComplete == true -> onInstallDownloaded(packageName)
                    downloadState != null && downloadState.phase in setOf(
                        DownloadPhase.QUEUED, DownloadPhase.DOWNLOADING, DownloadPhase.AWAITING_USER_ACTION,
                    ) -> onCancel(packageName)
                    else -> onAction()
                }
            },
            cornerRadius = cornerRadius,
            modifier = modifier,
        )
        return
    }
    if (downloadState == null) {
        val neutral = actionKind == AppActionKind.OPEN || actionKind == AppActionKind.RESERVE
        AppButton(
            text = actionText,
            onClick = onAction,
            enabled = enabled && actionKind != AppActionKind.RESERVE,
            colors = if (neutral) {
                ButtonDefaults.buttonColors(
                    color = Color.Transparent,
                    contentColor = MiuixTheme.colorScheme.onSurface,
                )
            } else {
                appOutlinedButtonColors()
            },
            cornerRadius = cornerRadius,
            modifier = modifier.appOutlinedButtonBorder(
                enabled && actionKind != AppActionKind.RESERVE,
                cornerRadius,
            ),
        )
    } else {
        AppActionButton(
            packageName = packageName,
            actionText = actionText,
            actionKind = actionKind,
            downloadState = downloadState,
            enabled = enabled && actionKind != AppActionKind.RESERVE,
            onAction = onAction,
            onResumeDownload = onResumeDownload,
            onInstallDownloaded = onInstallDownloaded,
            onCancel = onCancel,
            cornerRadius = cornerRadius,
            filled = false,
            modifier = modifier,
        )
    }
}


internal fun Modifier.saveImageOnLongPress(
    url: String,
    fileName: String,
    onClick: (() -> Unit)? = null,
    onSave: (String, String) -> Unit,
): Modifier = if (onClick == null) {
    pointerInput(url, fileName) {
        detectTapGestures(onLongPress = { onSave(url, fileName) })
    }
} else {
    combinedClickable(
        onClick = onClick,
        onLongClick = { onSave(url, fileName) },
    )
}

@Composable
internal fun SaveableImageBox(
    url: String,
    fileName: String,
    onClick: (() -> Unit)? = null,
    onSaveImage: (String, String) -> Unit,
    content: @Composable () -> Unit,
) {
    var showMenu by remember(url, fileName) { mutableStateOf(false) }
    val menuAnchor = rememberGlassPopupAnchor()
    val glassBackdrop = LocalGlassBackdrop.current
    Box(
        modifier = Modifier
            .glassPopupAnchor(menuAnchor, cornerRadius = CardCornerRadius)
            .saveImageOnLongPress(
                url = url,
                fileName = fileName,
                onClick = onClick,
                onSave = { _, _ -> showMenu = true },
            ),
    ) {
        content()
        GlassTransformPopup(
            show = showMenu,
            onDismissRequest = { showMenu = false },
            anchor = menuAnchor,
            backdrop = glassBackdrop,
            simplified = true,
            anchorContent = {},
        ) {
            GlassPopupItem(
                text = stringResource(R.string.save_image),
                onClick = {
                    showMenu = false
                    onSaveImage(url, fileName)
                },
            )
        }
    }
}

@Composable
internal fun Screenshot(
    screenshot: AppScreenshot,
    modifier: Modifier = Modifier,
) {
    AppAsyncImage(
        url = screenshot.url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        fadeIn = true,
        modifier = Modifier
            .height(PREVIEW_ITEM_HEIGHT)
            .aspectRatio(screenshotAspectRatio(screenshot.orientation))
            .then(modifier)
            .background(MiuixTheme.colorScheme.surfaceContainer),
    )
}

// 全屏截图查看层：变换阶段绘制独立图层，浏览阶段是纯 Pager，二者在进度端点处像素对齐无缝切换
@Composable
internal fun ScreenshotViewer(
    screenshots: List<AppScreenshot>,
    cardBounds: Map<String, Rect>,
    initialPage: Int,
    onPageChange: (Int) -> Unit,
    onClosed: () -> Unit,
) {
    val platformContext = LocalPlatformContext.current
    val viewerRatios = remember(screenshots) { mutableStateMapOf<String, Float>() }
    suspend fun ensureRatio(shot: AppScreenshot) {
        if (viewerRatios.containsKey(shot.url)) return
        val imageLoader = SingletonImageLoader.get(platformContext)
        val image = withTimeoutOrNull(SCREENSHOT_VIEWER_RATIO_TIMEOUT_MS.milliseconds) {
            imageLoader.execute(
                ImageRequest.Builder(platformContext)
                    .data(shot.url)
                    .size(SCREENSHOT_RATIO_SAMPLE_PX)
                    .build()
            ).image
        }
        viewerRatios[shot.url] = if (image != null && image.width > 0 && image.height > 0) {
            image.width.toFloat() / image.height
        } else {
            screenshotAspectRatio(shot.orientation)
        }
    }

    val pagerState = rememberPagerState(initialPage = initialPage) { screenshots.size }
    val currentOnPageChange by rememberUpdatedState(onPageChange)
    LaunchedEffect(pagerState, screenshots) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            currentOnPageChange(page)
            listOf(page - 1, page, page + 1)
                .filter { it in screenshots.indices }
                .forEach { index -> this@LaunchedEffect.launch { ensureRatio(screenshots[index]) } }
        }
    }

    // 0 = 卡片位置，1 = 全屏
    val progress = remember { Animatable(0f) }
    var browsing by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(screenshots, initialPage) {
        ensureRatio(screenshots[initialPage])
        progress.animateTo(1f, tween(SCREENSHOT_VIEWER_ANIM_MS))
        browsing = true
    }
    val animationScope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        if (!closing) {
            closing = true
            browsing = false
            animationScope.launch {
                progress.animateTo(0f, tween(SCREENSHOT_VIEWER_ANIM_MS))
                onClosed()
            }
        }
    }

    val backState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = !closing,
        onBackCompleted = dismiss,
    )

    var viewerOrigin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { viewerOrigin = it.positionInRoot() }
            .pointerInput(Unit) { detectTapGestures { dismiss() } },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value }
                .background(Color.Black),
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (browsing) 1f else 0f },
            userScrollEnabled = browsing,
        ) { page ->
            val shot = screenshots[page]
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AppAsyncImage(
                    url = shot.expandedUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    placeholderMemoryCacheUrl = shot.url,
                    modifier = Modifier.aspectRatio(
                        viewerRatios[shot.url] ?: screenshotAspectRatio(shot.orientation)
                    ),
                )
            }
        }

        if (!browsing) {
            val shot = screenshots[pagerState.currentPage]
            val ratio = viewerRatios[shot.url] ?: screenshotAspectRatio(shot.orientation)
            val containerWidth = constraints.maxWidth.toFloat()
            val containerHeight = constraints.maxHeight.toFloat()
            val fitWidth = minOf(containerWidth, containerHeight * ratio)
            val fitRect = Rect(
                Offset((containerWidth - fitWidth) / 2f, (containerHeight - fitWidth / ratio) / 2f),
                Size(fitWidth, fitWidth / ratio),
            )
            val cardRect = cardBounds[shot.url]?.translate(-viewerOrigin)
                ?: offscreenCardRect(screenshots, pagerState.currentPage, cardBounds, containerWidth, viewerOrigin)
                ?: fitRect
            val cornerDp by remember(progress) {
                derivedStateOf { (SCREENSHOT_CORNER_DP * (1f - progress.value)).roundToInt() }
            }
            AppAsyncImage(
                url = shot.expandedUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholderMemoryCacheUrl = shot.url,
                modifier = Modifier
                    .animatedRect { lerp(cardRect, fitRect, progress.value) }
                    .squircleClip(cornerDp.dp),
            )
        }
    }
}

internal fun offscreenCardRect(
    screenshots: List<AppScreenshot>,
    targetIndex: Int,
    cardBounds: Map<String, Rect>,
    containerWidth: Float,
    viewerOrigin: Offset,
): Rect? {
    val known = screenshots.withIndex().mapNotNull { [index, shot] ->
        cardBounds[shot.url]?.let { index to it.translate(-viewerOrigin) }
    }
    val nearest = known.minByOrNull { abs(it.first - targetIndex) } ?: return null
    val reference = nearest.second
    val left = if (targetIndex > nearest.first) containerWidth else -reference.width
    return Rect(Offset(left, reference.top), Size(reference.width, reference.height))
}

internal fun screenshotAspectRatio(orientation: ScreenshotOrientation): Float =
    when (orientation) {
        ScreenshotOrientation.PORTRAIT -> PORTRAIT_SCREENSHOT_RATIO
        ScreenshotOrientation.LANDSCAPE -> LANDSCAPE_SCREENSHOT_RATIO
    }

