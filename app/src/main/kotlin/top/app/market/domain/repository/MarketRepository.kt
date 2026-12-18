package top.app.market.domain.repository

import kotlinx.coroutines.flow.Flow
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage

interface MarketRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage

    /** 官方分类列表接口（`app.mi.com/categotyAllListApi`），无需签名 */
    suspend fun categoryApps(categoryId: Int, page: Int = 0): SearchPage

    suspend fun appDetail(appId: Long, packageName: String, externalQuery: String? = null): AppDetail

    suspend fun appComments(
        appId: Long,
        versionCode: Long,
        page: Int = 0,
        cursor: String? = null,
    ): AppComments

    suspend fun downloadMeta(app: MarketAppInfo, keyword: String): DownloadMeta
    suspend fun downloadUpdateMeta(app: MarketAppInfo): DownloadMeta
    suspend fun loadReconciledCachedUpdates(): List<MarketAppInfo>
    fun checkUpdatesFlow(): Flow<List<MarketAppInfo>>
}
