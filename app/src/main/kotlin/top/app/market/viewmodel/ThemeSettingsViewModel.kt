package top.app.market.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import top.app.market.domain.model.theme.ThemeAccentColor
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.app.market.domain.repository.ThemePreferencesRepository

@Immutable
data class ThemeSettingsUiState(
    val enableBlur: Boolean = true,
    val enablePredictiveBack: Boolean = true,
    val colorMode: ThemeColorMode = ThemeColorMode.SYSTEM,
    val useMonet: Boolean = false,
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TONAL_SPOT,
    val accentColor: ThemeAccentColor = ThemeAccentColor.DEFAULT,
    val pureBlack: Boolean = false,
)

class ThemeSettingsViewModel(
    private val preferences: ThemePreferencesRepository,
) : ViewModel() {
    private val appearance: Flow<ThemeSettingsUiState> = combine(
        preferences.enableBlur,
        preferences.enablePredictiveBack,
        preferences.colorMode,
        preferences.useMonet,
        preferences.pureBlack,
    ) { blur, predictiveBack, mode, monet, pureBlack ->
        ThemeSettingsUiState(
            enableBlur = blur,
            enablePredictiveBack = predictiveBack,
            colorMode = mode,
            useMonet = monet,
            pureBlack = pureBlack,
        )
    }

    private val colors: Flow<ThemeSettingsUiState> = combine(
        preferences.paletteStyle,
        preferences.accentColor,
    ) { style, accent ->
        ThemeSettingsUiState(paletteStyle = style, accentColor = accent)
    }

    val uiState: StateFlow<ThemeSettingsUiState> = combine(appearance, colors) { base, color ->
        base.copy(paletteStyle = color.paletteStyle, accentColor = color.accentColor)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeSettingsUiState())

    fun setEnableBlur(value: Boolean) = persist { preferences.setEnableBlur(value) }
    fun setEnablePredictiveBack(value: Boolean) = persist { preferences.setEnablePredictiveBack(value) }
    fun setColorMode(value: ThemeColorMode) = persist { preferences.setColorMode(value) }
    fun setUseMonet(value: Boolean) = persist { preferences.setUseMonet(value) }
    fun setPaletteStyle(value: ThemePaletteStyle) = persist { preferences.setPaletteStyle(value) }
    fun setAccentColor(value: ThemeAccentColor) = persist { preferences.setAccentColor(value) }
    fun setPureBlack(value: Boolean) = persist { preferences.setPureBlack(value) }

    private fun persist(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
