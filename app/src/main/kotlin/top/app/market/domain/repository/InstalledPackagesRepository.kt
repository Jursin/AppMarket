package top.app.market.domain.repository

import top.app.market.domain.model.installed.InstalledPackage

/** Installed-app metadata for targeted detail lookups and full update checks. */
fun interface InstalledPackagesRepository {
    suspend fun installed(): List<InstalledPackage>

    /** 绕过缓存重新枚举本机应用，用于进入页面 / 回到前台时刷新。 */
    suspend fun freshInstalled(): List<InstalledPackage> = installed()

    /** Resolves one package without requiring implementations to enumerate the full installed set. */
    suspend fun installedPackage(packageName: String): InstalledPackage? =
        installed().firstOrNull { it.packageName == packageName }
}
