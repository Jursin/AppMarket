package top.app.market.ui.model

import androidx.compose.runtime.Immutable
import top.app.market.domain.model.market.MarketAppInfo

@Immutable
data class SearchResultItem(
    val app: MarketAppInfo,
    val actionKind: AppActionKind,
)

/** 更新本机安装版本并按最新状态重算按钮动作；未安装时清空已安装版本名。 */
fun SearchResultItem.withInstalledVersion(
    versionCode: Long,
    versionName: String = if (versionCode > 0L) app.installedVersionName else "",
): SearchResultItem {
    if (app.installedVersionCode == versionCode && app.installedVersionName == versionName) return this
    val app = app.copy(installedVersionCode = versionCode, installedVersionName = versionName)
    return copy(app = app, actionKind = app.actionKind())
}
