package top.app.market.data.local.preferences

import top.app.market.data.local.BooleanPreferenceKey
import top.app.market.data.local.StringPreferenceKey

internal object InstallerPreferenceKeys {
    private const val NAMESPACE = "installer_prefs"

    val Mode = StringPreferenceKey(NAMESPACE, "mode")
    val ThirdPartyInstallerPackage = StringPreferenceKey(NAMESPACE, "custom_pkg")
    val FallbackMode = StringPreferenceKey(NAMESPACE, "fallback_mode")
    val FallbackThirdPartyPackage = StringPreferenceKey(NAMESPACE, "fallback_third_party_pkg")
    val SaveToDownloads = BooleanPreferenceKey(NAMESPACE, "save_to_downloads", default = false)
    val AutoLaunchConfirmUi = BooleanPreferenceKey(NAMESPACE, "auto_launch_confirm_ui", default = true)
    val SaveToDownloadsMigrated = BooleanPreferenceKey(NAMESPACE, "save_to_downloads_migrated")
    val LegacyDeleteAfterInstall = BooleanPreferenceKey(NAMESPACE, "delete_after_install")
    val UserActionNotRequired = BooleanPreferenceKey(NAMESPACE, "user_action_not_required", default = false)
    val DeltaUpdate = BooleanPreferenceKey(NAMESPACE, "delta_update", default = true)
    val AttributionMode = StringPreferenceKey(NAMESPACE, "attribution_mode")
    val AttributionCustomPackage = StringPreferenceKey(NAMESPACE, "attribution_custom_pkg")
}

object ThemePreferenceKeys {
    private const val NS = "theme_preferences"

    val EnableBlur = BooleanPreferenceKey(NS, "enable_blur", true)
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

object UpdatePreferenceKeys {
    private const val NS = "update_preferences"

    val ShowSystemUpdates = BooleanPreferenceKey(NS, "show_system_updates", true)
    val BackgroundCheckIntervalHours = StringPreferenceKey(NS, "background_check_interval_hours")
    val SearchSources = StringPreferenceKey(NS, "search_sources")
    val CategorySource = StringPreferenceKey(NS, "category_source")
    val UpdateSource = StringPreferenceKey(NS, "update_source")
    val FDroidMirror = StringPreferenceKey(NS, "fdroid_mirror")
    val PermanentIgnores = StringPreferenceKey(NS, "permanent_ignores")
    val OnceIgnores = StringPreferenceKey(NS, "once_ignores")
    val CachedUpdates = StringPreferenceKey(NS, "cached_updates")
}
