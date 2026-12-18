package top.app.market.platform

import androidx.annotation.StringRes

interface UiPlatform {
    val packageInstallationSupported: Boolean
    fun getString(@StringRes resId: Int, vararg formatArgs: Any): String
    fun showToast(message: String)
    fun openAppSettings(): Boolean
    fun openUnknownSourcesSettings(): Boolean
    fun requestInstalledAppsPermission(onResult: (Boolean) -> Unit): Boolean
    fun requestPostNotificationsPermission(onResult: () -> Unit): Boolean
    suspend fun saveImageToPictures(url: String, fileName: String): ImageSaveResult

    fun shareText(text: String): ShareResult = ShareResult.Unsupported

    fun copyToClipboard(text: String): Boolean = false

    fun uninstallApp(packageName: String): Boolean = false
}
