package top.app.market.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import top.app.market.R
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppCategory
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppSubCategory
import top.app.market.domain.model.market.CategoryOption
import top.app.market.domain.model.market.GameRanking
import top.app.market.domain.model.market.GameSubCategory
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.domain.model.market.HistoricalVersionPage
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.repository.AppchinaRepository
import top.app.market.domain.repository.Box7723Repository
import top.app.market.domain.repository.CoolApkRepository
import top.app.market.domain.repository.FDroidRepository
import top.app.market.domain.repository.Game4399Repository
import top.app.market.domain.repository.GooglePlayRepository
import top.app.market.domain.repository.HonorRepository
import top.app.market.domain.repository.HuaweiRepository
import top.app.market.domain.repository.KuaibaoRepository
import top.app.market.domain.repository.MarketRepository
import top.app.market.domain.repository.MarketSourceRepository
import top.app.market.domain.repository.OppoRepository
import top.app.market.domain.repository.SamsungRepository
import top.app.market.domain.repository.TapTapRepository
import top.app.market.domain.repository.TencentRepository
import top.app.market.domain.repository.VivoRepository
import top.app.market.domain.repository.WandoujiaRepository
import top.app.market.platform.AppStrings

/** Central source router. Capabilities are declared on [AppSource.capabilities]. */
internal class MarketSourceRepositoryImpl(
    private val market: MarketRepository,
    private val vivo: VivoRepository,
    private val wandoujia: WandoujiaRepository,
    private val oppo: OppoRepository,
    private val samsung: SamsungRepository,
    private val honor: HonorRepository,
    private val huawei: HuaweiRepository,
    private val tapTap: TapTapRepository,
    private val box7723: Box7723Repository,
    private val fdroid: FDroidRepository,
    private val izzy: FDroidRepository,
    private val googlePlay: GooglePlayRepository,
    private val tencent: TencentRepository,
    private val coolApk: CoolApkRepository,
    private val kuaibao: KuaibaoRepository,
    private val appchina: AppchinaRepository,
    private val game4399: Game4399Repository,
) : MarketSourceRepository {
    override suspend fun search(source: AppSource, keyword: String, page: Int): SearchPage = when (source) {
        AppSource.XIAOMI -> market.search(keyword, page)
        AppSource.VIVO -> vivo.search(keyword, page)
        AppSource.WANDOUJIA -> wandoujia.search(keyword, page)
        AppSource.OPPO -> oppo.search(keyword, page)
        AppSource.SAMSUNG -> samsung.search(keyword, page)
        AppSource.HONOR -> honor.search(keyword, page)
        AppSource.HUAWEI -> huawei.search(keyword, page)
        AppSource.TAPTAP -> tapTap.search(keyword, page)
        AppSource.BOX7723 -> box7723.search(keyword, page)
        AppSource.FDROID -> fdroid.search(keyword, page)
        AppSource.IZZYONDROID -> izzy.search(keyword, page)
        AppSource.GOOGLE_PLAY -> googlePlay.search(keyword, page)
        AppSource.TENCENT -> tencent.search(keyword, page)
        AppSource.COOLAPK -> coolApk.search(keyword, page)
        AppSource.KUAIBAO -> kuaibao.search(keyword, page)
        AppSource.APPCHINA -> appchina.search(keyword, page)
        AppSource.GAME4399 -> game4399.search(keyword, page)
    }

    override suspend fun categoryApps(
        source: AppSource,
        category: AppCategory,
        subCategory: AppSubCategory,
        ranking: GameRanking,
        gameSubCategory: GameSubCategory,
        optionId: String?,
        page: Int,
    ): SearchPage = when {
        category == AppCategory.GAMES && source == AppSource.TAPTAP -> tapTap.rankedGames(ranking, page)
        source == AppSource.HUAWEI -> huawei.rankedApps(games = category == AppCategory.GAMES, page = page)
        source == AppSource.COOLAPK -> coolApk.rankedApps(games = category == AppCategory.GAMES, page = page)
        source == AppSource.OPPO -> oppo.categoryApps(
            categoryId = optionId ?: oppo.categories(category == AppCategory.GAMES).first().id,
            page = page,
        )

        category == AppCategory.GAMES -> market.categoryApps(gameSubCategory.xiaomiCategoryId, page)
        else -> market.categoryApps(subCategory.xiaomiCategoryId, page)
    }

    override suspend fun categoryOptions(source: AppSource, category: AppCategory): List<CategoryOption> =
        if (source == AppSource.OPPO) oppo.categories(category == AppCategory.GAMES) else emptyList()

    override suspend fun appDetail(
        source: AppSource,
        appId: Long,
        packageName: String,
        externalQuery: String?,
    ): AppDetail = when (source) {
        AppSource.XIAOMI -> market.appDetail(appId, packageName, externalQuery)
        AppSource.VIVO -> vivo.appDetail(
            resolveStoreAppId(source, packageName, appId) { vivo.search(it, 0) },
            packageName,
        )

        AppSource.WANDOUJIA -> wandoujia.appDetail(
            resolveStoreAppId(source, packageName, appId) { wandoujia.search(it, 0) },
        )

        AppSource.OPPO -> oppo.appDetail(appId, packageName, externalQuery)
        AppSource.SAMSUNG -> samsung.appDetail(appId, packageName, externalQuery)
        AppSource.HONOR -> honor.appDetail(appId, packageName)
        AppSource.HUAWEI -> huawei.appDetail(appId, packageName)
        AppSource.TAPTAP -> tapTap.appDetail(appId, packageName)
        AppSource.BOX7723 -> box7723.appDetail(
            resolveStoreAppId(source, packageName, appId) { box7723.search(it, 0) },
        )
        AppSource.FDROID -> fdroid.appDetail(packageName)
        AppSource.IZZYONDROID -> izzy.appDetail(packageName)
        AppSource.GOOGLE_PLAY -> googlePlay.appDetail(packageName)
        AppSource.TENCENT -> tencent.appDetail(packageName)
        AppSource.COOLAPK -> coolApk.appDetail(appId, packageName)
        AppSource.KUAIBAO -> kuaibao.appDetail(
            resolveStoreAppId(source, packageName, appId) { kuaibao.search(it, 0) },
        )
        AppSource.APPCHINA -> appchina.appDetail(appId, packageName)
        AppSource.GAME4399 -> game4399.appDetail(appId, packageName)
    }

    override suspend fun appComments(source: AppSource, app: MarketAppInfo, page: Int, cursor: String?): AppComments {
        if (!source.capabilities.supportsComments) return AppComments(emptyList(), 0L)
        return when (source) {
            AppSource.KUAIBAO -> kuaibao.appComments(app, page)
            AppSource.APPCHINA -> appchina.appComments(app, page)
            AppSource.GAME4399 -> game4399.appComments(app, page)
            AppSource.TENCENT -> tencent.appComments(app, page)
            AppSource.TAPTAP -> tapTap.appComments(app, page)
            AppSource.HUAWEI -> huawei.appComments(app, page)
            AppSource.WANDOUJIA -> wandoujia.appComments(app, page)
            AppSource.GOOGLE_PLAY -> googlePlay.appComments(app, page, cursor)
            else -> {
                val xiaomi = app.onXiaomi()
                market.appComments(xiaomi.appId, xiaomi.versionCode, page, cursor)
            }
        }
    }

    override suspend fun downloadMeta(source: AppSource, app: MarketAppInfo, keyword: String): DownloadMeta = when (source) {
        AppSource.XIAOMI -> market.downloadMeta(app, keyword)
        AppSource.VIVO -> vivo.downloadMeta(app)
        AppSource.WANDOUJIA -> wandoujia.downloadMeta(app)
        AppSource.OPPO -> oppo.downloadMeta(app)
        AppSource.SAMSUNG -> samsung.downloadMeta(app)
        AppSource.HONOR -> honor.downloadMeta(app)
        AppSource.HUAWEI -> huawei.downloadMeta(app)
        AppSource.TAPTAP -> tapTap.downloadMeta(app)
        AppSource.BOX7723 -> box7723.downloadMeta(app)
        AppSource.FDROID -> fdroid.downloadMeta(app)
        AppSource.IZZYONDROID -> izzy.downloadMeta(app)
        AppSource.GOOGLE_PLAY -> googlePlay.downloadMeta(app)
        AppSource.TENCENT -> tencent.downloadMeta(app)
        AppSource.COOLAPK -> coolApk.downloadMeta(app)
        AppSource.KUAIBAO -> kuaibao.downloadMeta(app)
        AppSource.APPCHINA -> appchina.downloadMeta(app)
        AppSource.GAME4399 -> game4399.downloadMeta(app)
    }

    override suspend fun downloadUpdateMeta(source: AppSource, app: MarketAppInfo): DownloadMeta = when (source) {
        AppSource.XIAOMI -> market.downloadUpdateMeta(app)
        AppSource.VIVO -> vivo.downloadUpdateMeta(app)
        AppSource.FDROID -> fdroid.downloadMeta(app)
        AppSource.IZZYONDROID -> izzy.downloadMeta(app)
        AppSource.GOOGLE_PLAY -> googlePlay.downloadMeta(app)
        AppSource.TENCENT -> tencent.downloadMeta(app)
        AppSource.COOLAPK -> coolApk.downloadMeta(app)
        AppSource.WANDOUJIA -> wandoujia.downloadMeta(app)
        AppSource.APPCHINA -> appchina.downloadMeta(app)
        AppSource.KUAIBAO, AppSource.BOX7723, AppSource.GAME4399 -> market.downloadUpdateMeta(app.onXiaomi())
        AppSource.OPPO -> oppo.downloadUpdateMeta(app)
        AppSource.SAMSUNG -> samsung.downloadUpdateMeta(app)
        AppSource.HONOR -> honor.downloadUpdateMeta(app)
        AppSource.HUAWEI -> huawei.downloadUpdateMeta(app)
        AppSource.TAPTAP -> tapTap.downloadUpdateMeta(app)
    }

    override suspend fun historicalVersions(
        source: AppSource,
        appId: Long,
        packageName: String,
        offset: Int,
    ): HistoricalVersionPage = when (source) {
        AppSource.WANDOUJIA -> wandoujia.historicalVersions(
            resolveStoreAppId(source, packageName, appId) { wandoujia.search(it, 0) },
            packageName,
            offset,
        )
        AppSource.APPCHINA -> appchina.historicalVersions(
            resolveStoreAppId(source, packageName, appId) { appchina.search(it, 0) },
            packageName,
            offset,
        )
        AppSource.FDROID -> fdroid.historicalVersions(packageName, offset)
        AppSource.IZZYONDROID -> izzy.historicalVersions(packageName, offset)
        else -> HistoricalVersionPage(items = emptyList(), nextOffset = null)
    }

    override suspend fun historicalDownloadMeta(source: AppSource, version: HistoricalVersion): DownloadMeta =
        when (source) {
            AppSource.WANDOUJIA -> wandoujia.historicalDownloadMeta(version)
            AppSource.APPCHINA -> appchina.historicalDownloadMeta(version)
            AppSource.FDROID -> fdroid.historicalDownloadMeta(version)
            AppSource.IZZYONDROID -> izzy.historicalDownloadMeta(version)
            else -> throw MarketException(AppStrings.get(R.string.err_history_unsupported))
        }

    override suspend fun loadReconciledCachedUpdates(): List<MarketAppInfo> =
        market.loadReconciledCachedUpdates()

    override fun checkUpdatesFlow(source: AppSource): Flow<List<MarketAppInfo>> = when (source) {
        AppSource.XIAOMI -> market.checkUpdatesFlow()
        AppSource.VIVO -> flow { emit(vivo.checkUpdates()) }
        AppSource.WANDOUJIA -> flow { emit(wandoujia.checkUpdates()) }
        AppSource.OPPO -> flow { emit(oppo.checkUpdates()) }
        AppSource.SAMSUNG -> flow { emit(samsung.checkUpdates()) }
        AppSource.HONOR -> flow { emit(honor.checkUpdates()) }
        AppSource.HUAWEI -> flow { emit(huawei.checkUpdates()) }
        AppSource.TAPTAP -> flow { emit(tapTap.checkUpdates()) }
        AppSource.FDROID -> flow { emit(fdroid.checkUpdates()) }
        AppSource.IZZYONDROID -> flow { emit(izzy.checkUpdates()) }
        AppSource.GOOGLE_PLAY -> flow { emit(googlePlay.checkUpdates()) }
        AppSource.TENCENT -> flow { emit(tencent.checkUpdates()) }
        AppSource.BOX7723 -> flow { emit(emptyList()) }
        AppSource.COOLAPK -> flow { emit(coolApk.checkUpdates()) }
        AppSource.KUAIBAO -> flow { emit(emptyList()) }
        AppSource.APPCHINA -> flow { emit(appchina.checkUpdates()) }
        AppSource.GAME4399 -> flow { emit(emptyList()) }
    }

    private suspend fun MarketAppInfo.onXiaomi(): MarketAppInfo {
        if (source == AppSource.XIAOMI) return this
        return market.appDetail(
            appId = 0L,
            packageName = packageName,
            externalQuery = "id=$packageName",
        ).app.copy(
            installedVersionName = installedVersionName,
            installedVersionCode = installedVersionCode,
            installedOldApkHash = installedOldApkHash,
            installedBaseApkPath = installedBaseApkPath,
            installedSplits = installedSplits,
        )
    }
}

private suspend fun resolveStoreAppId(
    source: AppSource,
    packageName: String,
    appId: Long,
    search: suspend (String) -> SearchPage,
): Long = appId.takeIf { it > 0L } ?: search(packageName).items
    .firstOrNull { it.packageName.equals(packageName, true) }
    ?.appId
?: throw IllegalStateException(AppStrings.get(R.string.err_source_not_listed, source.token))
