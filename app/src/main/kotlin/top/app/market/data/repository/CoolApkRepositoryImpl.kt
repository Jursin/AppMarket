package top.app.market.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import top.app.market.R
import top.app.market.data.remote.coolapk.CoolApkApi
import top.app.market.domain.exception.AppNotListedException
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.download.DownloadPart
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.repository.CoolApkRepository
import top.app.market.domain.repository.InstalledPackagesRepository
import top.app.market.platform.AppStrings

internal class CoolApkRepositoryImpl(
    private val api: CoolApkApi,
    private val installedPackages: InstalledPackagesRepository,
) : CoolApkRepository {

    override suspend fun search(keyword: String, page: Int): SearchPage = withContext(Dispatchers.Default) {
        api.search(keyword, page)
    }

    override suspend fun rankedApps(games: Boolean, page: Int): SearchPage = withContext(Dispatchers.Default) {
        api.rankList(games, page)
    }

    override suspend fun appDetail(appId: Long, packageName: String): AppDetail = withContext(Dispatchers.Default) {
        val idOrPackage = packageName.trim().ifBlank { appId.takeIf { it > 0L }?.toString().orEmpty() }
        val detail = api.detail(idOrPackage)
        val installed = runCatching { installedPackages.installedPackage(detail.info.packageName) }.getOrNull()
        val app = if (installed == null) detail.info else detail.info.withInstalled(installed)
        AppDetail(
            app = app,
            brief = detail.brief,
            introduction = detail.introduction,
            changeLog = detail.changeLog,
            category = detail.info.category,
            ageClassification = "",
            downloadCount = detail.info.downloadCount,
            registrationNum = "",
            updateTime = detail.updateTimeMillis,
            privacyUrl = "",
            screenshots = detail.screenshots,
            commentCount = detail.commentCount,
            comments = emptyList(),
        )
    }

    override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        val detail = api.detail(app.packageName.trim().ifBlank { app.appId.toString() })
        if (!detail.downloadable) {
            throw MarketException(detail.info.downloadBlockReason.ifBlank { AppStrings.get(R.string.err_coolapk_no_download) })
        }
        val resolvedInfo = detail.info
        val appId = resolvedInfo.appId.takeIf { it > 0L } ?: app.appId
        val versionCode = resolvedInfo.versionCode.takeIf { it > 0L } ?: app.versionCode
        if (appId <= 0L || versionCode <= 0L) throw MarketException(AppStrings.get(R.string.err_coolapk_incomplete_params))
        val downloadUrl = api.resolveDownloadUrl(
            packageName = resolvedInfo.packageName,
            appId = appId,
            versionCode = versionCode,
        )
        DownloadMeta(
            appId = appId,
            packageName = resolvedInfo.packageName,
            displayName = resolvedInfo.displayName,
            versionName = resolvedInfo.versionName,
            versionCode = versionCode,
            url = downloadUrl,
            size = resolvedInfo.apkSize,
            parts = listOf(DownloadPart("", "base", downloadUrl, resolvedInfo.apkSize, detail.apkMd5)),
            icon = resolvedInfo.icon,
            changeLog = resolvedInfo.changeLog,
            source = AppSource.COOLAPK,
        )
    }

    override suspend fun checkUpdates(): List<MarketAppInfo> = withContext(Dispatchers.Default) {
        val installed = installedPackages.installed()
            .filter { it.packageName.isNotBlank() && it.versionCode > 0L }
            .distinctBy { it.packageName.lowercase() }
        if (installed.isEmpty()) return@withContext emptyList()
        coroutineScope {
            installed.chunked(4).flatMap { batch ->
                batch.map { local ->
                    async {
                        val remote = findApp(local.packageName) ?: return@async null
                        if (remote.versionCode <= local.versionCode || remote.downloadBlockReason.isNotBlank()) {
                            null
                        } else {
                            remote.withInstalled(local)
                        }
                    }
                }.awaitAll().filterNotNull()
            }
        }
    }

    private suspend fun findApp(packageName: String): MarketAppInfo? = try {
        api.detail(packageName).info
    } catch (_: AppNotListedException) {
        null
    } catch (error: MarketException) {
        val message = error.message.orEmpty()
        val notListed = message == AppStrings.get(R.string.err_coolapk_not_listed) ||
            message.contains("不存在") || message.contains("未收录") || message.contains("找不到")
        if (notListed) null else throw error
    }
}

private fun MarketAppInfo.withInstalled(installed: InstalledPackage): MarketAppInfo = copy(
    isSystemApp = installed.isSystemApp,
    installedVersionName = installed.versionName,
    installedVersionCode = installed.versionCode,
    installedOldApkHash = installed.oldApkHash,
    installedBaseApkPath = installed.baseApkPath,
    installedSplits = installed.splits,
)
