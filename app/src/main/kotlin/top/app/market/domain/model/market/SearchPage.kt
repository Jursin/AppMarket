package top.app.market.domain.model.market

/** 一页搜索结果，以及服务端是否还有后续页 */
data class SearchPage(
    val items: List<MarketAppInfo>,
    val hasMore: Boolean,
)
