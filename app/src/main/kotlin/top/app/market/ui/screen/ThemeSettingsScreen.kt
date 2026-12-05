@file:Suppress("UNUSED", "UNUSED_PARAMETER", "UNUSED_RECEIVER", "UNUSED_PROPERTY", "UNUSED_VARIABLE", "SameParameterValue")
package top.app.market.ui.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemeColorSource
import top.app.market.domain.model.theme.ThemeColorSpec
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.platform.isBlurSettingSupported
import top.app.market.platform.isPredictiveBackSupported
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.ColorPickerDialog
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.SectionTitle
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.viewmodel.ThemeSettingsUiState
import top.app.market.viewmodel.ThemeSettingsViewModel
import top.app.market.viewmodel.UpdatesViewModel
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val DEFAULT_SEED_COLOR = 0xFF5B7CFFL

private data class LanguageOption(
    val code: String?,
    @StringRes val titleRes: Int,
)

@Composable
fun ThemeSettingsScreen(
    viewModel: ThemeSettingsViewModel,
    updatesViewModel: UpdatesViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stripAppNameSubtitle by updatesViewModel.stripAppNameSubtitle.collectAsStateWithLifecycle()
    val themePreferences = koinInject<ThemePreferencesRepository>()
    val appLanguage by themePreferences.appLanguage.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    ThemeSettingsContent(
        state = state,
        appLanguage = appLanguage,
        stripAppNameSubtitle = stripAppNameSubtitle,
        onStripAppNameChange = updatesViewModel::setStripAppNameSubtitle,
        onLanguageChange = { code ->
            coroutineScope.launch { themePreferences.setAppLanguage(code) }
        },
        onBack = onBack,
        onEnableBlur = viewModel::setEnableBlur,
        onEnablePredictiveBack = viewModel::setEnablePredictiveBack,
        onColorMode = viewModel::setColorMode,
        onColorSource = viewModel::setColorSource,
        onSeedColor = viewModel::setSeedColor,
        onPaletteStyle = viewModel::setPaletteStyle,
        onColorSpec = viewModel::setColorSpec,
        onAmoledDark = viewModel::setAmoledDark,
        blurSupported = isBlurSettingSupported(),
        predictiveBackSupported = isPredictiveBackSupported(),
        modifier = modifier,
    )
}

