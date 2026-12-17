package top.app.market.data.remote.game4399

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import top.app.market.R
import top.app.market.data.remote.formatEpochDate
import top.app.market.data.remote.secondsToMillis
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.download.DownloadPart
import top.app.market.domain.model.market.AppComment
import top.app.market.domain.model.market.AppComments
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppScreenshot
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppVideo
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.ScreenshotOrientation
import top.app.market.domain.model.market.SearchPage
import top.app.market.platform.AppStrings
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

private const val MobileSite = "https://a.4399.cn/mobile"
private const val CommentPageSize = 20
private val BoxRelease = Regex(""""download_url"\s*:\s*"(https://dp\.yxhimg\.com/dp/[^"?]+/4399Game_[^"?]+\.apk)[?"]""")
private val GameCdn = Regex("""https://[a-z0-9-]+\.yxhapk\.com/\S+""")
private val Md5 = Regex("[0-9a-fA-F]{32}")
private val ApkHeader = byteArrayOf(0x50, 0x4b, 3, 4)

internal class Game4399Api(private val client: HttpClient) {
    suspend fun search(keyword: String, page: Int): SearchPage {
        val query = keyword.trim()
        if (query.isEmpty() || page < 0) return SearchPage(emptyList(), false)
        // 移动站只给游戏 ID。lastId 是下一页的页号，传 page 会重复返回首页。
        val result = client.get("$MobileSite/ajax/search-index.html") {
            parameter("key", query)
            parameter("lastId", page + 1)
        }.readObject()
        val list = result["list"] as? JsonArray ?: throw invalidResponse()
        val items = list.mapNotNull { (it as? JsonObject)?.toApp(search = true) }
        return SearchPage(items, list.isNotEmpty() && result.number("lastId") > page + 1L)
    }

    suspend fun appDetail(appId: Long, packageName: String): AppDetail {
        val game = fetchGame(appId, packageName)
        val download = resolveDownload(game)
        val app = game.toApp(blocked = download == null) ?: throw invalidResponse()
        return game.toDetail(app)
    }

    suspend fun appComments(app: MarketAppInfo, page: Int = 0): AppComments {
        if (app.appId <= 0L) throw MarketException(AppStrings.get(R.string.err_4399_missing_id))
        val pageNumber = page.coerceAtLeast(0) + 1
        val url = "https://comment.5054399.com/shoujiyouxi/${app.appId % 10000}/${app.appId}_${pageNumber}_js.html"
        val response = client.get(url) {
            parameter("_callback_", "cb")
            parameter("status", "1")
            header(
                HttpHeaders.UserAgent,
                "Mozilla/5.0 (Linux; Android 15; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36",
            )
            header(HttpHeaders.Referrer, "https://a.4399.cn/")
        }
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw MarketException(AppStrings.get(R.string.err_4399_http, response.status.value))
        }
        return parse4399Comments(text, pageNumber)
    }

    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta {
        // 搜索项无真实包名，详情 CDN 地址有时效，每次按游戏 ID 解析最新包。
        val game = fetchGame(app.appId, app.packageName)
        val part = resolveDownload(game) ?: throw MarketException(AppStrings.get(R.string.err_4399_website_only))
        return DownloadMeta(
            appId = app.appId,
            packageName = game.text("packag"),
            displayName = game.text("appname"),
            versionName = game.text("version"),
            versionCode = game.number("versioncode"),
            url = part.url,
            size = part.size,
            parts = listOf(part),
            icon = game.text("icopath"),
            changeLog = game.text("applog").plainText(),
            source = AppSource.GAME4399,
        )
    }

    private suspend fun fetchGame(id: Long, packageName: String): JsonObject {
        if (id <= 0L) throw MarketException(AppStrings.get(R.string.err_4399_missing_id))
        val root = client.get("https://mapi.yxhapi.com/app/android/v5.1.2/gameDetail-index.html") {
            parameter("id", id)
        }.readObject()
        val game = root["result"] as? JsonObject ?: throw invalidResponse()
        if (root.number("code") != 100L || game.number("id") != id || game.text("appname").isBlank()) {
            throw invalidResponse()
        }
        if (packageName.isNotBlank() && packageName != searchPackage(id) && packageName != game.text("packag")) {
            throw MarketException(AppStrings.get(R.string.err_4399_package_mismatch))
        }
        return game
    }

    private suspend fun resolveDownload(game: JsonObject): DownloadPart? {
        val size = game.number("size_byte")
        val pkg = game.text("packag")
        if (game.unavailable() || size <= 0 || game.number("versioncode") <= 0 ||
            pkg.isBlank() || pkg.startsWith("4399.init.game.") || game.number("has_ppk") != 0L
        ) return null

        // 盒子渠道包仅在版本与实际大小一致时采用，且不混用 MD5。
        val box = game.number("id") == 33385L && pkg == "com.m4399.gamecenter"
        return try {
            withTimeoutOrNull(5_000L.milliseconds) {
                val url = if (box) {
                    val page = client.get("https://app.4399.cn/sem/game/xmtyytfgzh-25.html") { expectSuccess = false }
                    if (!page.status.isSuccess()) return@withTimeoutOrNull null
                    BoxRelease.find(page.bodyAsText())?.groupValues?.get(1)
                        ?.takeIf { "/4399Game_${game.text("version")}." in it }
                } else {
                    game.text("downurl").takeIf(GameCdn::matches)
                } ?: return@withTimeoutOrNull null
                if (!isPublicApk(url, size)) return@withTimeoutOrNull null
                val hash = if (box) "" else game.text("md5_file").takeIf(Md5::matches).orEmpty()
                DownloadPart(name = "", type = "base", url = url, size = size, hash = hash)
            }
        } catch (_: IOException) {
            // CDN 访问失败不影响详情浏览。
            null
        }
    }

    // 部分 CDN 仅盒内可用，读前 4 字节校验 APK 头。
    private suspend fun isPublicApk(url: String, size: Long): Boolean = client.prepareGet(url) {
        expectSuccess = false
        header(HttpHeaders.Range, "bytes=0-3")
    }.execute { response ->
        if (response.status != HttpStatusCode.PartialContent ||
            response.headers[HttpHeaders.ContentRange] != "bytes 0-3/$size"
        ) return@execute false
        val bytes = response.body<ByteArray>()
        bytes.size == ApkHeader.size && bytes.contentEquals(ApkHeader)
    }
}

