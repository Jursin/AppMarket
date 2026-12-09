package top.app.market.domain.model.market

data class MarketLink(
    val packageName: String,
    val source: AppSource?,
    val storeAppId: Long = 0L,
) {
    fun toUnifiedUri(): String = buildString {
        append(UNIFIED_SCHEME).append("://details")
        val params = buildList {
            if (packageName.isNotBlank()) add("id=$packageName")
            source?.let { add("source=${it.token}") }
            if (storeAppId > 0L) add("appId=$storeAppId")
        }
        if (params.isNotEmpty()) append('?').append(params.joinToString("&"))
    }

    companion object {
        const val UNIFIED_SCHEME = "appmarket"
    }
}

object MarketLinkParser {

    fun parse(uri: String): MarketLink? {
        val parsed = ParsedUri.of(uri.trim()) ?: return null
        val source = parsed.source() ?: if (parsed.isKnownStoreWithoutSource()) null else return null
        val packageName = parsed.packageName()
        if (packageName != null) {
            return MarketLink(packageName, source, parsed.tapTapAppId().takeIf { source == AppSource.TAPTAP } ?: 0L)
        }
        val storeAppId = when (source) {
            AppSource.TAPTAP -> parsed.tapTapAppId()
            AppSource.HUAWEI -> parsed.huaweiAppId()
            else -> null
        } ?: return null
        return MarketLink(packageName = "", source = source, storeAppId = storeAppId)
    }

    private fun ParsedUri.source(): AppSource? {
        when (scheme) {
            "appmarket" -> return query("source")?.let(AppSource::fromToken) ?: AppSource.HUAWEI
            "mimarket" -> return AppSource.XIAOMI
            "hiapp", "hwmarket" -> return AppSource.HUAWEI
            "vivomarket" -> return AppSource.VIVO
            "oppomarket", "heytapmarket", "oaps" -> return AppSource.OPPO
            "honormarket", "hnappmarket" -> return AppSource.HONOR
            "samsungapps" -> return AppSource.SAMSUNG
            "taptap" -> return AppSource.TAPTAP
            "wandoujia" -> return AppSource.WANDOUJIA
            "coolmarket" -> return AppSource.COOLAPK
        }
        if (scheme != "http" && scheme != "https") return null
        return when {
            host.matches("app.mi.com", "app.xiaomi.com") -> AppSource.XIAOMI
            host.matches("appgallery.huawei.com", "appgallery.cloud.huawei.com", "appstore.huawei.com") ->
                AppSource.HUAWEI
            host.matches("vivo.com.cn", "vivo.com") -> AppSource.VIVO
            host.matches("heytap.com", "oppomobile.com", "heytapmobi.com") -> AppSource.OPPO
            host.matches("hihonor.com", "honor.com") -> AppSource.HONOR
            host.matches("galaxystore.samsung.com", "apps.samsung.com") -> AppSource.SAMSUNG
            host.matches("taptap.cn", "taptap.com", "taptap.io") -> AppSource.TAPTAP
            host.matches("wandoujia.com") -> AppSource.WANDOUJIA
            host.matches("coolapk.com") -> AppSource.COOLAPK
            else -> null
        }
    }

    private fun ParsedUri.isKnownStoreWithoutSource(): Boolean = when (scheme) {
        "market" -> true
        "http", "https" -> host.matches("play.google.com", "market.android.com")
        else -> false
    }

    private fun ParsedUri.packageName(): String? {
        PackageKeys.firstNotNullOfOrNull { key -> query(key)?.asPackageName() }?.let { return it }
        // 包名放在路径里的链接：三星 ProductDetail/<pkg>、豌豆荚 apps/<pkg>、酷安 apk/<pkg> 等
        return pathSegments.firstNotNullOfOrNull { it.asPackageName() }
    }

