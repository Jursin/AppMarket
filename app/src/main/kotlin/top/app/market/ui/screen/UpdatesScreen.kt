@file:Suppress("UNUSED", "UNUSED_PARAMETER", "UNUSED_RECEIVER", "UNUSED_PROPERTY", "UNUSED_VARIABLE", "SameParameterValue")
package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.number
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.platform.UiPlatform
import top.app.market.ui.component.AppActionButton
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.UpdateAllProgressButton
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.navigation.AppDetailPreloadManager
import top.app.market.ui.util.formatSize
import top.app.market.ui.util.localDateOf
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun UpdatesScreen(
    viewModel: UpdatesViewModel,
    onBack: () -> Unit,
    onOpenDetail: (MarketAppInfo) -> Unit,
    onNavigateIgnored: () -> Unit,
    onNavigateUpdateHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    val preloadManager = koinInject<AppDetailPreloadManager>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val updatesByKey = remember(state.updates) { state.updates.associateBy { it.packageName as Any } }
    LaunchedEffect(listState, updatesByKey) {
        if (updatesByKey.isEmpty()) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.mapNotNull { updatesByKey[it.key] } }
            .distinctUntilChanged()
            .collectLatest { visibleApps ->
                if (visibleApps.isNotEmpty()) {
                    delay(250L.milliseconds)
                    preloadManager.prefetchVisible(visibleApps)
                }
            }
    }
    val backdrop = rememberBlurBackdrop()

    MarketScaffold(
        title = stringResource(R.string.updates_title),
        onBack = onBack,
        backdrop = backdrop,
        actions = {
            TooltipBox(text = stringResource(R.string.downloading_apps)) {
                GlassIconButton(onClick = onOpenDownloads) {
                    Icon(
                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Download),
                        contentDescription = stringResource(R.string.downloading_apps),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
        },
    ) { innerPadding, backdropModifier, scrollBehavior ->
        val topPadding = innerPadding.calculateTopPadding()
        val bottomPadding = innerPadding.calculateBottomPadding()
        val listPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = topPadding + PageVerticalPadding,
            bottom = bottomPadding + PageVerticalPadding,
        )
        val content = when {
            state.updates.isNotEmpty() -> UpdatesContent.Cards
            state.loading -> UpdatesContent.Loading
            state.appListPermissionRequired -> UpdatesContent.PermissionRequired
            state.checkFailed -> UpdatesContent.Error
            else -> UpdatesContent.Empty
        }
        Box(modifier = Modifier.fillMaxSize()) {
            // Fade between the full-screen states and the card list; keyed on the state shape so a data
            // refresh doesn't re-fade the whole tree (cards animate individually via animateItem).
            Crossfade(
                targetState = content,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface)
                    .then(backdropModifier), label = "updates"
            ) { target ->
                if (target == UpdatesContent.Cards) {
                    UpdatesCardList(
                        updates = state.updates,
                        downloadStates = downloadStates,
                        listState = listState,
                        listPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = topPadding + PageVerticalPadding,
                            bottom = bottomPadding + PageVerticalPadding + 72.dp,
                        ),
                        viewModel = viewModel,
                        onOpenDetail = onOpenDetail,
                        onNavigateIgnored = onNavigateIgnored,
                        onNavigateUpdateHistory = onNavigateUpdateHistory,
                        modifier = Modifier
                            .fillMaxHeight()
                            .scrollEndHaptic()
                            .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                    )
                } else {
                    val statePadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 0.dp,
                        bottom = listPadding.calculateBottomPadding(),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .scrollEndHaptic()
                            .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                    ) {
                        if (target != UpdatesContent.Empty) {
                            UpdatesShortcutsRow(
                                onNavigateIgnored = onNavigateIgnored,
                                onNavigateUpdateHistory = onNavigateUpdateHistory,
                                modifier = Modifier.padding(
                                    top = listPadding.calculateTopPadding(),
                                    bottom = 12.dp,
                                ),
                            )
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (target) {
                                UpdatesContent.Loading -> LoadingBox(Modifier.fillMaxSize().padding(statePadding))
                                UpdatesContent.PermissionRequired -> AppListPermissionRequiredState(
                                    modifier = Modifier.fillMaxSize().padding(statePadding),
                                    uiPlatform = uiPlatform,
                                )
                                UpdatesContent.Error -> UpdatesHint(
                                    stringResource(R.string.update_check_failed),
                                    statePadding,
                                )
                                UpdatesContent.Empty -> Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.no_updates),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        style = MiuixTheme.textStyles.main,
                                    )
                                    UpdatesShortcutsRow(
                                        onNavigateIgnored = onNavigateIgnored,
                                        onNavigateUpdateHistory = onNavigateUpdateHistory,
                                        modifier = Modifier.padding(top = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (state.updates.isNotEmpty()) {
                UpdateAllFloatingButton(
                    updates = state.updates,
                    downloadStates = downloadStates,
                    onUpdateAll = { viewModel.downloadAll(state.updates) },
                    onPauseAll = { viewModel.pauseAll(state.updates) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                )
            }
        }
    }
}

@Composable
private fun UpdateAllFloatingButton(
    updates: List<MarketAppInfo>,
    downloadStates: State<Map<String, DownloadState>>,
    onUpdateAll: () -> Unit,
    onPauseAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val states = updates.mapNotNull { downloadStates.value[it.packageName] }
    val total = updates.size
    // 三态：无任何下载状态=空闲；全部暂停=暂停态；其余=更新中。
    val activeStates = states.filter { it.phase != DownloadPhase.DOWNLOADED && it.phase != DownloadPhase.FAILED }
    val allPaused = activeStates.isNotEmpty() && activeStates.all { it.phase == DownloadPhase.PAUSED }
    val updating = activeStates.isNotEmpty() && !allPaused
    val completed = states.count { it.isComplete || it.phase == DownloadPhase.INSTALLING }
    val fraction = if (total == 0) {
        0f
    } else {
        states.sumOf { state ->
            when {
                state.isComplete || state.phase == DownloadPhase.INSTALLING -> 1.0
                state.phase in setOf(
                    DownloadPhase.DOWNLOADING,
                    DownloadPhase.QUEUED,
                    DownloadPhase.PAUSED,
                ) -> (state.progress ?: 0) / 100.0
                else -> 0.0
            }
        }.toFloat() / total
    }
    // 暂停阶段 progress 会被下载层清零，这里记住暂停前的进度用于保留填充。
    val lastFraction = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(updating, fraction) {
        if (updating) lastFraction.floatValue = fraction
    }
    val shownFraction = when {
        activeStates.isEmpty() -> 0f
        allPaused -> lastFraction.floatValue
        else -> fraction
    }
    val label = when {
        activeStates.isEmpty() -> stringResource(R.string.update_all)
        updating -> stringResource(R.string.updating_progress, completed, total)
        else -> stringResource(R.string.update_all_progress, completed, total)
    }
    UpdateAllProgressButton(
        label = label,
        fraction = shownFraction,
        downloading = activeStates.isNotEmpty(),
        onClick = {
            when {
                activeStates.isEmpty() || allPaused -> onUpdateAll()
                else -> onPauseAll()
            }
        },
        modifier = modifier,
    )
}

private enum class UpdatesContent { Loading, PermissionRequired, Error, Empty, Cards }


@Composable
private fun UpdatesCardList(
    updates: List<MarketAppInfo>,
    downloadStates: State<Map<String, DownloadState>>,
    listState: LazyListState,
    listPadding: PaddingValues,
    viewModel: UpdatesViewModel,
    onOpenDetail: (MarketAppInfo) -> Unit,
    onNavigateIgnored: () -> Unit,
    onNavigateUpdateHistory: () -> Unit,
    modifier: Modifier
) {
    val updateActionText = stringResource(R.string.update)
    LazyColumn(
        state = listState,
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(0.dp),
        contentPadding = listPadding,
    ) {
        itemsIndexed(updates, key = { _, app -> app.packageName }) { index, app ->
            val packageName = app.packageName
            val downloadState by remember(packageName) {
                derivedStateOf { downloadStates.value[packageName] }
            }
            CardSegmentContainer(
                isFirst = index == 0,
                isLast = index == updates.lastIndex,
                modifier = Modifier.animateItem(placementSpec = null),
                horizontalPadding = 0.dp,
            ) {
                UpdateItemRow(
                    app = app,
                    downloadState = downloadState,
                    onOpenDetail = { onOpenDetail(app) },
                    onAction = { viewModel.download(app) },
                    onInstallDownloaded = viewModel::installDownloaded,
                    onCancel = viewModel::cancelDownload,
                    onIgnoreOnce = { viewModel.ignoreOnce(app) },
                    onIgnorePermanent = { viewModel.ignorePermanently(app) },
                    actionText = updateActionText,
                )
            }
        }
        item(key = "shortcuts") {
            UpdatesShortcutsRow(
                onNavigateIgnored = onNavigateIgnored,
                onNavigateUpdateHistory = onNavigateUpdateHistory,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun UpdatesShortcutsRow(
    onNavigateIgnored: () -> Unit,
    onNavigateUpdateHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MiuixTheme.textStyles.body2
    val fontSize = style.fontSize.takeUnless { it == TextUnit.Unspecified } ?: 14.sp
    val iconSize = with(LocalDensity.current) { fontSize.toDp() }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UpdatesShortcutLink(
            text = stringResource(R.string.ignored_apps),
            onClick = onNavigateIgnored,
        )
        Text(
            text = "|",
            modifier = Modifier.padding(horizontal = 12.dp),
            style = style,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        UpdatesShortcutLink(
            text = stringResource(R.string.update_history),
            onClick = onNavigateUpdateHistory,
        )
    }
}

@Composable
private fun UpdatesShortcutLink(
    text: String,
    onClick: () -> Unit,
) {
    val style = MiuixTheme.textStyles.body2
    val fontSize = style.fontSize.takeUnless { it == TextUnit.Unspecified } ?: 14.sp
    val iconSize = with(LocalDensity.current) { fontSize.toDp() }
    Row(
        modifier = Modifier
            .squircleClip(8.dp)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = style,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Icon(
            painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronForward),
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(iconSize),
        )
    }
}

// 也被更新历史页复用：折叠态把日志空白压平成单行
internal val WhitespaceRegex = Regex("\\s+")

@Composable
private fun UpdateItemRow(
    app: MarketAppInfo,
    downloadState: DownloadState?,
    actionText: String,
    onOpenDetail: () -> Unit,
    onAction: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancel: (String) -> Unit,
    onIgnoreOnce: () -> Unit,
    onIgnorePermanent: () -> Unit,
) {
    var expanded by remember(app.packageName, app.versionCode) { mutableStateOf(false) }
    val changeLog = app.changeLog.ifBlank { stringResource(R.string.no_change_log) }
    // 折叠态把换行等空白压平成单行连续文字，避免首行只是「新增」之类的小标题
    val collapsedChangeLog = remember(changeLog) {
        changeLog.replace(WhitespaceRegex, " ").trim()
    }
    // 「展开」除了展开日志还负责露出忽略操作，因此折叠态始终显示，不做溢出检测
    val showMore = !expanded
    val changeLogStyle = MiuixTheme.textStyles.body2
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppIcon(
                    url = app.icon,
                    contentDescription = app.displayName,
                    size = 50.dp,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = app.displayName,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MiuixTheme.textStyles.headline1.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 22.sp,
                        ),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.version_transition_label),
                            maxLines = 1,
                            style = MiuixTheme.textStyles.body2.copy(lineHeight = 18.sp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = stringResource(
                                R.string.version_transition,
                                app.installedVersionName.ifBlank { "-" },
                                app.versionName,
                            ),
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .basicMarquee(iterations = Int.MAX_VALUE),
                            maxLines = 1,
                            style = MiuixTheme.textStyles.body2.copy(lineHeight = 18.sp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Text(
                        text = updateSizeText(app),
                        maxLines = 1,
                        style = MiuixTheme.textStyles.body2.copy(lineHeight = 18.sp),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (app.updateTime > 0L) {
                        val date = localDateOf(app.updateTime)
                        Text(
                            text = stringResource(
                                R.string.date_full,
                                date.year,
                                date.month.number,
                                date.day,
                            ),
                            maxLines = 1,
                            style = MiuixTheme.textStyles.body2.copy(lineHeight = 18.sp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            AppActionButton(
                packageName = app.packageName,
                actionText = actionText,
                actionKind = AppActionKind.UPDATE,
                downloadState = downloadState,
                minHeight = 32.dp,
                textStyle = MiuixTheme.textStyles.body2,
                autoSize = true,
                onAction = onAction,
                onResumeDownload = onAction,
                onInstallDownloaded = onInstallDownloaded,
                onCancel = onCancel,
            )
        }
        Box(Modifier.fillMaxWidth()) {
            SelectionContainer(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (expanded) changeLog else collapsedChangeLog,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = if (expanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Clip,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    style = changeLogStyle,
                )
            }
            if (showMore) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .height(IntrinsicSize.Min)
                        .clickable(interactionSource = null, indication = null) {
                            expanded = true
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.width(58.dp).fillMaxHeight().background(
                            Brush.horizontalGradient(
                                0f to Color.Transparent,
                                1f to MiuixTheme.colorScheme.surfaceContainer,
                            ),
                        ),
                    )
                    Text(
                        text = stringResource(R.string.expand_change_log),
                        modifier = Modifier.background(MiuixTheme.colorScheme.surfaceContainer),
                        color = MiuixTheme.colorScheme.primary,
                        style = changeLogStyle,
                    )
                }
            }
        }
        if (expanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = stringResource(R.string.ignore_once),
                        modifier = Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = onIgnoreOnce,
                        ),
                        color = MiuixTheme.colorScheme.primary,
                        style = changeLogStyle,
                    )
                    Text(
                        text = stringResource(R.string.ignore_permanent),
                        modifier = Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = onIgnorePermanent,
                        ),
                        color = MiuixTheme.colorScheme.primary,
                        style = changeLogStyle,
                    )
                }
                Text(
                    text = stringResource(R.string.collapse_change_log),
                    modifier = Modifier.clickable(interactionSource = null, indication = null) {
                        expanded = false
                    },
                    color = MiuixTheme.colorScheme.primary,
                    style = changeLogStyle,
                )
            }
        }
    }
}

internal fun updateSizeText(app: MarketAppInfo) = buildAnnotatedString {
    val fullSize = formatSize(app.apkSize)
    val hasDelta = app.deltaSize > 0L && app.deltaSize < app.apkSize
    if (!hasDelta) {
        append(fullSize)
        return@buildAnnotatedString
    }

    val fullSizeStart = length
    append(fullSize)
    addStyle(
        SpanStyle(textDecoration = TextDecoration.LineThrough),
        fullSizeStart,
        length,
    )
    append("  ")
    append(formatSize(app.deltaSize))
}

@Composable
private fun UpdatesHint(text: String, padding: PaddingValues) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.main,
        )
    }
}

@Composable
private fun AppListPermissionRequiredState(
    modifier: Modifier = Modifier,
    uiPlatform: UiPlatform,
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.app_list_permission_required),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
            style = MiuixTheme.textStyles.main,
        )
        Text(
            stringResource(R.string.app_list_permission_refresh_hint),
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
    }
}
