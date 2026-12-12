package top.app.market.ui.screen

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.app.market.R
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppPromotion
import top.app.market.domain.model.market.AppVideo
import top.app.market.ui.component.AppAsyncImage
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.util.allowColorSampling
import top.app.market.ui.util.topRegionLuminance
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Unstar
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppDetailStatsRow(
    rating: String,
    reviews: String,
    downloads: String?,
    downloadsLabel: String,
    appSize: String,
    appSizeLabel: String,
    ageClassification: String,
    ageLabel: String,
    onReviewsClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailStat(
            value = rating,
            label = reviews,
            showStar = true,
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onReviewsClick != null) {
                        Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = onReviewsClick,
                        )
                    } else {
                        Modifier
                    }
                ),
        )
        if (downloads != null) {
            DetailStatDivider()
            DetailStat(
                value = downloads,
                label = downloadsLabel,
                modifier = Modifier.weight(1f),
            )
        }
        DetailStatDivider()
        DetailStat(
            value = appSize,
            label = appSizeLabel,
            modifier = Modifier.weight(1f),
        )
        if (ageClassification.isNotBlank()) {
            DetailStatDivider()
            DetailStat(
                value = ageClassification,
                label = ageLabel,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun DetailStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    showStar: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = value,
                color = MiuixTheme.colorScheme.onSurface,
                style = MiuixTheme.textStyles.body1.copy(lineHeight = 18.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showStar) {
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Unstar),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = label,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp, lineHeight = 16.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun DetailStatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
    )
}


@Composable
internal fun PreviewAndIntroductionSection(
    current: AppDetail,
    isPlaceholder: Boolean,
    showPromotions: Boolean,
    promotionsTitle: String,
    screenshotsTitle: String,
    hiddenScreenshot: Int,
    onExpandScreenshot: (Int) -> Unit,
    onScreenshotCardPositioned: (String, Rect?) -> Unit,
    onPlayVideo: (AppVideo) -> Unit,
    playingVideoUrl: String?,
    onVideoCardPositioned: (String, Rect?) -> Unit,
    introduction: String,
    onOpenPromotion: (Int) -> Unit,
    onSaveImage: (String, String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (showPromotions) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallTitle(
                    text = promotionsTitle,
                    insideMargin = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    itemsIndexed(
                        current.promotions,
                        key = { _, promotion -> promotion.previewImageUrl },
                    ) { index, promotion ->
                        PromotionPreview(
                            promotion = promotion,
                            fileName = "${current.app.packageName}_promotion_${index + 1}",
                            onClick = { onOpenPromotion(index) },
                            onSaveImage = onSaveImage,
                        )
                    }
                }
            }
        }

        if (isPlaceholder || current.videos.isNotEmpty() || current.screenshots.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallTitle(
                    text = screenshotsTitle,
                    insideMargin = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
                )
                LazyRow(
                    modifier = Modifier.height(PREVIEW_ITEM_HEIGHT),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    if (isPlaceholder && current.videos.isEmpty() && current.screenshots.isEmpty()) {
                        items(3, key = { "skeleton_$it" }) {
                            Box(
                                modifier = Modifier
                                    .width(PREVIEW_ITEM_HEIGHT * PORTRAIT_SCREENSHOT_RATIO)
                                    .height(PREVIEW_ITEM_HEIGHT)
                                    .squircleSurface(
                                        color = MiuixTheme.colorScheme.surfaceContainer,
                                        cornerRadius = 16.dp,
                                    ),
                            )
                        }
                    } else {
                        itemsIndexed(
                            current.videos,
                            key = { _, video -> video.url },
                        ) { _, video ->
                            VideoPreviewCard(
                                video = video,
                                hidden = video.url == playingVideoUrl,
                                onClick = { onPlayVideo(video) },
                                onPositioned = { bounds -> onVideoCardPositioned(video.url, bounds) },
                            )
                        }
                        itemsIndexed(
                            current.screenshots,
                            key = { _, shot -> shot.url },
                        ) { index, shot ->
                            SaveableImageBox(
                                url = shot.expandedUrl,
                                fileName = "${current.app.packageName}_screenshot_${index + 1}",
                                onClick = { onExpandScreenshot(index) },
                                onSaveImage = onSaveImage,
                            ) {
                                DisposableEffect(shot.url) {
                                    onDispose { onScreenshotCardPositioned(shot.url, null) }
                                }
                                Screenshot(
                                    screenshot = shot,
                                    modifier = Modifier
                                        .onGloballyPositioned {
                                            onScreenshotCardPositioned(
                                                shot.url,
                                                Rect(it.positionInRoot(), it.size.toSize()),
                                            )
                                        }
                                        .graphicsLayer { alpha = if (index == hiddenScreenshot) 0f else 1f }
                                        .squircleClip(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isPlaceholder || introduction.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallTitle(
                    text = stringResource(R.string.introduction),
                    insideMargin = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
                )
                if (isPlaceholder && introduction.isBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        cornerRadius = CardCornerRadius,
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val lineColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            listOf(1f, 0.92f, 0.65f).forEach { fraction ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(14.dp)
                                        .squircleBackground(color = lineColor, cornerRadius = 6.dp),
                                )
                            }
                        }
                    }
                } else {
                    IntroductionSummary(
                        text = introduction,
                    )
                }
            }
        }

        if (current.changeLog.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallTitle(
                    text = stringResource(R.string.change_log),
                    insideMargin = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
                )
                IntroductionSummary(
                    text = current.changeLog,
                )
            }
        }
    }
}

