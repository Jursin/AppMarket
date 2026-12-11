@file:Suppress("UNUSED", "UNUSED_PARAMETER", "UNUSED_RECEIVER", "UNUSED_PROPERTY", "UNUSED_VARIABLE", "SameParameterValue")
package top.app.market.ui.screen

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import top.app.market.R
import top.app.market.domain.model.theme.ThemeAccentColor
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.platform.isBlurSettingSupported
import top.app.market.platform.isPredictiveBackSupported
import top.app.market.ui.component.CardItem
import top.app.market.ui.component.CardSegmentContainer
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.groupedCardItems
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.SectionTitle
import top.app.market.ui.component.blur.rememberBlurBackdrop
import top.app.market.viewmodel.ThemeSettingsUiState
import top.app.market.viewmodel.ThemeSettingsViewModel
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private data class LanguageOption(
    val code: String?,
    @StringRes val titleRes: Int,
)

@Composable
fun ThemeSettingsScreen(
    viewModel: ThemeSettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themePreferences = koinInject<ThemePreferencesRepository>()
    val appLanguage by themePreferences.appLanguage.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    ThemeSettingsContent(
        state = state,
        appLanguage = appLanguage,
        onLanguageChange = { code ->
            coroutineScope.launch { themePreferences.setAppLanguage(code) }
        },
        onBack = onBack,
        onEnableBlur = viewModel::setEnableBlur,
        onEnablePredictiveBack = viewModel::setEnablePredictiveBack,
        onColorMode = viewModel::setColorMode,
        onUseMonet = viewModel::setUseMonet,
        onPaletteStyle = viewModel::setPaletteStyle,
        onAccentColor = viewModel::setAccentColor,
        onPureBlack = viewModel::setPureBlack,
        blurSupported = isBlurSettingSupported(),
        predictiveBackSupported = isPredictiveBackSupported(),
        modifier = modifier,
    )
}

@Composable
private fun ThemeSettingsContent(
    state: ThemeSettingsUiState,
    appLanguage: String?,
    onLanguageChange: (String?) -> Unit,
    onBack: () -> Unit,
    onEnableBlur: (Boolean) -> Unit,
    onEnablePredictiveBack: (Boolean) -> Unit,
    onColorMode: (ThemeColorMode) -> Unit,
    onUseMonet: (Boolean) -> Unit,
    onPaletteStyle: (ThemePaletteStyle) -> Unit,
    onAccentColor: (ThemeAccentColor) -> Unit,
    onPureBlack: (Boolean) -> Unit,
    blurSupported: Boolean,
    predictiveBackSupported: Boolean,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val backdrop = rememberBlurBackdrop()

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
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection),
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
            ),
        ) {
            item(key = "language") {
                CardSegmentContainer(isFirst = true, isLast = true) {
                    GlassDropdownPreference(
                        backdrop = backdrop,
                        title = stringResource(R.string.language),
                        items = languageOptions.map { stringResource(it.titleRes) },
                        selectedIndex = languageOptions.indexOfFirst { it.code == appLanguage }
                            .takeIf { it >= 0 } ?: 0,
                        onSelectedIndexChange = { onLanguageChange(languageOptions[it].code) },
                    )
                }
            }
            item(key = "section-colors") {
                SectionTitle(
                    text = stringResource(R.string.theme_section_colors),
                )
            }
            item(key = "color-mode") {
                CardSegmentContainer(isFirst = true, isLast = false) {
                    GlassDropdownPreference(
                        backdrop = backdrop,
                        items = listOf(
                            stringResource(R.string.theme_dark_mode_system),
                            stringResource(R.string.theme_dark_mode_light),
                            stringResource(R.string.theme_dark_mode_dark),
                        ),
                        selectedIndex = ThemeColorMode.entries.indexOf(state.colorMode),
                        title = stringResource(R.string.theme_dark_mode),
                        onSelectedIndexChange = { onColorMode(ThemeColorMode.entries[it]) },
                    )
                }
            }
            item(key = "use-monet") {
                CardSegmentContainer(isFirst = false, isLast = !state.useMonet) {
                    SwitchPreference(
                        title = stringResource(R.string.theme_use_monet),
                        checked = state.useMonet,
                        onCheckedChange = onUseMonet,
                    )
                }
            }
            item(key = "monet-options") {
                AnimatedVisibility(
                    visible = state.useMonet,
                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                ) {
                    CardSegmentContainer(isFirst = false, isLast = true) {
                        Column {
                            GlassDropdownPreference(
                                backdrop = backdrop,
                                items = ThemePaletteStyle.entries.map { stringResource(paletteStyleRes(it)) },
                                selectedIndex = ThemePaletteStyle.entries.indexOf(state.paletteStyle),
                                title = stringResource(R.string.theme_palette_style),
                                onSelectedIndexChange = { onPaletteStyle(ThemePaletteStyle.entries[it]) },
                            )
                            GlassDropdownPreference(
                                backdrop = backdrop,
                                items = ThemeAccentColor.entries.map { stringResource(accentColorRes(it)) },
                                selectedIndex = ThemeAccentColor.entries.indexOf(state.accentColor),
                                title = stringResource(R.string.theme_accent_color),
                                onSelectedIndexChange = { onAccentColor(ThemeAccentColor.entries[it]) },
                            )
                            SwitchPreference(
                                title = stringResource(R.string.theme_pure_black),
                                summary = stringResource(R.string.theme_pure_black_summary),
                                checked = state.pureBlack,
                                onCheckedChange = onPureBlack,
                            )
                        }
                    }
                }
            }
            item(key = "section-interface") {
                SectionTitle(text = stringResource(R.string.theme_section_interface))
            }
            groupedCardItems(
                keyPrefix = "themeInterface",
                items = buildList {
                    if (blurSupported) {
                        add(CardItem("blur") {
                            SwitchPreference(
                                title = stringResource(R.string.theme_enable_blur),
                                summary = stringResource(R.string.theme_enable_blur_summary),
                                checked = state.enableBlur,
                                onCheckedChange = onEnableBlur,
                            )
                        })
                    }
                    if (predictiveBackSupported) {
                        add(CardItem("predictive-back") {
                            SwitchPreference(
                                title = stringResource(R.string.theme_predictive_back),
                                summary = stringResource(R.string.theme_predictive_back_summary),
                                checked = state.enablePredictiveBack,
                                onCheckedChange = onEnablePredictiveBack,
                            )
                        })
                    }
                },
            )
        }
    }
}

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

@StringRes internal fun accentColorRes(color: ThemeAccentColor): Int = when (color) {
    ThemeAccentColor.DEFAULT -> R.string.theme_accent_default
    ThemeAccentColor.BLUE -> R.string.theme_accent_blue
    ThemeAccentColor.PURPLE -> R.string.theme_accent_purple
    ThemeAccentColor.PINK -> R.string.theme_accent_pink
    ThemeAccentColor.RED -> R.string.theme_accent_red
    ThemeAccentColor.ORANGE -> R.string.theme_accent_orange
    ThemeAccentColor.YELLOW -> R.string.theme_accent_yellow
    ThemeAccentColor.GREEN -> R.string.theme_accent_green
    ThemeAccentColor.TEAL -> R.string.theme_accent_teal
}
