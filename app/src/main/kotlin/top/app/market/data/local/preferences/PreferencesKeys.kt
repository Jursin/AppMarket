package top.app.market.data.local.preferences

import top.app.market.data.local.BooleanPreferenceKey
import top.app.market.data.local.StringPreferenceKey

internal object InstallerPreferenceKeys {
    private const val Namespace = "installer_prefs"

    val Mode = StringPreferenceKey(Namespace, "mode")
    val ThirdPartyInstallerPackage = StringPreferenceKey(Namespace, "custom_pkg")
    val FallbackMode = StringPreferenceKey(Namespace, "fallback_mode")
    val FallbackThirdPartyPackage = StringPreferenceKey(Namespace, "fallback_third_party_pkg")
    val SaveToDownloads = BooleanPreferenceKey(Namespace, "save_to_downloads", default = false)
    val AutoLaunchConfirmUi = BooleanPreferenceKey(Namespace, "auto_launch_confirm_ui", default = true)
    val SaveToDownloadsMigrated = BooleanPreferenceKey(Namespace, "save_to_downloads_migrated")
    val LegacyDeleteAfterInstall = BooleanPreferenceKey(Namespace, "delete_after_install")
    val UserActionNotRequired = BooleanPreferenceKey(Namespace, "user_action_not_required", default = false)
    val DeltaUpdate = BooleanPreferenceKey(Namespace, "delta_update", default = true)
    val AttributionMode = StringPreferenceKey(Namespace, "attribution_mode")
    val AttributionCustomPackage = StringPreferenceKey(Namespace, "attribution_custom_pkg")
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
    val RemoveSearchAds = BooleanPreferenceKey(NS, "remove_search_ads")
    val FilterQuickGames = BooleanPreferenceKey(NS, "filter_quick_games")
    val FilterReservationApps = BooleanPreferenceKey(NS, "filter_reservation_apps")
    val ShowAppComments = BooleanPreferenceKey(NS, "show_app_comments")
    val ShowSameDeveloper = BooleanPreferenceKey(NS, "show_same_developer")
    val ShowPromotions = BooleanPreferenceKey(NS, "show_promotions")
    val BackgroundCheckIntervalHours = StringPreferenceKey(NS, "background_check_interval_hours")
    val SearchSources = StringPreferenceKey(NS, "search_sources")
    val CategorySource = StringPreferenceKey(NS, "category_source")
    val UpdateSource = StringPreferenceKey(NS, "update_source")
    val FDroidMirror = StringPreferenceKey(NS, "fdroid_mirror")
    val PermanentIgnores = StringPreferenceKey(NS, "permanent_ignores")
    val OnceIgnores = StringPreferenceKey(NS, "once_ignores")
    val CachedUpdates = StringPreferenceKey(NS, "cached_updates")
}
