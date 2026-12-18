@file:Suppress("UNUSED", "UNUSED_PARAMETER", "UNUSED_RECEIVER", "UNUSED_PROPERTY", "UNUSED_VARIABLE", "SameParameterValue")
package top.app.market.data.remote.xiaomi

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import top.app.market.domain.model.profile.MarketProfile
import kotlin.concurrent.Volatile

internal class XiaomiClient {
    // UA 的机型/Build 必须与请求体 profile 保持一致；设备资料页保存的 profile 是唯一来源
    // 后台线程写、请求线程读，volatile 保证切换 profile 后立刻可见
    @Volatile
    var userAgent = runtimeUserAgent()
        private set

    fun updateUserAgent(profile: MarketProfile) {
        userAgent = buildUserAgent(profile.androidVersion, profile.model, profile.buildId)
    }

    fun downloadHeaders(ref: String): Map<String, String> = mapOf(
        "User-Agent" to userAgent,
        "ref" to ref,
    )

    private fun runtimeUserAgent(): String =
        buildUserAgent(androidVersion = "16", model = "25128PNA1C", buildId = "BP2A.250605.031.A3")

    private fun buildUserAgent(androidVersion: String, model: String, buildId: String): String =
        "Dalvik/2.1.0 (Linux; U; Android $androidVersion; $model Build/$buildId)"
}

internal fun HttpRequestBuilder.xiaomiHeaders(client: XiaomiClient, cookie: String = "") {
    header("User-Agent", client.userAgent)
    if (cookie.isNotBlank()) header("Cookie", cookie)
}

internal fun HttpRequestBuilder.xiaomiUpdateHeaders(cookie: String = "", userAgent: String) {
    header("User-Agent", userAgent)
    if (cookie.isNotBlank()) header("Cookie", cookie)
}

/** 协议基线，取自用于对齐当前请求契约的小米市场 APK */
internal object XiaomiProtocol {
    const val VERSION_NAME = "4.121.s.00"
    const val VERSION_CODE = "40007460"
}
