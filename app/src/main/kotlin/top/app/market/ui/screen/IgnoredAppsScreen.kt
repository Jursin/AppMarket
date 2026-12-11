package top.app.market.ui.screen

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.domain.model.update.IgnoredUpdate
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.SectionTitle
import top.app.market.viewmodel.IgnoredAppsViewModel
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun IgnoredAppsScreen(
    viewModel: IgnoredAppsViewModel,
    onOpenDetail: (IgnoredUpdate) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permanentTitle = stringResource(R.string.ignored_permanent)
    val onceTitle = stringResource(R.string.ignored_once)
    val emptyHint = stringResource(R.string.no_ignored)
    val systemTag = stringResource(R.string.system_app_tag)

    MarketScaffold(title = stringResource(R.string.ignored_apps), onBack = onBack) { innerPadding, backdropModifier, scrollBehavior ->
        val layoutDirection = LocalLayoutDirection.current
        val hasEntries = state.permanent.isNotEmpty() || state.once.isNotEmpty()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(backdropModifier)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = if (hasEntries) {
                PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                )
            } else {
                PaddingValues()
            },
        ) {
            if (hasEntries) {
                ignoredSection(
                    title = permanentTitle,
                    entries = state.permanent,
                    systemTag = systemTag,
                    isFirst = true,
                    onOpenDetail = onOpenDetail,
                    onRestore = { viewModel.removePermanent(it.packageName) },
                )
                ignoredSection(
                    title = onceTitle,
                    entries = state.once,
                    systemTag = systemTag,
                    isFirst = state.permanent.isEmpty(),
                    onOpenDetail = onOpenDetail,
                    onRestore = { viewModel.removeOnce(it.packageName) },
                )
            } else {
                item(key = "empty") {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = emptyHint,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.main,
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.ignoredSection(
    title: String,
    entries: List<IgnoredUpdate>,
    systemTag: String,
    onOpenDetail: (IgnoredUpdate) -> Unit,
    onRestore: (IgnoredUpdate) -> Unit,
    isFirst: Boolean = false,
) {
    if (entries.isEmpty()) return
    item(key = "title-$title") {
        SectionTitle(text = title, topPadding = if (isFirst) 0.dp else 20.dp)
    }
    itemsIndexed(entries, key = { _, entry -> "$title:${entry.packageName}" }) { index, entry ->
        CardSegmentContainer(
            isFirst = index == 0,
            isLast = index == entries.lastIndex,
            modifier = Modifier.animateItem(placementSpec = null),
        ) {
            IgnoredAppRow(
                entry = entry,
                systemTag = systemTag,
                onOpenDetail = onOpenDetail,
                onRestore = onRestore,
            )
        }
    }
}

@Composable
private fun IgnoredAppRow(
    entry: IgnoredUpdate,
    systemTag: String,
    onOpenDetail: (IgnoredUpdate) -> Unit,
    onRestore: (IgnoredUpdate) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail(entry) }
            .padding(16.dp),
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
                if (entry.isSystemApp) systemTag else entry.packageName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        AppCompactButton(
            text = stringResource(R.string.restore),
            onClick = { onRestore(entry) },
            modifier = Modifier.width(70.dp),
        )
    }
}
