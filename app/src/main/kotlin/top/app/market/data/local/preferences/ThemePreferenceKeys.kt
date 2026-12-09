package top.app.market.data.local.preferences

import top.app.market.data.local.BooleanPreferenceKey
import top.app.market.data.local.StringPreferenceKey

object ThemePreferenceKeys {
    private const val NS = "theme_preferences"
    val EnableBlur = BooleanPreferenceKey(NS, "enable_blur", true)
    val EnableFloatingBottomBar = BooleanPreferenceKey(NS, "enable_floating_bottom_bar")
    val EnableFloatingBottomBarBlur = BooleanPreferenceKey(NS, "enable_floating_bottom_bar_blur")
    val NavRailExpanded = BooleanPreferenceKey(NS, "nav_rail_expanded")
    val EnablePredictiveBack = BooleanPreferenceKey(NS, "enable_predictive_back", true)
    val PageScale = StringPreferenceKey(NS, "page_scale")
    val EnabledTabs = StringPreferenceKey(NS, "enabled_tabs")
    val AppLanguage = StringPreferenceKey(NS, "app_language")
    val ColorMode = StringPreferenceKey(NS, "color_mode")
    val UseMonet = BooleanPreferenceKey(NS, "use_monet")
    val PureBlack = BooleanPreferenceKey(NS, "amoled_dark")
    val PaletteStyle = StringPreferenceKey(NS, "palette_style")
    val AccentColor = StringPreferenceKey(NS, "accent_color")
}