@Composable
private fun ThemeSettingsContent(
    state: ThemeSettingsUiState,
    appLanguage: String?,
    stripAppNameSubtitle: Boolean,
    onStripAppNameChange: (Boolean) -> Unit,
    onLanguageChange: (String?) -> Unit,
    onBack: () -> Unit,
    onEnableBlur: (Boolean) -> Unit,
    onEnablePredictiveBack: (Boolean) -> Unit,
    onColorMode: (ThemeColorMode) -> Unit,
    onColorSource: (ThemeColorSource) -> Unit,
    onSeedColor: (Long?) -> Unit,
    onPaletteStyle: (ThemePaletteStyle) -> Unit,
    onColorSpec: (ThemeColorSpec) -> Unit,
    onAmoledDark: (Boolean) -> Unit,
    blurSupported: Boolean,
    predictiveBackSupported: Boolean,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val backdrop = rememberBlurBackdrop()
    var showColorPicker by rememberSaveable { mutableStateOf(false) }

    val languageOptions = remember {
        listOf(
            LanguageOption(null, R.string.language_system),
            LanguageOption("zh-CN", R.string.language_zh_cn),
            LanguageOption("zh-TW", R.string.language_zh_tw),
            LanguageOption("zh-HK", R.string.language_zh_hk),
            LanguageOption("en", R.string.language_en),
        )
    }

    MarketScaffold(
        title = stringResource(R.string.theme),
        onBack = onBack,
        modifier = modifier,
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
            item(key = "section-appearance") {
                SectionTitle(
                    text = stringResource(R.string.theme_section_appearance),
                    topPadding = 0.dp,
                )
            }
            val monetEnabled = state.colorSource != ThemeColorSource.DEFAULT
            item(key = "language") {
                CardSegmentContainer(isFirst = true, isLast = false) {
                    GlassDropdownPreference(
                        backdrop = backdrop,
                        title = stringResource(R.string.language),
                        summary = stringResource(R.string.language_summary),
                        items = languageOptions.map { stringResource(it.titleRes) },
                        selectedIndex = languageOptions.indexOfFirst { it.code == appLanguage }
                            .takeIf { it >= 0 } ?: 0,
                        onSelectedIndexChange = { onLanguageChange(languageOptions[it].code) },
                    )
                }
            }
            item(key = "dark-mode") {
                CardSegmentContainer(isFirst = false, isLast = false) {
                    GlassDropdownPreference(
                        backdrop = backdrop,
                        items = listOf(
                            stringResource(R.string.theme_dark_mode_system),
                            stringResource(R.string.theme_dark_mode_light),
                            stringResource(R.string.theme_dark_mode_dark),
                        ),
                        selectedIndex = colorModeIndex(state.colorMode),
                        title = stringResource(R.string.theme_dark_mode),
                        onSelectedIndexChange = { index ->
                            onColorMode(colorModeAt(index))
                        },
                    )
                }
            }
            item(key = "amoled") {
                CardSegmentContainer(isFirst = false, isLast = false) {
                    SwitchPreference(
                        title = stringResource(R.string.theme_amoled),
                        checked = state.amoledDark,
                        onCheckedChange = onAmoledDark,
                    )
                }
            }
            item(key = "use-monet") {
                CardSegmentContainer(isFirst = false, isLast = false) {
                    SwitchPreference(
                        title = stringResource(R.string.theme_use_monet),
                        checked = monetEnabled,
                        onCheckedChange = { on ->
                            onColorSource(
                                if (on) {
                                    if (state.seedColor != null) ThemeColorSource.CUSTOM else ThemeColorSource.MONET
                                } else {
                                    ThemeColorSource.DEFAULT
                                }
                            )
                        },
                    )
                }
            }
            if (monetEnabled) {
                item(key = "palette-style") {
                    CardSegmentContainer(isFirst = false, isLast = false) {
                        GlassDropdownPreference(
                            backdrop = backdrop,
                            items = ThemePaletteStyle.entries.map { stringResource(paletteStyleRes(it)) },
                            selectedIndex = ThemePaletteStyle.entries.indexOf(state.paletteStyle),
                            title = stringResource(R.string.theme_palette_style),
                            startAction = { PaletteDots() },
                            onSelectedIndexChange = { index ->
                                onPaletteStyle(ThemePaletteStyle.entries[index])
                            },
                        )
                    }
                }
                item(key = "color-spec") {
                    CardSegmentContainer(isFirst = false, isLast = false) {
                        GlassDropdownPreference(
                            backdrop = backdrop,
                            items = listOf(
                                stringResource(R.string.theme_color_spec_2021),
                                stringResource(R.string.theme_color_spec_2025),
                            ),
                            selectedIndex = colorSpecIndex(state.colorSpec),
                            title = stringResource(R.string.theme_color_spec),
                            summary = if (state.paletteStyle.supportsSpec2025) null else stringResource(R.string.theme_color_spec_unsupported),
                            enabled = state.paletteStyle.supportsSpec2025,
                            onSelectedIndexChange = { index ->
                                onColorSpec(colorSpecAt(index))
                            },
                        )
                    }
                }
                item(key = "accent-color") {
                    val seedColor = state.seedColor
                    CardSegmentContainer(isFirst = false, isLast = false) {
                        ArrowPreference(
                            title = stringResource(R.string.theme_accent_color),
                            startAction = { PaletteDots() },
                            endActions = {
                                Text(
                                    text = seedColor?.let { "#%06X".format((it and 0xFFFFFF).toInt()) }
                                        ?: stringResource(R.string.theme_accent_default),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = { showColorPicker = true },
                        )
                    }
                }
            }
            if (blurSupported) {
                item(key = "blur") {
                    CardSegmentContainer(
                        isFirst = false,
                        isLast = false,
                    ) {
                        SwitchPreference(
                            title = stringResource(R.string.theme_enable_blur),
                            summary = stringResource(R.string.theme_enable_blur_summary),
                            checked = state.enableBlur,
                            onCheckedChange = onEnableBlur,
                        )
                    }
                }
            }
            item(key = "strip-name") {
                CardSegmentContainer(isFirst = false, isLast = true) {
                    SwitchPreference(
                        title = stringResource(R.string.strip_name_subtitle),
                        summary = stringResource(R.string.strip_name_subtitle_summary),
                        checked = stripAppNameSubtitle,
                        onCheckedChange = onStripAppNameChange,
                    )
                }
            }
            if (predictiveBackSupported) {
                item(key = "section-interaction") {
                    SectionTitle(
                        text = stringResource(R.string.theme_section_interaction),
                    )
                }
                item(key = "predictive-back") {
                    CardSegmentContainer(isFirst = true, isLast = true) {
                        SwitchPreference(
                            title = stringResource(R.string.theme_predictive_back),
                            summary = stringResource(R.string.theme_predictive_back_summary),
                            checked = state.enablePredictiveBack,
                            onCheckedChange = onEnablePredictiveBack,
                        )
                    }
                }
            }
        }
        ColorPickerDialog(
            show = showColorPicker,
            initialColor = Color(state.seedColor ?: DEFAULT_SEED_COLOR),
            title = stringResource(R.string.theme_custom_color),
            backdrop = backdrop,
            onDismissRequest = { showColorPicker = false },
            onConfirm = { color ->
                showColorPicker = false
                onSeedColor(color.toArgb().toLong() and 0xFFFFFFFFL)
            },
            onResetRequest = {
                showColorPicker = false
                onSeedColor(null)
            },
        )
    }
}

internal fun colorModeIndex(mode: ThemeColorMode): Int = ThemeColorMode.entries.indexOf(mode)

internal fun colorModeAt(index: Int): ThemeColorMode = ThemeColorMode.entries[index.coerceIn(0, ThemeColorMode.entries.lastIndex)]

internal fun colorSourceIndex(source: ThemeColorSource): Int = ThemeColorSource.entries.indexOf(source)

internal fun colorSourceAt(index: Int): ThemeColorSource = ThemeColorSource.entries[index.coerceIn(0, ThemeColorSource.entries.lastIndex)]

@StringRes internal fun colorSourceSummaryRes(source: ThemeColorSource): Int = when (source) {
    ThemeColorSource.DEFAULT -> R.string.theme_color_source_default_summary
    ThemeColorSource.MONET -> R.string.theme_color_source_monet_summary
    ThemeColorSource.CUSTOM -> R.string.theme_color_source_custom_summary
}

internal fun colorSpecIndex(spec: ThemeColorSpec): Int = ThemeColorSpec.entries.indexOf(spec)

internal fun colorSpecAt(index: Int): ThemeColorSpec =
    ThemeColorSpec.entries[index.coerceIn(0, ThemeColorSpec.entries.lastIndex)]

@StringRes internal fun paletteStyleRes(style: ThemePaletteStyle): Int = when (style) {
    ThemePaletteStyle.TONAL_SPOT -> R.string.theme_palette_tonal_spot
    ThemePaletteStyle.NEUTRAL -> R.string.theme_palette_neutral
    ThemePaletteStyle.VIBRANT -> R.string.theme_palette_vibrant
    ThemePaletteStyle.EXPRESSIVE -> R.string.theme_palette_expressive
    ThemePaletteStyle.RAINBOW -> R.string.theme_palette_rainbow
    ThemePaletteStyle.FRUIT_SALAD -> R.string.theme_palette_fruit_salad
    ThemePaletteStyle.MONOCHROME -> R.string.theme_palette_monochrome
    ThemePaletteStyle.FIDELITY -> R.string.theme_palette_fidelity
    ThemePaletteStyle.CONTENT -> R.string.theme_palette_content
}

@Composable
private fun PaletteDots(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            MiuixTheme.colorScheme.primary,
            MiuixTheme.colorScheme.secondary,
            MiuixTheme.colorScheme.tertiaryContainer,
        ).forEach { color ->
            Box(
                Modifier
                    .size(10.dp)
                    .background(color, CircleShape),
            )
        }
    }
}
