package top.app.market.domain.model.installed

data class InstalledPackage(
    val packageName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val versionName: String = "",
    val installedBy: String = "0",
    val splits: String = "0",
    val oldApkHash: String = "0",
    val apkSource: String = "0",
    val baseApkPath: String = "",
    val targetSdkVersion: Int = 0,
    /** OPPO UpgradeReqV2 字段 7：旧版大写签名摘要 */
    val signature: String = "",
    /** OPPO UpgradeReqV2 字段 9：小写证书 MD5 值 */
    val signatureList: List<String> = emptyList(),
    /** 包安装器名称，PRELOAD 表示预装系统应用 */
    val installOrigin: String = "",
    /** 用户可见的应用名，用于按本地名称匹配商店中隐藏的条目 */
    val displayName: String = "",
    val apkSizeBytes: Long = 0L,
    val firstInstallTime: Long = 0L,
    val lastUpdateTime: Long = 0L,
    /** 当前 X.509 签名证书的 SHA-256 */
    val signerSha256: String = "",
    /** 签名证书 SHA-256 历史，含当前签名者 */
    val signerSha256List: List<String> = emptyList(),
)
