package top.app.market.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import top.app.market.domain.model.theme.ThemeAccentColor
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle as MiuixPaletteStyle

private val TabularTextStyles: TextStyles =
    defaultTextStyles().let { base ->
        fun TextStyle.tabular() = copy(fontFeatureSettings = "\"thum\" 1, \"tnum\" 1")
        base.copy(
            main = base.main.tabular(),
            paragraph = base.paragraph.tabular(),
            body1 = base.body1.tabular(),
            body2 = base.body2.tabular(),
            button = base.button.tabular(),
            footnote1 = base.footnote1.tabular(),
            footnote2 = base.footnote2.tabular(),
            headline1 = base.headline1.tabular(),
            headline2 = base.headline2.tabular(),
            subtitle = base.subtitle.tabular(),
            title1 = base.title1.tabular(),
            title2 = base.title2.tabular(),
            title3 = base.title3.tabular(),
            title4 = base.title4.tabular(),
        )
    }

@Composable
fun AppTheme(
    colorMode: ThemeColorMode,
    useMonet: Boolean,
    paletteStyle: ThemePaletteStyle,
    accentColor: ThemeAccentColor,
    pureBlack: Boolean,
    content: @Composable () -> Unit,
) {
    val isDark = when (colorMode) {
        ThemeColorMode.SYSTEM -> isSystemInDarkTheme()
        ThemeColorMode.LIGHT -> false
        ThemeColorMode.DARK -> true
    }
    val mode = when {
        useMonet && isDark -> ColorSchemeMode.MonetDark
        useMonet -> ColorSchemeMode.MonetLight
        isDark -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.Light
    }
    val keyColor = when {
        !useMonet -> null
        accentColor != ThemeAccentColor.DEFAULT -> Color(accentColor.seedColor!!)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> colorResource(android.R.color.system_accent1_500)
        else -> Color(0xFF3482FF)
    }
    val miuixPaletteStyle = when (paletteStyle) {
        ThemePaletteStyle.TONAL_SPOT -> MiuixPaletteStyle.TonalSpot
        ThemePaletteStyle.NEUTRAL -> MiuixPaletteStyle.Neutral
        ThemePaletteStyle.VIBRANT -> MiuixPaletteStyle.Vibrant
        ThemePaletteStyle.EXPRESSIVE -> MiuixPaletteStyle.Expressive
        ThemePaletteStyle.RAINBOW -> MiuixPaletteStyle.Rainbow
        ThemePaletteStyle.FRUIT_SALAD -> MiuixPaletteStyle.FruitSalad
        ThemePaletteStyle.MONOCHROME -> MiuixPaletteStyle.Monochrome
        ThemePaletteStyle.FIDELITY -> MiuixPaletteStyle.Fidelity
        ThemePaletteStyle.CONTENT -> MiuixPaletteStyle.Content
    }
    val controller = remember(mode, keyColor, miuixPaletteStyle) {
        ThemeController(
            colorSchemeMode = mode,
            keyColor = keyColor,
            colorSpec = ThemeColorSpec.Spec2025,
            paletteStyle = miuixPaletteStyle,
        )
    }
    val colors = controller.currentColors()
    val themedColors = remember(colors, isDark, pureBlack) {
        val usePureBlack = useMonet && isDark && pureBlack
        val base = if (usePureBlack) colors.copy(background = Color.Black, surface = Color.Black) else colors
        base.copy(windowDimming = Color.Black.copy(alpha = 0.6f))
    }
    MiuixTheme(controller = controller, textStyles = TabularTextStyles) {
        MiuixTheme(colors = themedColors) {
            content()
        }
    }
}
