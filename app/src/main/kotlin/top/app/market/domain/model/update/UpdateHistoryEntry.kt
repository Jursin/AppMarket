package top.app.market.domain.model.update

import top.app.market.domain.model.market.AppSource

data class UpdateHistoryEntry(
    val appId: Long,
    val packageName: String,
    val displayName: String,
    val versionName: String,
    val versionCode: Long,
    val previousVersionName: String,
    val icon: String,
    val changeLog: String,
    val installedAt: Long,
    val source: AppSource? = null,
)
