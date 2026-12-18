package top.app.market.data.remote.xiaomi

import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter
import kotlin.time.Clock

internal fun enc(s: String): String = s.encodeURLParameter()

/** 构造 k=v&k=v 查询串。签名器哈希的是解码后的 URL（POST 则签原始字段表），因此具体编码不影响签名，只需编码/解码可逆 */
internal fun query(params: Map<String, String>): String =
    params.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }

/** 解码百分号编码 URL（+ -> 空格，%XX -> 字节），签名哈希前使用 */
internal fun urlDecode(url: String): String = url.decodeURLQueryComponent(plusIsSpace = true)

/** 按 host 解析包/补丁 url：绝对 http(s) URL 原样用，否则拼 host；无条件前置会把绝对 URL 拼成 .../download/https://... */
internal fun resolvedUrl(host: String, url: String): String {
    if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) return url
    if (host.isEmpty()) return url
    if (url.isEmpty()) return host
    val base = if (host.last() == '/') host.dropLast(1) else host
    val path = if (url.first() == '/') url.drop(1) else url
    return "$base/$path"
}

internal fun epochMillis(): Long = Clock.System.now().toEpochMilliseconds()
