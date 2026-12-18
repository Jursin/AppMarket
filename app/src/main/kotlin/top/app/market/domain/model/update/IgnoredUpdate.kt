package top.app.market.domain.model.update

import top.app.market.domain.model.market.AppSource

data class IgnoredUpdate(
    val appId: Long,
    val packageName: String,
    val displayName: String,
    val versionName: String,
    val versionCode: Long,
    val icon: String,
    val isSystemApp: Boolean,
    val source: AppSource? = null,
)
