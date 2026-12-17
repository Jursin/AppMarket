package top.app.market.ui.navigation

import kotlinx.serialization.Serializable
import top.app.market.domain.model.market.AppSource
import top.yukonga.miuix.kmp.nav.core.NavKey

@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Main : Route

    @Serializable
    data class AppDetail(
        val appId: Long,
        val packageName: String,
        val displayName: String,
        val externalQuery: String? = null,
        val source: AppSource = AppSource.XIAOMI,
    ) : Route

    @Serializable
    data class HistoricalVersions(
        val appId: Long,
        val packageName: String,
        val displayName: String,
        val source: AppSource = AppSource.XIAOMI,
    ) : Route

    @Serializable
    data object DeviceProfile : Route

    @Serializable
    data object IgnoredApps : Route

    @Serializable
    data object UpdateHistory : Route

    @Serializable
    data object InstallHistory : Route

    @Serializable
    data object DownloadingApps : Route

    @Serializable
    data object AppUpdates : Route

    @Serializable
    data object AppSources : Route

    @Serializable
    data object UpdateSettings : Route

    @Serializable
    data object InstallerSettings : Route

    @Serializable
    data object InstalledApps : Route

    @Serializable
    data object About : Route

    @Serializable
    data object ThemeSettings : Route

    @Serializable
    data object License : Route
}
