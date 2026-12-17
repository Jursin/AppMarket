package top.app.market.domain.repository

import kotlinx.coroutines.flow.Flow
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage

/**
 * Search, detail, download-meta and update-check operations against the Xiaomi App Store APIs.
 * Implementations live in the platform layer and resolve the device profile + account cookie internally.
 */
interface MarketRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage

    /** Official category listing (`app.mi.com/categotyAllListApi`), no signature required. */
    suspend fun categoryApps(categoryId: Int, page: Int = 0): SearchPage

    /** Loads only the data required to render the detail page's primary content. */
    suspend fun appDetail(appId: Long, packageName: String, externalQuery: String? = null): AppDetail

    /** Loads the optional comment section after the primary content has been published. */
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
