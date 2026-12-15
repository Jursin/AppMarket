package top.app.market.ui.screen

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.DownloadProgressButton
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.UpdateAllProgressButton
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.util.formatSize
import top.app.market.ui.util.formatSpeed
import top.app.market.viewmodel.DownloadingAppsViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.CloseSetCircleBottom
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun DownloadingAppsScreen(
    viewModel: DownloadingAppsViewModel,
    onOpenDetail: (DownloadState) -> Unit,
    onBack: () -> Unit,
) {
    val states by viewModel.downloadStates.collectAsStateWithLifecycle()
    val entries = remember(states) { states.values.sortedBy(DownloadState::displayName) }
    var pendingRemove by remember { mutableStateOf<DownloadState?>(null) }
    val backdrop = rememberBlurBackdrop()
    val view = LocalView.current

    MarketScaffold(
        title = stringResource(R.string.downloading_apps),
        onBack = onBack,
        backdrop = backdrop,
    ) { innerPadding, backdropModifier, scrollBehavior ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdropModifier)
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = if (entries.isEmpty()) {
                    PaddingValues()
                } else {
                    PaddingValues(
                        top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                        bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding + 60.dp,
                    )
                },
            ) {
                if (entries.isEmpty()) {
                    item(key = "empty") {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.downloading_apps_empty),
                                style = MiuixTheme.textStyles.main,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                } else {
                    itemsIndexed(entries, key = { _, state -> state.packageName }) { index, state ->
                        CardSegmentContainer(
                            isFirst = index == 0,
                            isLast = index == entries.lastIndex,
                            modifier = Modifier.animateItem(placementSpec = null),
                        ) {
                            DownloadingAppRow(
                                state = state,
                                onOpenDetail = { onOpenDetail(state) },
                                onResume = { viewModel.resume(state) },
                                onInstallDownloaded = viewModel::installDownloaded,
                                onRemove = { pendingRemove = state },
                                onPause = viewModel::pause,
                            )
                        }
                    }
                }
            }
            if (entries.isNotEmpty()) {
                DownloadAllFloatingButton(
                    states = entries,
                    onResumeAll = viewModel::resumeAll,
                    onPauseAll = viewModel::pauseAll,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                )
            }
        }
    }

    CancelDownloadDialog(
        state = pendingRemove,
        backdrop = backdrop,
        onDismiss = { pendingRemove = null },
        onConfirm = { packageName ->
            view.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.VIRTUAL_KEY
            )
            viewModel.remove(packageName)
            pendingRemove = null
        },
    )
}

