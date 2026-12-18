package top.app.market.domain.repository

/** 计算增量更新元数据所需的 base APK 哈希 */
fun interface InstalledApkHashRepository {
    suspend fun md5(path: String): String

    suspend fun tapTap(path: String): String = ""

    /** 系统组件更新服务要求先提供 SHA-256 才下发补丁 */
    suspend fun sha256(path: String): String = ""
}
