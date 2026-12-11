package top.app.market.ui.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.ui.component.CardItem
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.groupedCardItems
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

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
    val backgroundCheckHours by updatesViewModel.backgroundCheckIntervalHours.collectAsStateWithLifecycle()
    var sliderValue by remember(backgroundCheckHours) { mutableFloatStateOf(backgroundCheckHours.toFloat()) }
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
                keyPrefix = "updateSettings",
                items = buildList {
                    add(CardItem("show-system-apps") {
                        SwitchPreference(
                            title = stringResource(R.string.show_system_apps),
                            summary = stringResource(R.string.show_system_apps_summary),
                            checked = updatesState.showSystemUpdates,
                            onCheckedChange = updatesViewModel::setShowSystemUpdates,
                        )
                    })
                    if (showDeltaOptions) {
                        add(CardItem("delta") {
                            SwitchPreference(
                                title = stringResource(R.string.installer_delta_update),
                                summary = stringResource(R.string.installer_delta_update_summary),
                                checked = installerState.deltaUpdateEnabled,
                                onCheckedChange = installerSettingsViewModel::setDeltaUpdateEnabled,
                            )
                        })
                    }
                    add(CardItem("background-check") {
                        SliderPreference(
                            title = stringResource(R.string.background_check_interval),
                            value = sliderValue,
                            onValueChange = { sliderValue = it },
                            onValueChangeFinished = {
                                updatesViewModel.setBackgroundCheckIntervalHours(sliderValue.roundToInt())
                            },
                            valueText = if (sliderValue.roundToInt() == 0) {
                                stringResource(R.string.background_check_never)
                            } else {
                                stringResource(R.string.background_check_every_hours, sliderValue.roundToInt())
                            },
                            valueRange = 0f..12f,
                            steps = 11,
                            showKeyPoints = true,
                            keyPoints = listOf(3f, 6f, 12f),
                            magnetThreshold = 0.05f,
                            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                        )
                    })
                },
            )
        }
    }
}