@Composable
private fun CancelDownloadDialog(
    state: DownloadState?,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    GlassDialog(
        show = state != null,
        backdrop = backdrop,
        title = stringResource(R.string.cancel_download_title),
        summary = stringResource(R.string.cancel_download_confirm, state?.displayName.orEmpty()),
        onDismissRequest = onDismiss,
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            GlassDialogButton(
                modifier = Modifier.weight(1f),
                onClick = onDismiss,
            ) {
                Text(text = stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
            }
            Spacer(Modifier.width(12.dp))
            GlassDialogButton(
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Primary,
                onClick = { state?.let { onConfirm(it.packageName) } },
            ) {
                Text(text = stringResource(R.string.confirm), style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun DownloadingAppRow(
    state: DownloadState,
    onOpenDetail: () -> Unit,
    onResume: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onRemove: (String) -> Unit,
    onPause: (String) -> Unit,
) {
    val sizeText = remember(state.downloadedBytes, state.totalBytes) {
        val downloaded = state.downloadedBytes
        val total = state.totalBytes
        if (downloaded != null && total != null && total > 0L) {
            "${formatSize(downloaded)}/${formatSize(total)}"
        } else {
            ""
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                url = state.icon,
                contentDescription = state.displayName,
                size = 50.dp,
            )
            Column(
                Modifier.weight(1f).padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = state.displayName,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MiuixTheme.textStyles.headline1.copy(fontWeight = FontWeight.Medium),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(18.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = statusText(state),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.weight(1f),
                    )
                    if (sizeText.isNotBlank()) {
                        Text(
                            text = sizeText,
                            maxLines = 1,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = {
                        if (state.phase in SettledProgressPhases) 1f
                        else (state.progress ?: 0).coerceIn(0, 100) / 100f
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onRemove(state.packageName) },
                minWidth = 32.dp,
                minHeight = 32.dp,
                cornerRadius = 16.dp,
            ) {
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.CloseSetCircleBottom),
                    contentDescription = stringResource(R.string.cancel),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(20.dp),
                )
            }
            val showInstall = state.isComplete
            val installing = state.phase == DownloadPhase.INSTALLING
            val downloading = state.phase == DownloadPhase.DOWNLOADING
            val buttonText = when {
                showInstall -> stringResource(R.string.install)
                state.isPaused -> stringResource(R.string.resume)
                installing -> stringResource(R.string.btn_installing)
                downloading -> state.progress
                    ?.let { stringResource(R.string.btn_progress, it.toFloat()) }
                    ?: stringResource(R.string.btn_connecting)

                state.phase == DownloadPhase.AWAITING_USER_ACTION -> stringResource(R.string.btn_pending)
                else -> stringResource(R.string.btn_connecting)
            }
            val onButtonClick = {
                when {
                    showInstall -> onInstallDownloaded(state.packageName)
                    state.isPaused -> onResume()
                    else -> onPause(state.packageName)
                }
            }
            if (installing || downloading) {
                DownloadProgressButton(
                    label = buttonText,
                    fraction = if (installing) 1f else (state.progress ?: 0).coerceIn(0, 100) / 100f,
                    onClick = onButtonClick,
                    modifier = Modifier.width(64.dp),
                )
            } else {
                AppCompactButton(
                    text = buttonText,
                    onClick = onButtonClick,
                    modifier = Modifier.width(64.dp),
                )
            }
        }
    }
}

@Composable
private fun statusText(state: DownloadState): String = when (state.phase) {
    DownloadPhase.QUEUED -> stringResource(R.string.downloading_short)
    DownloadPhase.DOWNLOADING -> state.speedBytesPerSecond
        ?.let(::formatSpeed)
        ?.takeIf(String::isNotBlank)
        ?: stringResource(R.string.downloading_short)

    DownloadPhase.PAUSED -> stringResource(R.string.download_paused)

    DownloadPhase.INSTALLING -> stringResource(R.string.installing_short)
    DownloadPhase.AWAITING_USER_ACTION -> stringResource(R.string.waiting_install_confirmation)
    DownloadPhase.DOWNLOADED -> if (state.isComplete) {
        stringResource(R.string.download_ready)
    } else {
        stringResource(R.string.download_finished)
    }

    DownloadPhase.FAILED -> state.errorMessage.ifBlank { stringResource(R.string.download_failed) }
}

@Composable
private fun DownloadAllFloatingButton(
    states: List<DownloadState>,
    onResumeAll: () -> Unit,
    onPauseAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeStates = states.filter {
        it.phase != DownloadPhase.DOWNLOADED && it.phase != DownloadPhase.FAILED
    }
    val allPaused = activeStates.isNotEmpty() && activeStates.all { it.phase == DownloadPhase.PAUSED }
    val updating = activeStates.isNotEmpty() && !allPaused
    val fraction = if (activeStates.isEmpty()) {
        0f
    } else {
        activeStates.sumOf { state ->
            when (state.phase) {
                DownloadPhase.DOWNLOADING, DownloadPhase.QUEUED, DownloadPhase.PAUSED ->
                    (state.progress ?: 0) / 100.0

                else -> 0.0
            }
        }.toFloat() / activeStates.size
    }
    val lastFraction = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(updating, fraction) {
        if (updating) lastFraction.floatValue = fraction
    }
    val shownFraction = when {
        activeStates.isEmpty() -> 0f
        allPaused -> lastFraction.floatValue
        else -> fraction
    }
    val label = if (allPaused || activeStates.isEmpty()) {
        stringResource(R.string.resume_all)
    } else {
        stringResource(R.string.pause_all)
    }
    UpdateAllProgressButton(
        label = label,
        fraction = shownFraction,
        downloading = activeStates.isNotEmpty(),
        onClick = {
            if (allPaused || activeStates.isEmpty()) onResumeAll() else onPauseAll()
        },
        modifier = modifier,
    )
}

private val SettledProgressPhases = setOf(
    DownloadPhase.INSTALLING,
    DownloadPhase.AWAITING_USER_ACTION,
    DownloadPhase.DOWNLOADED,
)
