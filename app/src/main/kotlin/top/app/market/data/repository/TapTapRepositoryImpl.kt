package top.app.market.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.app.market.R
import top.app.market.data.remote.taptap.TapTapApi
import top.app.market.data.remote.taptap.TapTapAppRecord
import top.app.market.data.remote.taptap.TapTapDetailRecord
import top.app.market.data.remote.taptap.TapTapRecommendationRecord
import top.app.market.data.remote.taptap.TapTapSearchHit
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.download.DownloadPart
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppScreenshot
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.GameRanking
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.ScreenshotOrientation
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.repository.InstalledApkHashRepository
import top.app.market.domain.repository.InstalledPackagesRepository
import top.app.market.domain.repository.InstallerPreferencesRepository
import top.app.market.domain.repository.TapTapRepository
import top.app.market.platform.AppStrings

internal class TapTapRepositoryImpl(
    private val api: TapTapApi,
    private val installedPackages: InstalledPackagesRepository,
    private val installedApkHash: InstalledApkHashRepository,
    private val installerPreferences: InstallerPreferencesRepository,
) : TapTapRepository {
    private val recordsByPackage = mutableMapOf<String, TapTapAppRecord>()
    private val recordsById = mutableMapOf<Long, TapTapAppRecord>()

    override suspend fun search(keyword: String, page: Int): SearchPage = withContext(Dispatchers.Default) {
        val [hits, hasMore] = api.search(keyword, page)
        val records = api.apps(hits.map(TapTapSearchHit::packageName))
        records.forEach(::remember)
        val byPackage = records.associateBy { it.packageName.lowercase() }
        SearchPage(
            items = hits.map { hit ->
                byPackage[hit.packageName.lowercase()]?.toApp()
                    ?: hit.toFallbackApp()
            },
            hasMore = hasMore,
        )
    }

    override suspend fun appDetail(appId: Long, packageName: String): AppDetail = withContext(Dispatchers.Default) {
        val resolvedId = appId.takeIf { it > 0L }
            ?: recordsByPackage[packageName.lowercase()]?.appId
            ?: api.apps(listOf(packageName)).firstOrNull()?.also(::remember)?.appId
            ?: throw MarketException(AppStrings.get(R.string.err_taptap_not_listed))
        val detail = api.detail(resolvedId)
        val delivery = api.apps(listOf(detail.app.packageName)).firstOrNull()
        val merged = detail.app.withDelivery(delivery)
        remember(merged)
        val installed = installedPackages.installedPackage(merged.packageName)
        detail.toAppDetail(
            if (installed == null) merged.toApp() else merged.toApp().withInstalled(installed),
        )
    }

    override suspend fun appComments(app: MarketAppInfo, page: Int): AppComments = withContext(Dispatchers.Default) {
        val resolvedId = app.appId.takeIf { it > 0L && app.source == AppSource.TAPTAP }
            ?: recordsByPackage[app.packageName.lowercase()]?.appId
            ?: api.apps(listOf(app.packageName)).firstOrNull()?.also(::remember)?.appId
            ?: throw MarketException(AppStrings.get(R.string.err_taptap_not_listed))
        api.appComments(resolvedId, page)
    }

    override suspend fun rankedGames(ranking: GameRanking, page: Int, pageSize: Int): SearchPage =
        withContext(Dispatchers.Default) {
            val [recommendations, hasMore] = api.ranking(ranking.tapTapType, page, pageSize)
            val records = api.apps(recommendations.map(TapTapRecommendationRecord::packageName))
            records.forEach(::remember)
            val byPackage = records.associateBy { it.packageName.lowercase() }
            SearchPage(
                items = recommendations.map { byPackage[it.packageName.lowercase()]?.toApp() ?: it.toFallbackApp() },
                hasMore = hasMore,
            )
        }

    override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        downloadMetaOf(app)
    }

    override suspend fun downloadUpdateMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        // 下载时重新读取安装信息，避免更新列表中的旧路径对应已被替换的 APK。
        val local = installedPackages.installedPackage(app.packageName)
        val basePath = local?.baseApkPath.orEmpty()
        val canPatch = installerPreferences.deltaUpdateEnabled() && local != null &&
                (local.splits.isBlank() || local.splits == "0") && basePath.isNotBlank()
        val hash = if (canPatch) installedApkHash.tapTap(basePath) else ""
        downloadMetaOf(app, hash).copy(installedBaseApkPath = basePath)
    }

    override suspend fun checkUpdates(): List<MarketAppInfo> = withContext(Dispatchers.Default) {
        val installed = installedPackages.installed()
            .filter { it.packageName.isNotBlank() && it.versionCode > 0L }
        if (installed.isEmpty()) return@withContext emptyList()
        val byPackage = installed.associateBy { it.packageName.lowercase() }
        val remotes = installed.chunked(UPDATE_BATCH_SIZE)
            .flatMap { batch -> api.apps(batch.map(InstalledPackage::packageName)) }
        remotes.asSequence()
            .onEach(::remember)
            .mapNotNull { remote ->
                val local = byPackage[remote.packageName.lowercase()] ?: return@mapNotNull null
                if (remote.apkId <= 0L || remote.versionCode <= local.versionCode) return@mapNotNull null
                remote.toApp().withInstalled(local)
            }
            .distinctBy { it.packageName.lowercase() }
            .toList()
    }

    private suspend fun downloadMetaOf(app: MarketAppInfo, apkHash: String = ""): DownloadMeta {
        val record = api.apps(listOf(app.packageName)).firstOrNull()
            ?: recordsByPackage[app.packageName.lowercase()]
            ?: throw MarketException(AppStrings.get(R.string.err_taptap_not_listed))
        remember(record)
        val apk = api.apk(record.apkId, apkHash)
        val versionCode = apk.versionCode.takeIf { it > 0L } ?: record.versionCode
        val versionName = apk.versionName.ifBlank { record.versionName }
        val size = apk.size.takeIf { it > 0L } ?: record.apkSize
        return DownloadMeta(
            appId = record.appId,
            packageName = record.packageName,
            displayName = record.displayName,
            versionName = versionName,
            versionCode = versionCode,
            url = apk.url,
            size = size,
            parts = listOf(
                DownloadPart(
                    name = "",
                    type = "base",
                    url = apk.url,
                    size = size,
                    hash = apk.md5.ifBlank { record.md5 },
                    patch = apk.patch,
                )
            ),
            installedBaseApkPath = app.installedBaseApkPath,
            icon = record.icon.ifBlank { app.icon },
            changeLog = record.changeLog,
            source = AppSource.TAPTAP,
        )
    }

    private fun remember(record: TapTapAppRecord) {
        recordsByPackage[record.packageName.lowercase()] = record
        if (record.appId > 0L) recordsById[record.appId] = record
    }

    private fun TapTapAppRecord.toApp(): MarketAppInfo = MarketAppInfo(
        appId = appId,
        packageName = packageName,
        displayName = displayName,
        publisherName = publisherName,
        versionName = versionName,
        versionCode = versionCode,
        icon = icon,
        apkSize = apkSize,
        ratingScore = rating,
        changeLog = changeLog,
        openLink = "https://www.taptap.cn/app/$appId",
        source = AppSource.TAPTAP,
        category = category,
        downloadCount = downloadCount,
    )

    private fun TapTapSearchHit.toFallbackApp(): MarketAppInfo = MarketAppInfo(
        appId = appId,
        packageName = packageName,
        displayName = displayName,
        publisherName = "",
        versionName = "",
        versionCode = 0L,
        icon = icon,
        apkSize = 0L,
        ratingScore = rating,
        openLink = "https://www.taptap.cn/app/$appId",
        source = AppSource.TAPTAP,
        category = category,
    )

    private fun TapTapRecommendationRecord.toFallbackApp(): MarketAppInfo = MarketAppInfo(
        appId = appId,
        packageName = packageName,
        displayName = displayName,
        publisherName = "",
        versionName = "",
        versionCode = 0L,
        icon = icon,
        apkSize = 0L,
        ratingScore = rating,
        changeLog = recommendation,
        openLink = "https://www.taptap.cn/app/$appId",
        source = AppSource.TAPTAP,
        category = category,
    )

    private fun MarketAppInfo.withInstalled(installed: InstalledPackage): MarketAppInfo = copy(
        isSystemApp = installed.isSystemApp,
        installedVersionName = installed.versionName,
        installedVersionCode = installed.versionCode,
        installedOldApkHash = installed.oldApkHash,
        installedBaseApkPath = installed.baseApkPath,
        installedSplits = installed.splits,
    )

    private fun TapTapAppRecord.withDelivery(delivery: TapTapAppRecord?): TapTapAppRecord {
        if (delivery == null) return this
        return copy(
            versionName = delivery.versionName.ifBlank { versionName },
            versionCode = delivery.versionCode.takeIf { it > 0L } ?: versionCode,
            apkSize = delivery.apkSize.takeIf { it > 0L } ?: apkSize,
            apkId = delivery.apkId.takeIf { it > 0L } ?: apkId,
            md5 = delivery.md5.ifBlank { md5 },
            changeLog = delivery.changeLog.ifBlank { changeLog },
        )
    }

    private fun TapTapDetailRecord.toAppDetail(appInfo: MarketAppInfo): AppDetail = AppDetail(
        app = appInfo,
        brief = developerNote,
        introduction = app.description,
        changeLog = app.changeLog,
        category = app.category,
        ageClassification = "",
        downloadCount = app.downloadCount,
        registrationNum = registrationName,
        updateTime = updatedAt,
        privacyUrl = privacyUrl,
        screenshots = screenshots.map { image ->
            AppScreenshot(
                url = image.url,
                orientation = if (image.width > image.height) {
                    ScreenshotOrientation.LANDSCAPE
                } else {
                    ScreenshotOrientation.PORTRAIT
                },
                expandedUrl = image.originalUrl,
            )
        },
        commentCount = app.commentCount,
        comments = emptyList(),
    )

    private companion object {
        const val UPDATE_BATCH_SIZE = 40
    }
}
