package top.app.market.domain.repository

import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.domain.model.market.HistoricalVersionPage
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage

/** 应用汇网页匿名只读接入：搜索、详情、评论、当前版本与历史版本下载。 */
interface AppchinaRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage
    suspend fun appDetail(appId: Long, packageName: String): AppDetail
    suspend fun appComments(app: MarketAppInfo, page: Int = 0): AppComments
    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta
    suspend fun historicalVersions(appId: Long, packageName: String, offset: Int = 0): HistoricalVersionPage
    fun historicalDownloadMeta(version: HistoricalVersion): DownloadMeta
    suspend fun checkUpdates(): List<MarketAppInfo>
}
