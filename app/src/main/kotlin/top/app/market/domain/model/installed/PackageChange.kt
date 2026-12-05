@file:Suppress("UNUSED", "UNUSED_PARAMETER", "UNUSED_RECEIVER", "UNUSED_PROPERTY", "UNUSED_VARIABLE", "SameParameterValue")
package top.app.market.domain.model.installed

data class PackageChange(
    val packageName: String,
    val installedVersionCode: Long?,
    val installedVersionName: String = "",
) {
    val isInstalled: Boolean get() = installedVersionCode != null
}
