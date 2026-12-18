package top.app.market.data.install.platform

interface PackageChangeHandler {
    suspend fun onPackageChanged(packageName: String, installed: Boolean): Boolean
}
