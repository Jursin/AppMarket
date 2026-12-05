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
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun UpdateSettingsScreen(
    updatesViewModel: UpdatesViewModel,
    installerSettingsViewModel: InstallerSettingsViewModel,
    onBack: () -> Unit,
) {
    val backdrop = rememberBlurBackdrop()
    val layoutDirection = LocalLayoutDirection.current
    val updatesState by updatesViewModel.uiState.collectAsStateWithLifecycle()
    val installerState by installerSettingsViewModel.uiState.collectAsStateWithLifecycle()
    val selectedUpdateSource by updatesViewModel.updateSource.collectAsStateWithLifecycle()
    val showDeltaOptions = installerState.deltaUpdateSupported &&
            selectedUpdateSource.capabilities.supportsDeltaUpdates

    MarketScaffold(
        title = stringResource(R.string.update_settings),
        onBack = onBack,
        backdrop = backdrop,
    ) { innerPadding, backdropModifier, scrollBehavior ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(backdropModifier)
                .scrollEndHaptic()
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection),
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
            ),
        ) {
            item(key = "system-apps") {
                CardSegmentContainer(isFirst = true, isLast = !showDeltaOptions) {
                    SwitchPreference(
                        title = stringResource(R.string.show_system_apps),
                        summary = stringResource(R.string.show_system_apps_summary),
                        checked = updatesState.showSystemUpdates,
                        onCheckedChange = updatesViewModel::setShowSystemUpdates,
                    )
                }
            }
            if (showDeltaOptions) {
                item(key = "delta") {
                    CardSegmentContainer(isFirst = false, isLast = !installerState.deltaUpdateEnabled) {
                        SwitchPreference(
                            title = stringResource(R.string.installer_delta_update),
                            summary = stringResource(R.string.installer_delta_update_summary),
                            checked = installerState.deltaUpdateEnabled,
                            onCheckedChange = installerSettingsViewModel::setDeltaUpdateEnabled,
                        )
                    }
                }
                if (installerState.deltaUpdateEnabled) {
                    item(key = "delta-fallback") {
                        CardSegmentContainer(isFirst = false, isLast = true) {
                            SwitchPreference(
                                title = stringResource(R.string.installer_delta_fallback_notice),
                                summary = stringResource(R.string.installer_delta_fallback_notice_summary),
                                checked = installerState.deltaFallbackNoticeEnabled,
                                onCheckedChange = installerSettingsViewModel::setDeltaFallbackNoticeEnabled,
                            )
                        }
                    }
                }
            }
        }
    }
}
