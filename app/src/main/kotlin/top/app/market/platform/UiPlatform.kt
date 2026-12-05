package top.app.market.platform

import androidx.annotation.StringRes

interface UiPlatform {
    val packageInstallationSupported: Boolean
    fun getString(@StringRes resId: Int, vararg formatArgs: Any): String
    fun showToast(message: String)
    fun openAppSettings(): Boolean
    fun openUnknownSourcesSettings(): Boolean
    fun openInOtherAppStore(packageName: String): Boolean = false
    fun requestInstalledAppsPermission(onResult: (Boolean) -> Unit): Boolean
    fun requestPostNotificationsPermission(onResult: () -> Unit): Boolean
    suspend fun saveImageToPictures(url: String, fileName: String): ImageSaveResult

    /** 分享一段文本，拉起系统分享面板。 */
    fun shareText(text: String): ShareResult = ShareResult.Unsupported

    /** 复制文本到系统剪贴板；支持时返回 true。 */
    fun copyToClipboard(text: String): Boolean = false

    /** 触发系统卸载应用界面；无法拉起时返回 false。 */
    fun uninstallApp(packageName: String): Boolean = false
}
