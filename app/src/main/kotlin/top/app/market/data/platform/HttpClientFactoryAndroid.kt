package top.app.market.data.platform

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

/** Android 使用厂商风控要求的平台 TLS 栈 */
fun createAndroidHttpClient(): HttpClient = HttpClient(OkHttp) {
    installSharedHttp()
}
