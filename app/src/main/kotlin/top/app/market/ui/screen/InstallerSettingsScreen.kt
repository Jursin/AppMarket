package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.app.market.R
import top.app.market.domain.model.installer.InstallerAttributionMode
import top.app.market.domain.model.installer.InstallerFallbackMode
import top.app.market.domain.model.installer.InstallerMode
import top.app.market.ui.component.CardCornerRadius
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.viewmodel.InstallerPickerTarget
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun InstallerSettingsScreen(
    viewModel: InstallerSettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backdrop = rememberBlurBackdrop()

    MarketScaffold(
        title = stringResource(R.string.installer_section),
        onBack = onBack,
        backdrop = backdrop,
    ) { innerPadding, backdropModifier, scrollBehavior ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(backdropModifier)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + 12.dp,
                end = innerPadding.calculateEndPadding(layoutDirection) + 12.dp,
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
            ),
        ) {
            item(key = "mode") {
                Card(modifier = Modifier.fillMaxWidth(), cornerRadius = CardCornerRadius) {
                    InstallerModeRow(
                        label = stringResource(R.string.installer_mode_default),
                        summary = stringResource(R.string.installer_mode_default_summary),
                        selected = state.mode == InstallerMode.STANDARD,
                        onClick = { viewModel.setMode(InstallerMode.STANDARD) },
                    )
                    InstallerModeRow(
                        label = stringResource(R.string.installer_mode_root),
                        summary = stringResource(R.string.installer_mode_root_summary),
                        selected = state.mode == InstallerMode.ROOT,
                        onClick = { viewModel.setMode(InstallerMode.ROOT) },
                    )
                    InstallerModeRow(
                        label = stringResource(R.string.installer_mode_shizuku),
                        summary = stringResource(R.string.installer_mode_shizuku_summary),
                        selected = state.mode == InstallerMode.SHIZUKU,
                        onClick = { viewModel.setMode(InstallerMode.SHIZUKU) },
                    )
                    val selectedInstaller = state.installerCandidates.firstOrNull {
                        it.packageName == state.thirdPartyInstallerPackage
                    }
                    InstallerModeRow(
                        label = stringResource(R.string.installer_mode_third_party),
                        summary = selectedInstaller?.label
                            ?: stringResource(R.string.installer_mode_third_party_summary),
                        selected = state.mode == InstallerMode.THIRD_PARTY,
                        onClick = viewModel::showThirdPartyInstallerPicker,
                    )
                }
            }

            if (state.mode == InstallerMode.ROOT || state.mode == InstallerMode.SHIZUKU) {
                item(key = "fallback") {
                    Card(modifier = Modifier.fillMaxWidth(), cornerRadius = CardCornerRadius) {
                        val fallbackModes = listOf(
                            InstallerFallbackMode.STANDARD,
                            InstallerFallbackMode.THIRD_PARTY,
                            InstallerFallbackMode.NONE,
                        )
                        val fallbackItems = listOf(
                            stringResource(R.string.installer_fallback_standard),
                            stringResource(R.string.installer_fallback_third_party),
                            stringResource(R.string.installer_fallback_none),
                        )
                        val selectedFallbackInstaller = state.installerCandidates.firstOrNull {
                            it.packageName == state.fallbackThirdPartyPackage
                        }
                        val fallbackSummary = when (state.fallbackMode) {
                            InstallerFallbackMode.NONE ->
                                stringResource(R.string.installer_fallback_none_summary)
                            InstallerFallbackMode.STANDARD ->
                                stringResource(R.string.installer_fallback_standard_summary)
                            InstallerFallbackMode.THIRD_PARTY -> {
                                val label = selectedFallbackInstaller?.label
                                    ?: state.fallbackThirdPartyPackage.takeIf { it.isNotBlank() }
                                if (label != null) {
                                    stringResource(R.string.installer_fallback_third_party_summary, label)
                                } else {
                                    stringResource(R.string.installer_fallback_third_party_pick_hint)
                                }
                            }
                        }
                        GlassDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.installer_fallback),
                            summary = fallbackSummary,
                            items = fallbackItems,
                            selectedIndex = fallbackModes.indexOf(state.fallbackMode).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                fallbackModes.getOrNull(index)?.let(viewModel::setFallbackMode)
                            },
                        )
                        if (state.fallbackMode == InstallerFallbackMode.THIRD_PARTY) {
                            ArrowPreference(
                                title = stringResource(R.string.installer_fallback_third_party_pick_title),
                                summary = selectedFallbackInstaller?.label
                                    ?: state.fallbackThirdPartyPackage.ifBlank {
                                        stringResource(R.string.installer_fallback_third_party_pick_hint)
                                    },
                                onClick = viewModel::showFallbackThirdPartyInstallerPicker,
                            )
                        }
                    }
                }
                item(key = "attribution") {
                    Card(modifier = Modifier.fillMaxWidth(), cornerRadius = CardCornerRadius) {
                        val attributionModes = listOf(
                            InstallerAttributionMode.AUTO_BY_SOURCE,
                            InstallerAttributionMode.GOOGLE_PLAY,
                            InstallerAttributionMode.CUSTOM,
                            InstallerAttributionMode.NONE,
                        )
                        val attributionItems = listOf(
                            stringResource(R.string.installer_attribution_auto),
                            stringResource(R.string.installer_attribution_google_play),
                            stringResource(R.string.installer_attribution_custom),
                            stringResource(R.string.installer_attribution_none),
                        )
                        val attributionSummary = when (state.attributionMode) {
                            InstallerAttributionMode.AUTO_BY_SOURCE ->
                                stringResource(R.string.installer_attribution_auto_summary)
                            InstallerAttributionMode.GOOGLE_PLAY ->
                                stringResource(R.string.installer_attribution_google_play_summary)
                            InstallerAttributionMode.CUSTOM -> {
                                if (state.attributionCustomPackage.isNotBlank()) {
                                    stringResource(
                                        R.string.installer_attribution_custom_summary,
                                        state.attributionCustomPackage,
                                    )
                                } else {
                                    stringResource(R.string.installer_attribution_custom_hint)
                                }
                            }
                            InstallerAttributionMode.NONE ->
                                stringResource(R.string.installer_attribution_none_summary)
                        }
                        GlassDropdownPreference(
                            backdrop = backdrop,
                            title = stringResource(R.string.installer_attribution),
                            summary = attributionSummary,
                            items = attributionItems,
                            selectedIndex = attributionModes.indexOf(state.attributionMode).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                attributionModes.getOrNull(index)?.let(viewModel::setAttributionMode)
                            },
                        )
                        if (state.attributionMode == InstallerAttributionMode.CUSTOM) {
                            ArrowPreference(
                                title = stringResource(R.string.installer_attribution_custom_title),
                                summary = state.attributionCustomPackage.ifBlank {
                                    stringResource(R.string.installer_attribution_custom_hint)
                                },
                                onClick = viewModel::showCustomAttributionDialog,
                            )
                        }
                    }
                }
            }

            item(key = "save") {
                val deleteAfterInstall = state.mode == InstallerMode.THIRD_PARTY
                Card(modifier = Modifier.fillMaxWidth(), cornerRadius = CardCornerRadius) {
                    SwitchPreference(
                        title = stringResource(
                            if (deleteAfterInstall) {
                                R.string.installer_delete_after_install
                            } else {
                                R.string.installer_save_to_downloads
                            }
                        ),
                        summary = stringResource(
                            if (deleteAfterInstall) {
                                R.string.installer_delete_after_install_summary
                            } else {
                                R.string.installer_save_to_downloads_summary
                            }
                        ),
                        checked = if (deleteAfterInstall) !state.saveToDownloads else state.saveToDownloads,
                        onCheckedChange = { checked ->
                            viewModel.setSaveToDownloads(if (deleteAfterInstall) !checked else checked)
                        },
                    )
                    if (state.mode == InstallerMode.STANDARD) {
                        SwitchPreference(
                            title = stringResource(R.string.installer_auto_launch_confirm),
                            summary = stringResource(R.string.installer_auto_launch_confirm_summary),
                            checked = state.autoLaunchConfirmUi,
                            onCheckedChange = viewModel::setAutoLaunchConfirmUi,
                        )
                    }
                    if (
                        state.mode == InstallerMode.STANDARD &&
                        state.userActionNotRequiredConfigurable
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.installer_no_user_action),
                            summary = stringResource(R.string.installer_no_user_action_summary),
                            checked = state.userActionNotRequiredEnabled,
                            onCheckedChange = viewModel::setUserActionNotRequiredEnabled,
                        )
                    }
                }
            }

        }
    }

    val isPickingFallback = state.installerPickerTarget == InstallerPickerTarget.FALLBACK
    val selectedPickerPackage = if (isPickingFallback) {
        state.fallbackThirdPartyPackage
    } else {
        state.thirdPartyInstallerPackage
    }
    GlassDialog(
        show = state.showInstallerPicker,
        title = stringResource(
            if (isPickingFallback) R.string.installer_fallback_third_party_pick_title else R.string.installer_pick
        ),
        backdrop = backdrop,
        onDismissRequest = viewModel::dismissThirdPartyInstallerPicker,
        insideMargin = DpSize(0.dp, 24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (state.installerCandidates.isEmpty()) {
                Text(
                    text = stringResource(R.string.installer_none),
                    modifier = Modifier.padding(horizontal = 24.dp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                ) {
                    items(
                        items = state.installerCandidates,
                        key = { it.packageName },
                    ) { candidate ->
                        RadioButtonPreference(
                            title = candidate.label,
                            summary = candidate.packageName,
                            selected = candidate.packageName == selectedPickerPackage,
                            radioButtonLocation = RadioButtonLocation.End,
                            insideMargin = PaddingValues(24.dp, 16.dp),
                            onClick = { viewModel.selectThirdPartyInstaller(candidate) },
                        )
                    }
                }
            }
            GlassDialogButton(
                onClick = viewModel::dismissThirdPartyInstallerPicker,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            ) {
                Text(text = stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
            }
        }
    }

    if (state.showCustomAttributionDialog) {
        val customState = rememberTextFieldState(initialText = state.attributionCustomPackage)
        LaunchedEffect(state.attributionCustomPackage) {
            customState.setTextAndPlaceCursorAtEnd(state.attributionCustomPackage)
        }
        GlassDialog(
            show = true,
            title = stringResource(R.string.installer_attribution_custom_title),
            backdrop = backdrop,
            onDismissRequest = viewModel::dismissCustomAttributionDialog,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassTextField(
                    state = customState,
                    label = stringResource(R.string.installer_attribution_custom_title),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    GlassDialogButton(
                        onClick = viewModel::dismissCustomAttributionDialog,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(R.string.cancel), style = MiuixTheme.textStyles.button)
                    }
                    Spacer(Modifier.width(12.dp))
                    GlassDialogButton(
                        onClick = { viewModel.setAttributionCustomPackage(customState.text.toString()) },
                        enabled = customState.text.toString().isNotBlank(),
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(R.string.save), style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallerModeRow(
    label: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    RadioButtonPreference(
        title = label,
        summary = summary,
        selected = selected,
        onClick = onClick,
        radioButtonLocation = RadioButtonLocation.End,
    )
}