@Composable
internal fun VideoPreviewCard(
    video: AppVideo,
    hidden: Boolean,
    onClick: () -> Unit,
    onPositioned: (Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(video.url) {
        onDispose { onPositioned(null) }
    }
    Box(
        modifier = modifier
            .height(PREVIEW_ITEM_HEIGHT)
            .aspectRatio(screenshotAspectRatio(video.orientation))
            .onGloballyPositioned {
                onPositioned(Rect(it.positionInRoot(), it.size.toSize()))
            }
            .graphicsLayer { alpha = if (hidden) 0f else 1f }
            .squircleSurface(
                color = MiuixTheme.colorScheme.surfaceContainer,
                cornerRadius = CardCornerRadius,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppAsyncImage(
            url = video.coverUrl,
            contentDescription = video.title.takeIf { it.isNotBlank() },
            contentScale = ContentScale.Crop,
            fadeIn = true,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .squircleBackground(
                    color = Color.Black.copy(alpha = 0.35f),
                    cornerRadius = 22.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.padding(start = 2.dp),
                imageVector = remember { MiuixIcons.Symbol.Play.toImageVector() },
                contentDescription = stringResource(R.string.video_play),
                tint = Color.White,
            )
        }
    }
}

@Composable
internal fun PromotionPreview(
    promotion: AppPromotion,
    fileName: String,
    onClick: () -> Unit,
    onSaveImage: (String, String) -> Unit,
) {
    Column(
        modifier = Modifier.width(PROMOTION_PREVIEW_WIDTH),
    ) {
        SaveableImageBox(
            url = promotion.previewImageUrl,
            fileName = fileName,
            onClick = onClick,
            onSaveImage = onSaveImage,
        ) {
            AppAsyncImage(
                url = promotion.previewImageUrl,
                contentDescription = promotion.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .width(PROMOTION_PREVIEW_WIDTH)
                    .height(PROMOTION_PREVIEW_WIDTH / LANDSCAPE_SCREENSHOT_RATIO)
                    .squircleClip(16.dp),
            )
        }
        if (promotion.title.isNotBlank()) {
            Text(
                text = promotion.title,
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MiuixTheme.colorScheme.onSurface,
                style = MiuixTheme.textStyles.main,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (promotion.category.isNotBlank()) {
            Text(
                text = promotion.category,
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MiuixTheme.colorScheme.primary,
                style = MiuixTheme.textStyles.body2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun PromotionDetails(
    promotion: AppPromotion,
    onOpenOffer: (() -> Unit)?,
    onHandleColor: (Color) -> Unit,
) {
    var imageRatio by remember(promotion.expandedImageUrl) {
        mutableFloatStateOf(
            PROMOTION_EXPANDED_RATIO
        )
    }
    val sheetScrollState = rememberScrollState()
    val platformContext = LocalPlatformContext.current
    val background = rememberAsyncImagePainter(
        model = remember(promotion.expandedImageUrl, platformContext) {
            ImageRequest.Builder(platformContext)
                .data(promotion.expandedImageUrl)
                .allowColorSampling()
                .build()
        },
        contentScale = ContentScale.Crop,
    )
    LaunchedEffect(background) {
        background.state.collect { state ->
            if (state is AsyncImagePainter.State.Success) {
                val image = state.result.image
                if (image.width > 0 && image.height > 0) {
                    imageRatio = image.width.toFloat() / image.height
                }
                // 亮度采样要做整图位图拷贝
                val luminance = withContext(Dispatchers.Default) { topRegionLuminance(image) }
                if (luminance != null) {
                    onHandleColor(if (luminance > 0.5f) Color.Black else Color.White)
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // 背景画在内容内以随 sheet 位移；zIndex 压到把手之下，drawBehind 向上延伸盖住把手区
            .zIndex(-1f)
            .drawBehind { drawPromotionBackground(background) }
            .animateContentSize(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .verticalScroll(sheetScrollState),
        ) {
            // 按背景图比例撑起 sheet 高度
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(imageRatio),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.4f to Color.Black.copy(alpha = 0.55f),
                            1f to Color.Black.copy(alpha = 0.8f),
                        ),
                    )
                    .padding(horizontal = 24.dp)
                    .padding(top = 56.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 叠图文字固定白色系，不随主题（特例）
                if (promotion.title.isNotBlank()) {
                    Text(
                        text = promotion.title,
                        color = Color.White,
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.Bold,
                    )
                }
                val labels =
                    listOf(promotion.category, promotion.activityTag).filter(String::isNotBlank)
                if (labels.isNotEmpty()) {
                    Text(
                        text = labels.joinToString(" | "),
                        color = Color.White.copy(alpha = 0.8f),
                        style = MiuixTheme.textStyles.body2,
                    )
                }
                if (promotion.description.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .heightIn(max = 160.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = promotion.description,
                            color = Color.White.copy(alpha = 0.9f),
                            style = MiuixTheme.textStyles.paragraph.copy(lineHeight = 22.sp),
                        )
                    }
                }
                if (onOpenOffer != null) {
                    AppButton(
                        text = stringResource(R.string.view_offer),
                        onClick = onOpenOffer,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        cornerRadius = 100.dp,
                    )
                }
            }
        }
    }
}

// 等比铺满内容区与上方把手区（Crop）；painter 未加载时无固有尺寸（NaN 比较为 false），走 else 分支不可见
internal fun DrawScope.drawPromotionBackground(painter: Painter) {
    val chromePx = PROMOTION_SHEET_CHROME_HEIGHT.toPx()
    val target = Size(size.width, size.height + chromePx)
    val intrinsic = painter.intrinsicSize
    translate(top = -chromePx) {
        if (intrinsic.width > 0f && intrinsic.height > 0f) {
            val scale = maxOf(target.width / intrinsic.width, target.height / intrinsic.height)
            val drawSize = Size(intrinsic.width * scale, intrinsic.height * scale)
            translate(
                left = (target.width - drawSize.width) / 2f,
                top = (target.height - drawSize.height) / 2f,
            ) {
                with(painter) { draw(drawSize) }
            }
        } else {
            with(painter) { draw(target) }
        }
    }
}

@Composable
internal fun IntroductionSummary(
    text: String,
) {
    var expanded by remember(text) { mutableStateOf(false) }
    var hasVisualOverflow by remember(text) { mutableStateOf(false) }
    val descriptionStyle = MiuixTheme.textStyles.paragraph.copy(lineHeight = 22.sp)
    Box(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth(),
    ) {
        Card(Modifier.fillMaxWidth(), cornerRadius = CardCornerRadius, insideMargin = PaddingValues(16.dp)) {
            val surface = MiuixTheme.colorScheme.surfaceContainer
            Box(Modifier.fillMaxWidth()) {
                Text(
                    text = text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (expanded) 20.dp else 0.dp),
                    color = MiuixTheme.colorScheme.onSurface,
                    style = descriptionStyle,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Clip,
                    onTextLayout = { result ->
                        if (!expanded) hasVisualOverflow = result.hasVisualOverflow
                    },
                )
                if (hasVisualOverflow) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .height(IntrinsicSize.Min)
                            .clickable { expanded = !expanded },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!expanded) {
                            Box(
                                Modifier
                                    .width(58.dp)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(
                                            0f to Color.Transparent,
                                            1f to surface,
                                        ),
                                    ),
                            )
                        }
                        Text(
                            text = stringResource(
                                if (expanded) R.string.collapse_change_log else R.string.view_more
                            ),
                            modifier = Modifier.background(surface),
                            color = MiuixTheme.colorScheme.primary,
                            style = descriptionStyle,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