    private fun ParsedUri.tapTapAppId(): Long? {
        listOf("app_id", "appId", "id").firstNotNullOfOrNull { query(it)?.toLongOrNull() }
            ?.takeIf { it > 0L }
            ?.let { return it }
        val index = pathSegments.indexOfFirst { it.equals("app", ignoreCase = true) }
        return pathSegments.getOrNull(index + 1)?.toLongOrNull()?.takeIf { index >= 0 && it > 0L }
    }

    private fun ParsedUri.huaweiAppId(): Long? {
        listOf("appId", "appid", "app_id", "id").firstNotNullOfOrNull { query(it)?.asHuaweiAppId(prefixRequired = false) }
            ?.let { return it }
        return pathSegments.firstNotNullOfOrNull { it.asHuaweiAppId(prefixRequired = true) }
    }

    private fun String.asHuaweiAppId(prefixRequired: Boolean): Long? {
        val value = trim()
        val hasPrefix = value.startsWith("C") || value.startsWith("c")
        if (prefixRequired && !hasPrefix) return null
        return value.removePrefix("C").removePrefix("c").toLongOrNull()?.takeIf { it > 0L }
    }

    private fun String.matches(vararg domains: String): Boolean =
        domains.any { this == it || endsWith(".$it") }

    private val PackageKeys = listOf(
        "id", "packageName", "packagename", "package_name", "package", "pkg", "pkgName", "pkgname",
        "pName", "pname", "appPackage", "apppkg",
    )

}

internal fun String.asPackageName(): String? {
    val value = trim()
    if (value.length !in 3..255) return null
    val parts = value.split('.')
    if (parts.size < 2) return null
    if (parts.any { part -> part.isEmpty() || !part.first().isLetter() || !part.all { it.isLetterOrDigit() || it == '_' } }) {
        return null
    }
    if (parts.last().lowercase() in FileExtensions) return null
    return value
}

private val FileExtensions = setOf("html", "htm", "php", "jsp", "asp", "aspx", "as", "do", "apk", "json", "shtml")

private class ParsedUri(
    val scheme: String,
    val host: String,
    val pathSegments: List<String>,
    private val params: Map<String, String>,
) {
    fun query(key: String): String? =
        params[key] ?: params.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value

    companion object {
        fun of(raw: String): ParsedUri? {
            val schemeEnd = raw.indexOf(':')
            if (schemeEnd <= 0) return null
            val scheme = raw.substring(0, schemeEnd).lowercase()
            if (!scheme.first().isLetter()) return null
            var rest = raw.substring(schemeEnd + 1).removePrefix("//")
            val fragment = rest.substringAfter('#', "")
            rest = rest.substringBefore('#')
            val query = rest.substringAfter('?', "")
            val authorityAndPath = rest.substringBefore('?')
            val host = authorityAndPath.substringBefore('/').substringAfterLast('@').substringBefore(':').lowercase()
            val path = authorityAndPath.substringAfter('/', "")
            val fragmentQuery = fragment.substringAfter('?', fragment)
            val params = LinkedHashMap<String, String>()
            (query.split('&') + fragmentQuery.split('&')).forEach { pair ->
                val key = pair.substringBefore('=').trim()
                if (key.isEmpty() || '=' !in pair) return@forEach
                params.putIfAbsent(percentDecode(key), percentDecode(pair.substringAfter('=')))
            }
            val segments = (path.split('/') + fragment.substringBefore('?').split('/'))
                .map(::percentDecode)
                .filter(String::isNotBlank)
            return ParsedUri(scheme, host, segments, params)
        }

        private fun percentDecode(value: String): String {
            if ('%' !in value && '+' !in value) return value
            val bytes = ArrayList<Byte>(value.length)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '%' && i + 2 < value.length) {
                    val byte = value.substring(i + 1, i + 3).toIntOrNull(16)
                    if (byte != null) {
                        bytes += byte.toByte()
                        i += 3
                        continue
                    }
                }
                if (c == '+') bytes += ' '.code.toByte()
                else c.toString().encodeToByteArray().forEach { bytes += it }
                i++
            }
            return bytes.toByteArray().decodeToString()
        }
    }
}
