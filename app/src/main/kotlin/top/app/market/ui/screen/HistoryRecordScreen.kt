package top.app.market.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import top.app.market.R
import top.app.market.domain.model.update.UpdateHistoryEntry
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.SectionTitle
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.util.currentLocalDate
import top.app.market.ui.util.formatTimeHm
import top.app.market.ui.util.localDateOf
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** 同一天的历史记录分组 */
private data class HistoryDayGroup(val date: LocalDate, val entries: List<UpdateHistoryEntry>)

/** 安装/更新记录共用的按天分组列表页。 */
@Composable
internal fun HistoryRecordScreen(
    entries: List<UpdateHistoryEntry>,
    title: String,
    emptyText: String,
    clearLabel: String,
    clearConfirmText: String,
    showPreviousVersion: Boolean = true,
    onOpenDetail: (UpdateHistoryEntry) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    val backdrop = rememberBlurBackdrop()
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    MarketScaffold(
        title = title,
        onBack = onBack,
        backdrop = backdrop,
        actions = {
            if (entries.isNotEmpty()) {
                TooltipBox(text = clearLabel) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        holdDownState = showClearDialog,
                    ) {
                        Icon(
                            imageVector = remember { MiuixIcons.Symbol.Delete.toImageVector() },
                            contentDescription = clearLabel,
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
    ) { innerPadding, backdropModifier, scrollBehavior ->
        val groups = remember(entries) {
            entries.groupBy { localDateOf(it.installedAt) }
                .map { [date, items] -> HistoryDayGroup(date, items) }
        }
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(backdropModifier)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection),
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
            ),
        ) {
            if (entries.isEmpty()) {
                item(key = "empty") {
                    Box(
                        modifier = Modifier.fillParentMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            emptyText,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.main,
                        )
                    }
                }
            }
            groups.forEachIndexed { groupIndex, group ->
                item(key = "day-${group.date}") {
                    SectionTitle(
                        text = dayLabel(group.date),
                        topPadding = if (groupIndex == 0) 0.dp else 20.dp,
                    )
                }
                itemsIndexed(
                    group.entries,
                    key = { _, e -> "${e.packageName}:${e.installedAt}" },
                ) { index, entry ->
                    CardSegmentContainer(
                        isFirst = index == 0,
                        isLast = index == group.entries.lastIndex,
                        modifier = Modifier.animateItem(placementSpec = null),
                    ) {
                        HistoryRow(
                            entry = entry,
                            showPreviousVersion = showPreviousVersion,
                            onOpenDetail = onOpenDetail,
                        )
                    }
                }
            }
        }
    }

    GlassDialog(
        show = showClearDialog,
        title = clearLabel,
        summary = clearConfirmText,
        backdrop = backdrop,
        onDismissRequest = { showClearDialog = false },
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            GlassDialogButton(
                modifier = Modifier.weight(1f),
                onClick = { showClearDialog = false },
            ) {
                Text(text = stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
            }
            Spacer(Modifier.width(16.dp))
            GlassDialogButton(
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Primary,
                onClick = {
                    onClear()
                    showClearDialog = false
                },
            ) {
                Text(text = stringResource(R.string.confirm), style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun dayLabel(date: LocalDate): String {
    val today = currentLocalDate()
    return when (date) {
        today -> stringResource(R.string.date_today)
        today.minus(1, DateTimeUnit.DAY) -> stringResource(R.string.date_yesterday)
        else -> stringResource(R.string.date_full, date.year, date.month.number, date.day)
    }
}

@Composable
private fun HistoryRow(
    entry: UpdateHistoryEntry,
    showPreviousVersion: Boolean,
    onOpenDetail: (UpdateHistoryEntry) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail(entry) }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                url = entry.icon,
                contentDescription = entry.displayName,
                size = 50.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = entry.displayName,
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        !showPreviousVersion -> entry.versionName
                        entry.previousVersionName.isEmpty() ->
                            stringResource(R.string.update_history_first_install, entry.versionName)
                        else -> "${entry.previousVersionName} → ${entry.versionName}"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Text(
                formatTimeHm(entry.installedAt),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        if (entry.changeLog.isNotBlank()) {
            var expanded by rememberSaveable(entry.packageName, entry.installedAt) { mutableStateOf(false) }
            // 三态：null 表示尚未完成首次文本测量，避免「展开」在测量前闪现
            var hasVisualOverflow by remember(entry.packageName, entry.installedAt) {
                mutableStateOf<Boolean?>(null)
            }
            val collapsedChangeLog = remember(entry.changeLog) {
                entry.changeLog.replace(WhitespaceRegex, " ").trim()
            }
            val changeLogStyle = MiuixTheme.textStyles.body2
            Box(Modifier.fillMaxWidth()) {
                Text(
                    text = if (expanded) entry.changeLog else collapsedChangeLog,
                    style = changeLogStyle,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    maxLines = if (expanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Clip,
                    onTextLayout = { result ->
                        if (!expanded) hasVisualOverflow = result.hasVisualOverflow
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!expanded && hasVisualOverflow == true) {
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
                Text(
                    text = stringResource(R.string.collapse_change_log),
                    modifier = Modifier
                        .align(Alignment.End)
                        .clickable(interactionSource = null, indication = null) {
                            expanded = false
                        },
                    color = MiuixTheme.colorScheme.primary,
                    style = changeLogStyle,
                )
            }
        }
    }
}
