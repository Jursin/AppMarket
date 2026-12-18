package top.app.market.data.remote.xiaomi.platform

import top.app.market.data.local.PreferencesDataSource
import top.app.market.data.remote.xiaomi.preferences.XiaomiIdentityPreferenceKeys

internal class XiaomiIdentityStore(private val preferences: PreferencesDataSource) {

    /** 硬件级 FID，是 TrustZone 签名的输入，绝不可作为 dctx 发送 */
    suspend fun cachedSecurityDeviceId(): String =
        preferences.read(XiaomiIdentityPreferenceKeys.SystemDeviceContext).orEmpty()

    suspend fun cachedServerDctx(): String =
        preferences.read(XiaomiIdentityPreferenceKeys.ServerDeviceContext)?.takeIf { it.isNotBlank() }
            ?: preferences.read(XiaomiIdentityPreferenceKeys.DeviceContext).orEmpty()

    suspend fun saveSystemDctx(value: String) {
        if (value.isNotBlank()) preferences.put(XiaomiIdentityPreferenceKeys.SystemDeviceContext, value)
    }
}
