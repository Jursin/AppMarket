package top.app.market.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import top.app.market.data.remote.appchina.AppchinaApi
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.domain.model.market.HistoricalVersionPage
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.repository.AppchinaRepository
import top.app.market.domain.repository.InstalledPackagesRepository

internal class AppchinaRepositoryImpl(
    private val api: AppchinaApi,
    private val installedPackages: InstalledPackagesRepository,
) : AppchinaRepository {
    override suspend fun search(keyword: String, page: Int): SearchPage = withContext(Dispatchers.Default) {
        api.search(keyword, page)
    }

    override suspend fun appDetail(appId: Long, packageName: String): AppDetail = withContext(Dispatchers.Default) {
        api.appDetail(appId, packageName)
    }

    override suspend fun appComments(app: MarketAppInfo, page: Int): AppComments = withContext(Dispatchers.Default) {
        api.appComments(app, page)
    }

    override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        api.downloadMeta(app)
    }

    override suspend fun historicalVersions(appId: Long, packageName: String, offset: Int): HistoricalVersionPage =
        withContext(Dispatchers.Default) {
            api.historicalVersions(appId, packageName, offset)
        }

    override fun historicalDownloadMeta(version: HistoricalVersion): DownloadMeta =
        api.historicalDownloadMeta(version)

    override suspend fun checkUpdates(): List<MarketAppInfo> = withContext(Dispatchers.Default) {
        val installed = installedPackages.installed()
            .filter { it.packageName.isNotBlank() && it.versionCode > 0L }
        if (installed.isEmpty()) return@withContext emptyList()
        val results = parallel(installed) { local ->
            val found = latestFor(local.packageName) ?: return@parallel null
            if (found.versionCode > local.versionCode) {
                val latest = enrich(found)
                latest.takeIf { it.versionCode > local.versionCode }?.copy(
                    installedVersionCode = local.versionCode,
                    installedVersionName = local.versionName,
                    installedSplits = local.splits,
                    isSystemApp = local.isSystemApp,
                )
            } else {
                null
            }
        }
        val firstFailure = results.firstOrNull()?.exceptionOrNull()
        if (firstFailure != null && results.none { it.isSuccess }) throw firstFailure
        results.mapNotNull { it.getOrNull() }
    }

    private suspend fun latestFor(packageName: String): MarketAppInfo? =
        api.search(packageName, 0).items.firstOrNull {
            it.packageName.equals(packageName, ignoreCase = true) && it.versionCode > 0L
        }

    /** 搜索结果没有版本名与更新日志，命中更新后再读取一次详情；失败时退回搜索结果。 */
    private suspend fun enrich(app: MarketAppInfo): MarketAppInfo =
        try {
            api.appDetail(app.appId, app.packageName).app
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            app
        }

    private suspend fun <T, R> parallel(items: List<T>, block: suspend (T) -> R): List<Result<R>> = coroutineScope {
        items.chunked(4).flatMap { batch ->
            batch.map { item ->
                async {
                    try {
                        Result.success(block(item))
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        Result.failure(error)
                    }
                }
            }.awaitAll()
        }
    }
}
