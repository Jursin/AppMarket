package top.app.market.ui.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.preference.FDroidMirror
import top.app.market.ui.component.CardItem
import top.app.market.ui.component.groupedCardItems
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.ui.util.appSourceLabel
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun AppSourcesScreen(
    viewModel: UpdatesViewModel,
    onBack: () -> Unit,
    appManagementSupported: Boolean = true,
) {
    val backdrop = rememberBlurBackdrop()
    val layoutDirection = LocalLayoutDirection.current
    val searchSources by viewModel.searchSources.collectAsStateWithLifecycle()
    val categorySource by viewModel.categorySource.collectAsStateWithLifecycle()
    val fdroidMirror by viewModel.fdroidMirror.collectAsStateWithLifecycle()
    val selectedUpdateSource by viewModel.updateSource.collectAsStateWithLifecycle()
    val selectedSource = AppSource.entries.firstOrNull { it in searchSources } ?: AppSource.Default.first()
    val showMirror = selectedSource == AppSource.FDROID

    MarketScaffold(
        title = stringResource(R.string.profile_sources),
        onBack = onBack,
        backdrop = backdrop,
    ) { innerPadding, backdropModifier, scrollBehavior ->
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
            groupedCardItems(
                keyPrefix = "appSources",
                items = buildList {
                    add(CardItem("category-source") {
                        val options = AppSource.CategorySources
                        GlassDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.category_source),
                            summary = stringResource(R.string.category_source_summary),
                            items = options.map { appSourceLabel(it) },
                            selectedIndex = options.indexOf(categorySource).coerceAtLeast(0),
                            onSelectedIndexChange = { viewModel.setCategorySource(options[it]) },
                        )
                    })
                    if (appManagementSupported) {
                        add(CardItem("update-source") {
                            val options = AppSource.entries.filter { it.capabilities.supportsUpdates }
                            GlassDropdownPreference(
                                backdrop = backdrop,
                                title = stringResource(R.string.update_source),
                                summary = stringResource(R.string.update_source_summary),
                                items = options.map { appSourceLabel(it) },
                                selectedIndex = options.indexOf(selectedUpdateSource).coerceAtLeast(0),
                                onSelectedIndexChange = { viewModel.setUpdateSource(options[it]) },
                            )
                        })
                    }
                    add(CardItem("search-sources") {
                        val options = AppSource.entries
                        GlassDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.search_sources),
                            summary = stringResource(R.string.search_sources_summary),
                            items = options.map { appSourceLabel(it) },
                            selectedIndex = options.indexOf(selectedSource).coerceAtLeast(0),
                            onSelectedIndexChange = { viewModel.setSearchSource(options[it]) },
                        )
                    })
                    if (showMirror) {
                        add(CardItem("fdroid-mirror") {
                            val options = FDroidMirror.entries
                            GlassDropdownPreference(
                                backdrop = backdrop,
                                title = stringResource(R.string.fdroid_mirror),
                                summary = stringResource(R.string.fdroid_mirror_summary),
                                items = listOf(
                                    stringResource(R.string.fdroid_mirror_nju),
                                    stringResource(R.string.fdroid_mirror_tuna),
                                    stringResource(R.string.fdroid_mirror_official),
                                ),
                                selectedIndex = options.indexOf(fdroidMirror).coerceAtLeast(0),
                                onSelectedIndexChange = { viewModel.setFDroidMirror(options[it]) },
                            )
                        })
                    }
                },
            )
        }
    }
}
