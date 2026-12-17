package top.app.market.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import top.app.market.R
import top.app.market.data.remote.wandoujia.WandoujiaApi
import top.app.market.data.remote.wandoujia.wandoujiaDownloadMeta
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.domain.model.market.HistoricalVersionPage
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.repository.InstalledPackagesRepository
import top.app.market.domain.repository.WandoujiaRepository
import top.app.market.platform.AppStrings

internal class WandoujiaRepositoryImpl(
    private val api: WandoujiaApi,
    private val installedPackages: InstalledPackagesRepository,
) : WandoujiaRepository {
    override suspend fun search(keyword: String, page: Int): SearchPage = withContext(Dispatchers.Default) {
        val result = api.search(keyword, page)
        // 豌豆荚搜索列表接口不返回公司名（seller 仅在详情接口），这里并发补详情里的公司名，
        // 以便搜索结果第二行和应用/游戏列表一样显示公司；失败或为空时保留空串由 UI 回退包名。
        val missing = result.items.filter { it.publisherName.isBlank() && it.appId > 0L }
        if (missing.isEmpty()) return@withContext result
        val sellerById = coroutineScope {
            missing.associate { app ->
                app.appId to async {
                    runCatching { api.appDetail(app.appId).app.publisherName }
                        .getOrDefault("")
                        .takeIf { it.isNotBlank() }
                }
            }.mapValues { [_, deferred] -> deferred.await() }
        }
        result.copy(
            items = result.items.map { app ->
                sellerById[app.appId]?.let { seller ->
                    if (seller.isNotBlank()) app.copy(publisherName = seller) else app
                } ?: app
            },
        )
    }

    override suspend fun appDetail(appId: Long): AppDetail = withContext(Dispatchers.Default) {
        api.appDetail(appId)
    }

    override suspend fun appComments(app: MarketAppInfo, page: Int): AppComments =
        withContext(Dispatchers.Default) {
            val appId = resolveWandoujiaHistoryAppId(app.appId, app.packageName) { query ->
                api.search(query, 0)
            }
            api.appComments(appId, page)
        }

    override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        api.downloadMeta(app)
    }

    override suspend fun checkUpdates(): List<MarketAppInfo> = withContext(Dispatchers.Default) {
        api.checkUpdates(installedPackages.installed())
    }

    override suspend fun historicalVersions(
        appId: Long,
        packageName: String,
        offset: Int,
    ): HistoricalVersionPage = withContext(Dispatchers.Default) {
        val resolvedId = resolveWandoujiaHistoryAppId(appId, packageName) { query ->
            api.search(query, 0)
        }
        api.historicalVersions(resolvedId, packageName, offset)
    }

    override fun historicalDownloadMeta(version: HistoricalVersion): DownloadMeta =
        wandoujiaDownloadMeta(
            appId = version.appId,
            packageName = version.packageName,
            displayName = version.displayName,
            versionName = version.versionName,
            versionCode = version.versionCode,
            icon = version.icon,
            changeLog = "",
            downloadUrl = version.downloadUrl,
            fallbackSize = version.size,
        )
}

internal suspend fun resolveWandoujiaHistoryAppId(
    appId: Long,
    packageName: String,
    searchByPackage: suspend (String) -> SearchPage,
): Long {
    if (appId > 0L) return appId
    val normalized = packageName.trim()
    if (normalized.isEmpty()) throw MarketException(AppStrings.get(R.string.err_wdj_not_listed))
    return searchByPackage(normalized).items
        .firstOrNull { it.packageName.equals(normalized, ignoreCase = true) }
        ?.appId
        ?.takeIf { it > 0L }
        ?: throw MarketException(AppStrings.get(R.string.err_wdj_not_listed))
}
