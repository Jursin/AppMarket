@file:Suppress("SameReturnValue")
package top.app.market.domain.repository

import top.app.market.domain.model.installer.InstallerAttributionMode
import top.app.market.domain.model.installer.InstallerFallbackMode
import top.app.market.domain.model.installer.InstallerMode

/** Persisted installer settings and availability of platform-dependent installer options. */
interface InstallerPreferencesRepository {
    suspend fun mode(): InstallerMode
    suspend fun setMode(mode: InstallerMode)
    suspend fun thirdPartyInstallerPackage(): String
    suspend fun setThirdPartyInstallerPackage(packageName: String)
    suspend fun fallbackMode(): InstallerFallbackMode
    suspend fun setFallbackMode(mode: InstallerFallbackMode)
    suspend fun fallbackThirdPartyPackage(): String
    suspend fun setFallbackThirdPartyPackage(packageName: String)
    suspend fun saveToDownloads(): Boolean
    suspend fun setSaveToDownloads(enabled: Boolean)

    suspend fun autoLaunchConfirmUi(): Boolean
    suspend fun setAutoLaunchConfirmUi(enabled: Boolean)

    fun userActionNotRequiredConfigurable(): Boolean
    suspend fun userActionNotRequiredEnabled(): Boolean
    suspend fun setUserActionNotRequiredEnabled(enabled: Boolean)
    fun deltaUpdateSupported(): Boolean
    suspend fun deltaUpdateEnabled(): Boolean
    suspend fun setDeltaUpdateEnabled(enabled: Boolean)

    suspend fun attributionMode(): InstallerAttributionMode
    suspend fun setAttributionMode(mode: InstallerAttributionMode)
    suspend fun attributionCustomPackage(): String
    suspend fun setAttributionCustomPackage(packageName: String)
}