private suspend fun HttpResponse.readObject(): JsonObject {
    if (!status.isSuccess()) throw MarketException(AppStrings.get(R.string.err_4399_http, status.value))
    val body = bodyAsText()
    return try {
        Json.parseToJsonElement(body) as? JsonObject ?: throw invalidResponse()
    } catch (e: SerializationException) {
        throw MarketException(AppStrings.get(R.string.err_4399_invalid_json), e)
    }
}

private fun invalidResponse() = MarketException(AppStrings.get(R.string.err_4399_invalid_response))
private fun searchPackage(id: Long) = "com.game4399.app$id"
private fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty().trim()
private fun JsonObject.number(key: String) = text(key).toLongOrNull() ?: 0L
private fun JsonObject.score(key: String) = text(key).toDoubleOrNull() ?: 0.0
private fun JsonObject.objects(key: String) = (get(key) as? JsonArray).orEmpty().asSequence().filterIsInstance<JsonObject>()
private fun JsonObject.unavailable() = number("status") != 1L || number("dl_paid") != 0L ||
    score("dl_price") > 0 || number("force_login") != 0L || text("downurl").isBlank()

private fun JsonObject.toApp(search: Boolean = false, blocked: Boolean = unavailable()): MarketAppInfo? {
    val id = number("id").takeIf { it > 0L } ?: return null
    val name = text(if (search) "title" else "appname").ifBlank { return null }
    val rating = (get("comment") as? JsonObject)?.score("score") ?: score("star")
    return MarketAppInfo(
        appId = id,
        packageName = text("packag").ifBlank { searchPackage(id) },
        displayName = name,
        publisherName = (get("dev") as? JsonObject)?.text("name").orEmpty().ifBlank { text("beian_organizer") },
        versionName = text("version"),
        versionCode = number("versioncode"),
        icon = text(if (search) "avatar" else "icopath"),
        apkSize = if (search) displayBytes(text("size")) else number("size_byte"),
        ratingScore = (rating / 2.0).coerceIn(0.0, 5.0),
        changeLog = text(if (search) "desc" else "applog").plainText(),
        openLink = "$MobileSite/$id.html",
        source = AppSource.GAME4399,
        category = text(if (search) "type" else "kind_name"),
        downloadCount = number("downnum"),
        downloadBlockReason = if (blocked) AppStrings.get(R.string.err_4399_website_only) else "",
    )
}

private fun JsonObject.toDetail(app: MarketAppInfo): AppDetail {
    val comment = get("comment") as? JsonObject
    return AppDetail(
        app = app,
        brief = text("review").plainText(),
        introduction = text("appinfo").plainText(),
        changeLog = app.changeLog,
        category = app.category,
        ageClassification = text("age_level_title"),
        downloadCount = app.downloadCount,
        registrationNum = text("beian_number"),
        updateTime = number("dateline").secondsToMillis(),
        privacyUrl = (get("privacy_policy") as? JsonObject)?.text("url").orEmpty(),
        screenshots = objects("screens").mapNotNull {
            val url = it.text("url").ifBlank { return@mapNotNull null }
            AppScreenshot(url, orientation(it.text("dimension").ifBlank { url }))
        }.toList(),
        videos = objects("videos").mapNotNull {
            val url = it.text("url").ifBlank { return@mapNotNull null }
            val secureUrl = if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url
            AppVideo(secureUrl, it.text("img"), orientation(url), it.text("title"))
        }.toList(),
        commentCount = comment?.number("num") ?: 0L,
        comments = emptyList(),
    )
}

