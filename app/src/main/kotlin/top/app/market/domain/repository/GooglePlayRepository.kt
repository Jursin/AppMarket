package top.app.market.domain.repository

import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage

interface GooglePlayRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage
    suspend fun appDetail(packageName: String): AppDetail
    suspend fun appComments(app: MarketAppInfo, page: Int = 0, cursor: String? = null): AppComments
    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta
    suspend fun checkUpdates(): List<MarketAppInfo>
}
