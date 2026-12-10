package top.app.market.data.remote.coolapk

import top.app.market.R
import top.app.market.platform.AppStrings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.market.AppScreenshot
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.ScreenshotOrientation

private val SCREENSHOT_DIMENSION_REGEX = Regex("""@(\d+)x(\d+)(?:$|[.?])""")
private val json = Json { ignoreUnknownKeys = true }

internal data class CoolApkDetail(
    val info: MarketAppInfo,
    val brief: String,
    val introduction: String,
    val changeLog: String,
    val updateTimeMillis: Long,
    val commentCount: Long,
    val apkMd5: String,
    val screenshots: List<AppScreenshot>,
    val downloadable: Boolean,
)

internal fun extractCoolApkErrorMessage(body: String): String? {
    val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
    val status = root.intValue("status") ?: return null
    if (status >= 0) return null
    return root.text("message").ifBlank { AppStrings.get(R.string.err_coolapk_api_error, status) }
}

internal fun parseCoolApkList(body: String): List<MarketAppInfo> {
    val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        ?: throw MarketException(AppStrings.get(R.string.err_coolapk_list_parse))
    ensureSuccessStatus(root)
    val data = root["data"] as? JsonArray ?: return emptyList()
    val seen = HashSet<String>()
    return data.filterIsInstance<JsonObject>()
        .mapNotNull(::parseApkEntry)
        .filter { seen.add(it.packageName.lowercase()) }
}

internal fun parseCoolApkDetail(body: String): CoolApkDetail {
    val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        ?: throw MarketException(AppStrings.get(R.string.err_coolapk_detail_parse))
    ensureSuccessStatus(root)
    val item = root["data"] as? JsonObject ?: throw MarketException(AppStrings.get(R.string.err_coolapk_not_listed))
    val info = parseApkEntry(item) ?: throw MarketException(AppStrings.get(R.string.err_coolapk_incomplete))
    val intro = item.text("introduce").trim().ifBlank { item.text("description").trim() }
    val brief = item.text("shorttitle").trim().ifBlank { item.text("subtitle").trim() }
    return CoolApkDetail(
        info = info,
        brief = brief,
        introduction = intro.ifBlank { brief },
        changeLog = info.changeLog,
        updateTimeMillis = (item.text("lastupdate").toLongOrNull() ?: 0L) * 1000L,
        commentCount = item.text("commentnum").toLongOrNull() ?: 0L,
        apkMd5 = item.text("apkmd5").lowercase(),
        screenshots = parseScreenshots(item),
        downloadable = info.downloadBlockReason.isBlank(),
    )
}

private fun ensureSuccessStatus(root: JsonObject) {
    val status = root.intValue("status")
    if (status != null && status < 0) {
        throw MarketException(root.text("message").ifBlank { AppStrings.get(R.string.err_coolapk_api_error, status) })
    }
}

private fun parseApkEntry(item: JsonObject): MarketAppInfo? {
    val entityType = item.text("entityType")
    if (entityType.isNotBlank() && entityType != "apk") return null
    val packageName = item.text("apkname").trim().ifBlank { return null }
    val appId = item.text("id").toLongOrNull() ?: packageName.hashCode().toLong()
    val title = item.text("title").trim().ifBlank { packageName }
    val rawScore = item.text("score").toDoubleOrNull() ?: 0.0
    val ratingScore = (if (rawScore > 5.0) rawScore / 2.0 else rawScore).coerceIn(0.0, 5.0)
    val downloadable = item.text("is_download_app").let { it != "0" && !it.equals("false", ignoreCase = true) }

    return MarketAppInfo(
        appId = appId,
        packageName = packageName,
        displayName = title,
        publisherName = item.text("developername").trim(),
        versionName = item.text("apkversionname").trim(),
        versionCode = item.text("apkversioncode").toLongOrNull() ?: 0L,
        icon = coolApkHttps(item.text("logo").ifBlank { item.text("cover") }),
        apkSize = item.text("apklength").toLongOrNull() ?: 0L,
        ratingScore = ratingScore,
        changeLog = item.text("changelog").trim(),
        openLink = "https://www.coolapk.com/apk/$packageName",
        source = AppSource.COOLAPK,
        category = item.text("catName").trim().ifBlank { item.text("catDir").trim() },
        downloadCount = item.text("downnum").toLongOrNull() ?: 0L,
        downloadBlockReason = if (downloadable) "" else AppStrings.get(R.string.err_coolapk_no_download),
    )
}

private fun parseScreenshots(item: JsonObject): List<AppScreenshot> {
    val rawUrls = when (val element = item["screenList"]) {
        is JsonArray -> element.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
        is JsonPrimitive -> element.contentOrNull.orEmpty().split(',').map { it.trim() }
        else -> emptyList()
    }
    return rawUrls
        .filter { it.isNotBlank() }
        .map { raw ->
            val url = coolApkHttps(raw)
            val dims = SCREENSHOT_DIMENSION_REGEX.find(url)
            val w = dims?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val h = dims?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
            val orientation = if (w > 0 && h > 0 && w > h) {
                ScreenshotOrientation.LANDSCAPE
            } else {
                ScreenshotOrientation.PORTRAIT
            }
            AppScreenshot(url = url, orientation = orientation)
        }
}

internal fun coolApkHttps(url: String): String {
    val trimmed = url.trim()
    return if (trimmed.startsWith("http://")) "https://${trimmed.substring(7)}" else trimmed
}

private fun JsonObject.text(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

private fun JsonObject.intValue(key: String): Int? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
