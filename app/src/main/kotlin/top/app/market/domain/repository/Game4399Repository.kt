package top.app.market.domain.repository

import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.SearchPage

/** 4399 游戏盒（a.4399.cn）匿名只读接入：搜索、详情、评论、下载。 */
interface Game4399Repository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage
    suspend fun appDetail(appId: Long, packageName: String): AppDetail
    suspend fun appComments(app: MarketAppInfo, page: Int = 0): AppComments
    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta
}
