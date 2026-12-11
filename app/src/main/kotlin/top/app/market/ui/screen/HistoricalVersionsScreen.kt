package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.number
import top.app.market.R
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.download.DownloadTaskKey
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.DownloadProgressButton
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.util.formatSize
import top.app.market.ui.util.localDateOf
import top.app.market.viewmodel.HistoricalVersionsViewModel
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun HistoricalVersionsScreen(
    viewModel: HistoricalVersionsViewModel,
    appId: Long,
    packageName: String,
    onBack: () -> Unit,
) {
    LaunchedEffect(appId, packageName) { viewModel.load(appId, packageName) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(listState, appId, packageName) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= 0 && layout.totalItemsCount > 0 && lastVisible >= layout.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { atBottom ->
                if (atBottom) viewModel.loadMore(appId, packageName)
            }
    }

    MarketScaffold(
        title = stringResource(R.string.historical_versions),
        onBack = onBack,
    ) { innerPadding, backdropModifier, scrollBehavior ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .then(backdropModifier)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = if (!state.loading && state.items.isEmpty()) {
                PaddingValues()
            } else {
                PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                )
            },
        ) {
            if (state.loading) {
                item(key = "loading") { LoadingBox(Modifier.fillParentMaxSize()) }
            } else if (state.items.isEmpty() && state.errorMessage.isBlank()) {
                item(key = "empty") {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.no_historical_versions),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.main,
                        )
                    }
                }
            }

            if (state.errorMessage.isNotBlank()) {
                item(key = "error-${state.errorMessage}") {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = state.errorMessage,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.main,
                        )
                    }
                }
            }

            itemsIndexed(
                items = state.items,
                key = { _, version -> version.versionId },
            ) { index, version ->
                val downloadState = downloadStates[
                    DownloadTaskKey(version.packageName, version.versionCode)
                ]
                CardSegmentContainer(
                    isFirst = index == 0,
                    isLast = index == state.items.lastIndex,
                ) {
                    HistoricalVersionRow(
                        version = version,
                        downloadState = downloadState,
                        onDownload = { viewModel.download(version) },
                        onPause = { viewModel.pause(version) },
                    )
                }
            }

            if (state.loadingMore) {
                item(key = "loading-more") { LoadingBox(Modifier.fillMaxWidth().padding(20.dp)) }
            }
        }
    }
}

@Composable
private fun HistoricalVersionRow(
    version: HistoricalVersion,
    downloadState: DownloadState?,
    onDownload: () -> Unit,
    onPause: () -> Unit,
) {
    val timestamp = version.updatedAt.takeIf { it > 0L } ?: version.createdAt
    val dateText = if (timestamp > 0L) {
        val date = localDateOf(timestamp)
        stringResource(R.string.date_full, date.year, date.month.number, date.day)
    } else {
        ""
    }
    val summary = listOf(formatSize(version.size), dateText).filter(String::isNotBlank).joinToString(" · ")
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = version.versionName,
                color = MiuixTheme.colorScheme.onSurface,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.body2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val inTransfer = downloadState?.phase in ActiveHistoricalTransferPhases
        val buttonText = when {
            downloadState?.isComplete == true -> stringResource(R.string.download_finished)
            downloadState?.phase == DownloadPhase.AWAITING_USER_ACTION -> stringResource(R.string.btn_pending)
            downloadState?.phase == DownloadPhase.QUEUED -> stringResource(R.string.btn_connecting)
            downloadState?.phase == DownloadPhase.INSTALLING -> stringResource(R.string.btn_installing)
            inTransfer -> downloadState?.progress
                ?.let { stringResource(R.string.btn_progress, it.toFloat()) }
                ?: stringResource(R.string.btn_connecting)

            downloadState?.phase == DownloadPhase.PAUSED -> stringResource(R.string.resume)
            else -> stringResource(R.string.download)
        }
        val onButtonClick = {
            if (inTransfer) onPause() else onDownload()
        }
        if (inTransfer && downloadState != null) {
            DownloadProgressButton(
                label = buttonText,
                fraction = (downloadState.progress ?: 0).coerceIn(0, 100) / 100f,
                onClick = onButtonClick,
            )
        } else {
            AppCompactButton(
                text = buttonText,
                onClick = onButtonClick,
                enabled = historicalDownloadButtonEnabled(downloadState),
            )
        }
    }
}

private val ActiveHistoricalTransferPhases = setOf(
    DownloadPhase.QUEUED,
    DownloadPhase.DOWNLOADING,
)

private val BlockingHistoricalDownloadPhases = setOf(
    DownloadPhase.INSTALLING,
    DownloadPhase.AWAITING_USER_ACTION,
)

internal fun historicalDownloadButtonEnabled(
    state: DownloadState?,
): Boolean = state?.isComplete != true && state?.phase !in BlockingHistoricalDownloadPhases