private val Dimensions = Regex("""(\d{2,5})x(\d{2,5})""")
private fun orientation(value: String): ScreenshotOrientation {
    val match = Dimensions.find(value) ?: return ScreenshotOrientation.PORTRAIT
    return if (match.groupValues[1].toInt() > match.groupValues[2].toInt()) {
        ScreenshotOrientation.LANDSCAPE
    } else ScreenshotOrientation.PORTRAIT
}

private fun displayBytes(value: String): Long {
    val scale = when (value.lastOrNull()) {
        'G' -> 1024L * 1024 * 1024
        'M' -> 1024L * 1024
        'K' -> 1024L
        else -> return 0L
    }
    return ((value.dropLast(1).toDoubleOrNull() ?: 0.0) * scale).toLong()
}

private val BreakTag = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
private val HtmlTag = Regex("<[^>]+>")
private fun String.plainText() = replace(BreakTag, "\n").replace(HtmlTag, "")
    .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">")
    .replace("&amp;", "&").trim()

internal fun parse4399Comments(text: String, pageNumber: Int = 1): AppComments {
    val blocks = extract4399CommentBlocks(text)
    val items = blocks.mapNotNull { block ->
        val content = block.jsField("comment").plainText().ifBlank { return@mapNotNull null }
        val uid = block.jsField("uid")
        val avatar = if (uid.isNotBlank() && uid != "0") "https://a.img4399.com/$uid/middle" else ""
        val version = block.jsField("version").takeIf { it.isNotBlank() && it != "0" }.orEmpty()
        val timeu = block.jsField("timeu").toLongOrNull() ?: 0L
        AppComment(
            userName = block.jsField("username").ifBlank {
                AppStrings.get(R.string.comment_default_user_4399)
            },
            content = content,
            score = (block.jsField("star").toDoubleOrNull() ?: 0.0).coerceIn(0.0, 5.0),
            avatar = avatar,
            date = formatEpochDate(timeu).ifBlank { block.jsField("time") },
            // 'good' 是当前用户是否已赞（未登录恒为 0），'good_num' 才是点赞数。
            likeCount = block.jsField("good_num").toLongOrNull() ?: 0L,
            versionName = version,
        )
    }
    val total = Regex("""var\s+num\s*=\s*(\d+)""").find(text)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    val hasMore = if (total > 0L) {
        pageNumber * CommentPageSize < total
    } else {
        items.size >= CommentPageSize
    }
    return AppComments(
        items = items,
        totalCount = total.takeIf { it > 0L } ?: items.size.toLong(),
        hasMore = items.isNotEmpty() && hasMore,
    )
}

private fun extract4399CommentBlocks(text: String): List<String> {
    val marker = Regex("""content\[\d+]\s*=\s*\{""")
    val blocks = mutableListOf<String>()
    var searchFrom = 0
    while (true) {
        val match = marker.find(text, searchFrom) ?: break
        val start = text.indexOf('{', match.range.first)
        if (start < 0) break
        var depth = 0
        var quote: Char? = null
        var escaped = false
        var end = -1
        var index = start
        while (index < text.length) {
            val char = text[index]
            if (quote != null) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == quote -> quote = null
                }
            } else {
                when (char) {
                    '\'', '"' -> quote = char
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            end = index
                            break
                        }
                    }
                }
            }
            index++
        }
        if (end < 0) break
        blocks += text.substring(start + 1, end)
        searchFrom = end + 1
    }
    return blocks
}

private fun String.jsField(name: String): String {
    val raw = Regex("""'$name'\s*:\s*'((?:\\.|[^'\\])*)'""")
        .find(this)?.groupValues?.get(1) ?: return ""
    return unescape4399Js(raw)
}

private fun unescape4399Js(value: String): String {
    if ('\\' !in value) return value
    val result = StringBuilder(value.length)
    var index = 0
    while (index < value.length) {
        val char = value[index]
        if (char != '\\' || index + 1 >= value.length) {
            result.append(char)
            index++
            continue
        }
        when (val next = value[index + 1]) {
            '\'' -> { result.append('\''); index += 2 }
            '"' -> { result.append('"'); index += 2 }
            '\\' -> { result.append('\\'); index += 2 }
            '/' -> { result.append('/'); index += 2 }
            'n' -> { result.append('\n'); index += 2 }
            'r' -> { result.append('\r'); index += 2 }
            't' -> { result.append('\t'); index += 2 }
            'u' -> {
                val hex = value.substring(index + 2, minOf(index + 6, value.length))
                val code = hex.takeIf { it.length == 4 }?.toIntOrNull(16)
                if (code != null) {
                    result.append(code.toChar())
                    index += 6
                } else {
                    result.append(next)
                    index += 2
                }
            }
            else -> { result.append(next); index += 2 }
        }
    }
    return result.toString()
}
