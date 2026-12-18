package top.app.market.data.remote.xiaomi.platform

data class DeviceDefaults(
    val cpuArchitecture: String,
    val device: String,
    val model: String,
    val androidVersion: String,
    val sdk: String,
    val language: String,
    val manufacturer: String = "",
    val os: String = androidVersion,
    val osV2: String = "Android",
    val miuiBigVersionCode: String = "816",
    val miuiBigVersionName: String = "V816",
    val osBigVersionCode: String = "3",
    val osBigVersionName: String = "OS3.0",
    /** `Build.ID`，用于拼 User-Agent 的 `Build/<id>`，必须与真机一致，否则系统应用更新拉不到 */
    val buildId: String = "BP2A.250605.031.A3",
    val co: String = "CN",
    val lo: String = "CN",
    val resolution: String = "1080*2400",
    val densityDpi: String = "440",
    val densityScaleFactor: String = "2.75",
    val hasGMSCore: String = "true",
    val supportedIslandVersion: String = "3",
    /** com.miui.hybrid 版本号，未安装为空串 */
    val hybridFrameworkVersion: String = "",
    val isXiaomi: Boolean = false,
    val isComplete: Boolean = false,
    val isOppoFamily: Boolean = false,
    val isOppoComplete: Boolean = false,
    val isVivoFamily: Boolean = false,
    val isVivoComplete: Boolean = false,
    val isSamsungFamily: Boolean = false,
    /** 三星 ODC 所需的基础设备字段是否齐备 */
    val isSamsungComplete: Boolean = false,
    val isHonorFamily: Boolean = false,
    val isHonorComplete: Boolean = false,
    val isHuaweiFamily: Boolean = false,
    val isHuaweiComplete: Boolean = false,
    /** 荣耀固件上报的 MagicOS 版本（可得时） */
    val magicVersion: String = "",
    /** 荣耀固件上报的营销名称（可得时） */
    val honorMarketingName: String = "",
    val honorTerminalType: String = "1",
    val honorAndroidId: String = "",
    val honorUdid: String = "",
    val honorOaid: String = "",
    val honorMagicSysVersion: String = "",
    val honorUserType: String = "-1",
    val honorDeviceMode: String = "2",
    /** 荣耀协议取值：1 普通用户、2 平行空间 */
    val honorIsParallelSpace: String = "1",
)

internal fun isOppoFamilyDevice(manufacturer: String, brand: String): Boolean =
    sequenceOf(manufacturer, brand)
        .map { it.trim().lowercase() }
        .any { it in setOf("oppo", "oneplus", "realme") }

internal fun isVivoFamilyDevice(manufacturer: String, brand: String, device: String = ""): Boolean =
    sequenceOf(manufacturer, brand, device)
        .map { it.trim().lowercase() }
        .any { it == "vivo" || it == "iqoo" || it.startsWith("vivo") || it.startsWith("iqoo") }

internal fun isSamsungFamilyDevice(manufacturer: String, brand: String): Boolean =
    sequenceOf(manufacturer, brand)
        .map { it.trim().lowercase() }
        .any { it == "samsung" }

internal fun isHuaweiFamilyDevice(manufacturer: String, brand: String): Boolean =
    sequenceOf(manufacturer, brand)
        .map { it.trim().lowercase() }
        .any { it == "huawei" }

internal fun isHonorFamilyDevice(manufacturer: String, brand: String): Boolean =
    sequenceOf(manufacturer, brand)
        .map { it.trim().lowercase() }
        .any { it == "honor" }

internal interface DeviceDefaultsDataSource {
    fun current(): DeviceDefaults
}
