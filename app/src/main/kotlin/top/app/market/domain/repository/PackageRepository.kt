package top.app.market.domain.repository

import kotlinx.coroutines.flow.SharedFlow
import top.app.market.domain.model.installed.PackageChange

interface PackageRepository {
    val selfPackageName: String

    /** 基于 PackageManager 的变化，仅在本地已安装缓存更新后发射 */
    val changes: SharedFlow<PackageChange>
    suspend fun installedVersionCodes(packageNames: Collection<String>): Map<String, Long>

    /** 绕过缓存重新扫描 PackageManager，并刷新缓存；用于回到前台、切换页面与下拉刷新 */
    suspend fun freshInstalledVersionCodes(packageNames: Collection<String>): Map<String, Long>
    suspend fun installedVersionName(packageName: String): String?

    /** 绕过缓存直查：缓存靠包变化广播刷新，而调用方要判断的正是广播丢没丢 */
    suspend fun freshInstalledVersionCode(packageName: String): Long?
    fun openApp(packageName: String): Boolean
    fun openLink(link: String): Boolean
}
