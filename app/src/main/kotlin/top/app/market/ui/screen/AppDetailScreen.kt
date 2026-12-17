package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.datetime.number
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppVideo
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.MarketLink
import top.app.market.domain.model.market.isDownloadBlocked
import top.app.market.platform.ImageSaveResult
import top.app.market.platform.ShareResult
import top.app.market.platform.UiPlatform
import top.app.market.ui.component.AppVideoViewer
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.LocalGlassBackdrop
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.model.actionKind
import top.app.market.ui.util.formatCount
import top.app.market.ui.util.formatSize
import top.app.market.ui.util.installActionText
import top.app.market.ui.util.localDateOf
import top.app.market.viewmodel.AppDetailViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Unstar
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun AppDetailScreen(
    viewModel: AppDetailViewModel,
    appId: Long,
    packageName: String,
    externalQuery: String? = null,
    source: AppSource = AppSource.XIAOMI,
    onOpenHistory: (MarketAppInfo) -> Unit,
    onOpenDownloads: () -> Unit,
    onBack: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    LaunchedEffect(appId, packageName, externalQuery, source) {
        viewModel.load(appId, packageName, externalQuery, source)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshInstalledState() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()

    val installText = installActionText()
    val updateText = stringResource(R.string.update)
    val openText = stringResource(R.string.open)
    val reserveText = stringResource(R.string.reserve)
    val current = state.detail
    val currentActionKind = state.actionKind
    val currentPackageName = current?.app?.packageName
    // 进度每变 1% 就是新值：只传 State，顶层仅订阅离散布尔，读取下沉到按钮与菜单
    val currentDownloadState = remember(currentPackageName) {
        derivedStateOf { currentPackageName?.let { downloadStates.value[it] } }
    }
    val actionKind = currentActionKind ?: current?.app?.actionKind()
    val actionText = when (actionKind) {
        AppActionKind.INSTALL -> installText
        AppActionKind.UPDATE -> updateText
        AppActionKind.OPEN -> openText
        AppActionKind.RESERVE -> reserveText
        null -> ""
    }
    val collapsedTitle = current?.app?.displayName
        ?: stringResource(R.string.app_detail)

    val imageSaveScope = rememberCoroutineScope()
    val savedText = stringResource(R.string.image_saved)
    val saveFailedText = stringResource(R.string.image_save_failed)
    val saveUnsupportedText = stringResource(R.string.image_save_unsupported)
    val saveImage: (String, String) -> Unit = { url, fileName ->
        imageSaveScope.launch {
            val message = when (uiPlatform.saveImageToPictures(url, fileName)) {
                ImageSaveResult.Saved -> savedText
                ImageSaveResult.Failed -> saveFailedText
                ImageSaveResult.Unsupported -> saveUnsupportedText
            }
            uiPlatform.showToast(message)
        }
    }
    val shareText = stringResource(R.string.share)
    val downloadsText = stringResource(R.string.downloading_apps)
    val shareFailedText = stringResource(R.string.share_failed)
    val shareApp: () -> Unit = {

        current?.app?.let { app ->
            // 仅 TapTap 需要站内 id 才能还原，其余来源只带包名与来源
            val link = MarketLink(app.packageName, app.source, app.appId.takeIf { app.source == AppSource.TAPTAP } ?: 0L)
            when (uiPlatform.shareText("$collapsedTitle\n${link.toUnifiedUri()}")) {
                ShareResult.Shared -> Unit
                ShareResult.Failed, ShareResult.Unsupported -> uiPlatform.showToast(shareFailedText)
            }
        }
    }
    val phase = when {
        current != null -> DetailPhase.Content
        state.errorMessage.isNotEmpty() -> DetailPhase.Error
        else -> DetailPhase.Loading
    }
    var expandedScreenshot by rememberSaveable(appId) { mutableIntStateOf(-1) }
    val screenshotCardBounds = remember { mutableStateMapOf<String, Rect>() }
    var playingVideo by remember(appId) { mutableStateOf<AppVideo?>(null) }
    val videoCardBounds = remember { mutableStateMapOf<String, Rect>() }

    val backdrop = rememberBlurBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            MarketScaffold(
                title = collapsedTitle,
                onBack = onBack,
                backdrop = backdrop,
                expandable = false,
                titleOnlyWhenScrolled = true,
                actions = {
                    if (current != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TooltipBox(text = downloadsText) {
                                GlassIconButton(onClick = onOpenDownloads) {
                                    Icon(
                                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Download),
                                        contentDescription = downloadsText,
                                        tint = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            TooltipBox(text = shareText) {
                                GlassIconButton(onClick = shareApp) {
                                    Icon(
                                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Share),
                                        contentDescription = shareText,
                                        tint = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding, backdropModifier, scrollBehavior ->
                val layoutDirection = LocalLayoutDirection.current
                val contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + 84.dp,
                )
                Crossfade(
                    targetState = phase,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surface)
                        .then(backdropModifier),
                    label = "detail",
                ) { target ->
                    when (target) {
                        DetailPhase.Loading -> LoadingBox(Modifier.fillMaxSize())
                        DetailPhase.Error -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.errorMessage,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                style = MiuixTheme.textStyles.main,
                                textAlign = TextAlign.Center,
                            )
                        }

                        DetailPhase.Content -> current?.let { detail ->
                            AppDetailContent(
                                current = detail,
                                isPlaceholder = state.isPlaceholder && state.loading,
                                commentsLoadingMore = state.loadingMoreComments,
                                contentPadding = contentPadding,
                                scrollBehavior = scrollBehavior,
                                uiPlatform = uiPlatform,
                                saveImage = saveImage,
                                onOpenHistory = onOpenHistory,
                                onLoadMoreComments = viewModel::loadMoreComments,
                                hiddenScreenshot = expandedScreenshot,
                                onExpandScreenshot = { expandedScreenshot = it },
                                onScreenshotCardPositioned = { url, bounds ->
                                    if (bounds == null) screenshotCardBounds.remove(url) else screenshotCardBounds[url] = bounds
                                },
                                onPlayVideo = { playingVideo = it },
                                playingVideoUrl = playingVideo?.url,
                                onVideoCardPositioned = { url, bounds ->
                                    if (bounds == null) videoCardBounds.remove(url) else videoCardBounds[url] = bounds
                                },
                            )
                        }
                    }
                }
            }

            if (phase == DetailPhase.Content && current != null && actionKind != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    DetailActionButton(
                        packageName = current.app.packageName,
                        actionText = actionText,
                        actionKind = actionKind,
                        downloadStateProvider = currentDownloadState,
                        enabled = actionKind == AppActionKind.OPEN || !current.app.isDownloadBlocked(),
                        onAction = {
                            when (actionKind) {
                                AppActionKind.OPEN -> viewModel.openApp(current.app)
                                AppActionKind.INSTALL, AppActionKind.UPDATE -> viewModel.install(
                                    current.app)
                                AppActionKind.RESERVE -> Unit
                            }
                        },
                        onResumeDownload = {
                            when (actionKind) {
                                AppActionKind.OPEN -> viewModel.redownload(current.app)
                                AppActionKind.INSTALL, AppActionKind.UPDATE -> viewModel.install(
                                    current.app)
                                AppActionKind.RESERVE -> Unit
                            }
                        },
                        onInstallDownloaded = viewModel::installDownloaded,
                        onCancel = viewModel::cancelDownload,
                        cornerRadius = CardCornerRadius,
                        filled = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            current?.takeIf { expandedScreenshot >= 0 && it.screenshots.isNotEmpty() }?.let { detail ->
                ScreenshotViewer(
                    screenshots = detail.screenshots,
                    cardBounds = screenshotCardBounds,
                    initialPage = expandedScreenshot.coerceIn(0, detail.screenshots.lastIndex),
                    onPageChange = { expandedScreenshot = it },
                    onClosed = { expandedScreenshot = -1 },
                )
            }

            playingVideo?.let { video ->
                AppVideoViewer(
                    video = video,
                    cardBounds = videoCardBounds[video.url],
                    onClosed = { playingVideo = null },
                )
            }
        }
    }
}

private enum class DetailPhase { Loading, Error, Content }

@Composable
internal fun AppDetailContent(
    current: AppDetail,
    isPlaceholder: Boolean,
    commentsLoadingMore: Boolean,
    contentPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    uiPlatform: UiPlatform,
    saveImage: (String, String) -> Unit,
    onOpenHistory: (MarketAppInfo) -> Unit,
    onLoadMoreComments: () -> Unit,
    hiddenScreenshot: Int,
    onExpandScreenshot: (Int) -> Unit,
    onScreenshotCardPositioned: (String, Rect?) -> Unit,
    onPlayVideo: (AppVideo) -> Unit,
    playingVideoUrl: String?,
    onVideoCardPositioned: (String, Rect?) -> Unit,
) {
    val previewTitle = stringResource(R.string.preview)
    val promotionsTitle = stringResource(R.string.featured_offers)
    val appInfoTitle = stringResource(R.string.app_info)
    val historicalVersionsLabel = stringResource(R.string.historical_versions)
    val historicalVersionsSummary = stringResource(R.string.historical_versions_summary)

    val commentCount = maxOf(current.commentCount, current.comments.size.toLong())
    val commentsLabel = stringResource(
        R.string.num_comments,
        formatCount(commentCount).ifBlank { "0" }
    )
    val commentsTitle = stringResource(R.string.comments_and_scores)
    val allCommentsTitle = stringResource(R.string.all_comments)

    val ageLabel = stringResource(R.string.age_rating)
    val downloadCountLabel = stringResource(R.string.download_count)
    val registrationLabel = stringResource(R.string.registration_num)
    val privacyLabel = stringResource(R.string.privacy_policy)
    val packageNameLabel = stringResource(R.string.package_name)
    val tapToOpenText = stringResource(R.string.tap_to_open)
    val viewMoreText = stringResource(R.string.view_more)
    val appSizeLabel = stringResource(R.string.app_size)
    val versionLabel = stringResource(R.string.app_version)
    val updateTimeLabel = stringResource(R.string.app_update_time)
    val copiedPackageText = stringResource(R.string.copied_app_package)
    val copiedVersionText = stringResource(R.string.copied_app_version)
    val copiedUpdateTimeText = stringResource(R.string.copied_format, updateTimeLabel)
    val copiedRegistrationText = stringResource(R.string.copied_format, registrationLabel)
    fun copyInfo(value: String, toast: String) {
        if (uiPlatform.copyToClipboard(value)) uiPlatform.showToast(toast)
    }
    val introduction = current.introduction.ifBlank { current.brief }
    val uriHandler = LocalUriHandler.current
    var showCommentsSheet by rememberSaveable(current.app.appId) { mutableStateOf(false) }
    var showPromotionSheet by rememberSaveable(current.app.appId) { mutableStateOf(false) }
    var promotionSheetIndex by rememberSaveable(current.app.appId) { mutableIntStateOf(0) }
    val sheetPromotion = current.promotions.getOrNull(promotionSheetIndex)
    val glassBackdrop = LocalGlassBackdrop.current
    val starIcon = rememberSymbolPainter(MiuixIcons.Symbol.Unstar)
    val ratingDistribution = remember(current.comments) {
        val counts = LongArray(5)
        current.comments.forEach { comment ->
            if (comment.score > 0.0) {
                val star = comment.score.roundToInt().coerceIn(1, 5)
                counts[star - 1]++
            }
        }
        counts
    }
    val commentsListState = rememberLazyListState()
    val commentsAtBottom by remember {
        derivedStateOf {
            val info = commentsListState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 1
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "heading") {
            AppDetailHeading(
                detail = current,
                onSaveImage = saveImage,
            )
        }
        item(key = "stats") {
            AppDetailStatsRow(
                rating = formatRating(current.app.ratingScore),
                reviews = commentsLabel,
                downloads = current.downloadCount
                    .takeUnless { current.app.source == AppSource.SAMSUNG }
                    ?.let { formatCount(it).ifBlank { "0" } },
                downloadsLabel = downloadCountLabel,
                appSize = formatSize(current.app.apkSize).ifBlank { "--" },
                appSizeLabel = appSizeLabel,
                ageClassification = formatAgeClassification(current.ageClassification),
                ageLabel = ageLabel,
                onReviewsClick = if (current.comments.isNotEmpty()) {
                    { showCommentsSheet = true }
                } else {
                    null
                },
            )
        }

        val showPromotionsSection = current.promotions.isNotEmpty()
        if (isPlaceholder || showPromotionsSection || current.videos.isNotEmpty() || current.screenshots.isNotEmpty() || introduction.isNotBlank() || current.changeLog.isNotBlank()) {
            item(key = "preview") {
                PreviewAndIntroductionSection(
                    current = current,
                    isPlaceholder = isPlaceholder,
                    promotionsTitle = promotionsTitle,
                    screenshotsTitle = previewTitle,
                    hiddenScreenshot = hiddenScreenshot,
                    onExpandScreenshot = onExpandScreenshot,
                    onScreenshotCardPositioned = onScreenshotCardPositioned,
                    onPlayVideo = onPlayVideo,
                    playingVideoUrl = playingVideoUrl,
                    onVideoCardPositioned = onVideoCardPositioned,
                    introduction = introduction,
                    onOpenPromotion = {
                        promotionSheetIndex = it
                        showPromotionSheet = true
                    },
                    onSaveImage = saveImage,
                )
            }
        }

        item(key = "appinfo") {
            DetailSection(
                title = appInfoTitle,
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    cornerRadius = CardCornerRadius,
                    insideMargin = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        InfoLine(
                            packageNameLabel,
                            current.app.packageName,
                            onValueClick = {
                                copyInfo(current.app.packageName, copiedPackageText)
                            },
                        )
                        InfoLine(
                            versionLabel,
                            current.app.versionName,
                            onValueClick = {
                                copyInfo(current.app.versionName, copiedVersionText)
                            },
                        )
                        if (current.updateTime > 0L) {
                            val date = localDateOf(current.updateTime)
                            val dateText = stringResource(
                                R.string.date_full,
                                date.year,
                                date.month.number,
                                date.day
                            )
                            InfoLine(
                                updateTimeLabel,
                                dateText,
                                onValueClick = { copyInfo(dateText, copiedUpdateTimeText) },
                            )
                        }
                        if (current.registrationNum.isNotBlank()) {
                            InfoLine(
                                registrationLabel,
                                current.registrationNum,
                                onValueClick = {
                                    copyInfo(current.registrationNum, copiedRegistrationText)
                                },
                            )
                        }
                        if (current.privacyUrl.isNotBlank()) {
                            InfoLine(
                                label = privacyLabel,
                                value = tapToOpenText,
                                valueColor = MiuixTheme.colorScheme.primary,
                                onValueClick = { uriHandler.openUri(current.privacyUrl) },
                            )
                        }
                        if (current.app.packageName.isNotBlank() &&
                            current.app.source.capabilities.supportsHistoricalVersions
                        ) {
                            InfoLine(
                                label = historicalVersionsLabel,
                                value = historicalVersionsSummary,
                                valueColor = MiuixTheme.colorScheme.primary,
                                onValueClick = { onOpenHistory(current.app) },
                            )
                        }
                    }
                }
            }
        }

        if (current.app.ratingScore > 0.0 || current.comments.isNotEmpty()) {
            item(key = "comments") {
                DetailSection(
                    title = commentsTitle,
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        cornerRadius = CardCornerRadius,
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.width(92.dp)) {
                                    Text(
                                        text = formatRating(current.app.ratingScore),
                                        color = MiuixTheme.colorScheme.onSurface,
                                        style = MiuixTheme.textStyles.title1.copy(fontSize = 44.sp, lineHeight = 46.sp),
                                    )
                                    Text(
                                        text = commentsLabel,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        style = MiuixTheme.textStyles.body2.copy(lineHeight = 18.sp),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    val distributionTotal = ratingDistribution.sum().coerceAtLeast(1L)
                                    for (stars in 5 downTo 1) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier.width(68.dp),
                                                contentAlignment = Alignment.CenterEnd,
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    repeat(stars) {
                                                        Icon(
                                                            painter = starIcon,
                                                            contentDescription = null,
                                                            tint = MiuixTheme.colorScheme.onSurface.copy(0.3f),
                                                            modifier = Modifier.size(12.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(MiuixTheme.colorScheme.onSurface.copy(0.12f)),
                                            ) {
                                                val fraction = (ratingDistribution[stars - 1].toFloat() / distributionTotal)
                                                    .coerceIn(0f, 1f)
                                                if (fraction > 0f) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(fraction)
                                                            .fillMaxHeight()
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(MiuixTheme.colorScheme.primary),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            current.comments.firstOrNull()?.let { comment ->
                                CommentContent(comment)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    Text(
                                        text = viewMoreText,
                                        color = MiuixTheme.colorScheme.primary,
                                        style = MiuixTheme.textStyles.main.copy(lineHeight = 22.sp),
                                        modifier = Modifier.clickable { showCommentsSheet = true },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    GlassBottomSheet(
        show = showCommentsSheet,
        title = allCommentsTitle,
        backdrop = glassBackdrop,
        onDismissRequest = { showCommentsSheet = false },
        enableNestedScroll = true,
    ) { innerPadding ->
        LaunchedEffect(showCommentsSheet, commentsAtBottom, current.comments.size) {
            if (showCommentsSheet && commentsAtBottom && current.comments.isNotEmpty()) {
                onLoadMoreComments()
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding),
            state = commentsListState,
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(
                items = current.comments,
                key = { index, comment -> "${index}_${comment.userName}" },
            ) { _, comment ->
                CommentContent(comment)
            }
            if (commentsLoadingMore) {
                item(key = "comments-loading") {
                    LoadingBox()
                }
            }
        }
    }

    var promotionHandleColor by remember(sheetPromotion?.expandedImageUrl) { mutableStateOf(Color.White) }
    GlassBottomSheet(
        show = showPromotionSheet && sheetPromotion != null,
        dragHandleColor = promotionHandleColor,
        sheetMaxWidth = PROMOTION_SHEET_MAX_WIDTH,
        insideMargin = DpSize(0.dp, 0.dp),
        backdrop = glassBackdrop,
        onDismissRequest = { showPromotionSheet = false },
        allowDismiss = true,
        enableNestedScroll = true,
    ) { innerPadding ->
        val openLinkFailedText = stringResource(R.string.open_link_failed)
        Box(modifier = Modifier.padding(innerPadding)) {
            sheetPromotion?.let { promotion ->
                PromotionDetails(
                    promotion = promotion,
                    onOpenOffer = promotion.jumpUrl.takeIf(String::isNotBlank)?.let { jumpUrl ->
                        {
                            runCatching { uriHandler.openUri(jumpUrl) }
                                .onFailure { uiPlatform.showToast(openLinkFailedText) }
                        }
                    },
                    onHandleColor = { promotionHandleColor = it },
                )
            }
        }
    }
}

