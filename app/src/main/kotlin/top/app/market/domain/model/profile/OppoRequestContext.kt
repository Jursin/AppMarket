package top.app.market.domain.model.profile

/** 官方 OPPO 商店随签名头一起发送的地区字段 */
data class OppoRequestContext(
    val userRegion: String,
    val systemLocale: String,
    val supportedLocales: String,
    val locale: String,
)

val DefaultOppoRequestContext = OppoRequestContext(
    userRegion = "CN",
    systemLocale = "zh-CN",
    supportedLocales = "zh-CN",
    locale = "zh-CN;CN",
)
