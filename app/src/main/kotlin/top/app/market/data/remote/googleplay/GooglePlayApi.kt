package top.app.market.data.remote.googleplay

import com.aurora.gplayapi.PlayClient
import com.aurora.gplayapi.PlayException
import com.aurora.gplayapi.device.DeviceRegistry
import com.aurora.gplayapi.engine.OkHttpEngine
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.AppField
import com.aurora.gplayapi.model.AppFile
import com.aurora.gplayapi.model.BundleCursor
import com.aurora.gplayapi.model.ItemFields
import com.aurora.gplayapi.model.Restriction
import com.aurora.gplayapi.session.DefaultPlaySessions
import com.aurora.gplayapi.web.WebPlayClient
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient
import top.app.market.R
import top.app.market.data.remote.decodeHtmlEntities
import top.app.market.data.remote.formatEpochDate
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.download.DownloadPart
import top.app.market.domain.model.installed.InstalledPackage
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
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit


private val CommentJson = Json { ignoreUnknownKeys = true; isLenient = true }

private val PackagePattern = Regex("""^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$""")
private val HtmlTag = Regex("<[^>]+>")

internal class GooglePlayApi(
    private val client: HttpClient,
) {
    private val engine = OkHttpEngine(
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(120, TimeUnit.SECONDS)
            .build(),
    )
    private val locale = Locale.SIMPLIFIED_CHINESE
    private val web = WebPlayClient(engine, locale)
    private val sessions = DefaultPlaySessions(engine, DeviceRegistry.default, locale)
    private val play = PlayClient(engine, sessions)

    suspend fun search(keyword: String, page: Int): SearchPage {
        val query = keyword.trim()
        if (query.isEmpty() || page < 0) return SearchPage(emptyList(), hasMore = false)
        return playRequest {
            var bundle = web.search.results(query)
            val seen = mutableSetOf<BundleCursor>()
            var currentPage = 0
            while (currentPage < page) {
                val cursor = bundle.next ?: return@playRequest SearchPage(emptyList(), hasMore = false)
                if (!seen.add(cursor)) return@playRequest SearchPage(emptyList(), hasMore = false)
                bundle = web.search.next(query, cursor)
                currentPage++
            }
            val items = bundle.clusters.asSequence()
                .flatMap { it.apps.asSequence() }
                .filter { PackagePattern.matches(it.packageName) && it.displayName.isNotBlank() }
                .distinctBy { it.packageName }
                .map { it.toAppInfo() }
                .toList()
                .let { enrichSearch(it) }
            SearchPage(items, hasMore = bundle.next != null && items.isNotEmpty())
        }
    }

    suspend fun appDetail(packageName: String): AppDetail {
        val pkg = packageName.trim()
        if (!PackagePattern.matches(pkg)) {
            throw MarketException(AppStrings.get(R.string.err_gp_not_found, pkg))
        }
        return playRequest {
            play.apps.details(pkg, ItemFields.of(*AppField.entries.toTypedArray())).toDetail()
        }
    }

    /** 通过 Play 商店网页版 batchexecute 拉取公开评论；`cursor` 为上一页返回的翻页 token。 */
    suspend fun appComments(app: MarketAppInfo, page: Int = 0, cursor: String? = null): AppComments {
        val pkg = app.packageName.trim()
        if (!PackagePattern.matches(pkg)) return AppComments(emptyList(), 0L)
        if (page > 0 && cursor.isNullOrBlank()) return AppComments(emptyList(), 0L)
        val paging = buildJsonArray {
            add(JsonPrimitive(20))
            if (!cursor.isNullOrBlank()) {
                add(JsonNull)
                add(JsonPrimitive(cursor))
            }
        }
        val filters = buildJsonArray { repeat(9) { add(JsonNull) } }
        val request = buildJsonArray {
            add(JsonNull)
            add(buildJsonArray {
                add(JsonPrimitive(2)) // 2 = 最新排序
                add(JsonPrimitive(2))
                add(paging)
                add(JsonNull)
                add(filters)
            })
            add(buildJsonArray {
                add(JsonPrimitive(pkg))
                add(JsonPrimitive(7))
            })
        }
        val envelope = buildJsonArray {
            add(buildJsonArray {
                add(buildJsonArray {
                    add(JsonPrimitive("oCPfdb"))
                    add(JsonPrimitive(request.toString()))
                    add(JsonNull)
                    add(JsonPrimitive("generic"))
                })
            })
        }
        val body = "f.req=" + withContext(Dispatchers.IO) {
            URLEncoder.encode(envelope.toString(), "UTF-8")
        }
        val response = client.post(
            "https://play.google.com/_/PlayStoreUi/data/batchexecute?rpcids=oCPfdb&hl=zh-CN&gl=CN",
        ) {
            header(
                HttpHeaders.UserAgent,
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36",
            )
            header(HttpHeaders.Referrer, "https://play.google.com/store/apps/details?id=$pkg")
            contentType(ContentType.parse("application/x-www-form-urlencoded; charset=UTF-8"))
            setBody(body)
        }
        if (!response.status.isSuccess()) {
            throw MarketException(AppStrings.get(R.string.err_gp_http, response.status.value))
        }
        return parseGooglePlayComments(response.bodyAsText())
    }

    private suspend fun enrichSearch(apps: List<MarketAppInfo>): List<MarketAppInfo> {
        if (apps.isEmpty()) return apps
        val details = detailsInBatches(apps.map { it.packageName }, ItemFields.of(AppField.VERSION, AppField.SIZE))
            .associateBy { it.packageName }
        if (details.isEmpty()) return apps
        return apps.map { app ->
            val remote = details[app.packageName] ?: return@map app
            val size = remote.size.takeIf { it > 0L } ?: remote.fileList.sumOf { it.size }
            app.copy(
                apkSize = size.takeIf { it > 0L } ?: app.apkSize,
                versionName = remote.versionName.ifBlank { app.versionName },
                versionCode = remote.versionCode.takeIf { it > 0L } ?: app.versionCode,
            )
        }
    }

    private suspend fun detailsInBatches(packages: List<String>, fields: ItemFields): List<App> =
        coroutineScope {
            packages.chunked(20).map { batch ->
                async {
                    try {
                        play.apps.details(batch, fields)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
        }

    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = playRequest {
        val details = play.apps.details(app.packageName, ItemFields.UPDATE)
        val versionCode = details.versionCode.takeIf { it > 0L } ?: app.versionCode
        if (versionCode <= 0L) throw MarketException(AppStrings.get(R.string.err_gp_no_download_info))
        val offerType = details.offerType.takeIf { it > 0 } ?: 1
        val delivery = play.delivery.resolveDelivery(
            packageName = app.packageName,
            versionCode = versionCode,
            offerType = offerType,
            patchFormats = emptyList(),
        )
        if (delivery.encryption != null) throw MarketException(AppStrings.get(R.string.err_gp_no_download_info))
        if (delivery.versionCode != 0L && delivery.versionCode != versionCode) {
            throw MarketException(AppStrings.get(R.string.err_gp_no_download_info))
        }
        val apkFiles = delivery.files
            .filter { it.type == AppFile.Type.BASE || it.type == AppFile.Type.SPLIT }
            .sortedBy { if (it.type == AppFile.Type.BASE) 0 else 1 }
        val base = apkFiles.firstOrNull { it.type == AppFile.Type.BASE }
            ?: throw MarketException(AppStrings.get(R.string.err_gp_no_download_url))
        val parts = apkFiles.map { file ->
            if (file.url.isBlank()) throw MarketException(AppStrings.get(R.string.err_gp_no_download_url))
            val isBase = file.type == AppFile.Type.BASE
            DownloadPart(
                name = if (isBase) "base" else file.name.removeSuffix(".apk").ifBlank { "split" },
                type = if (isBase) "base" else "split",
                url = file.url,
                size = file.size,
                hash = file.sha256.ifBlank { file.sha1.ifBlank { file.md5 } }.lowercase(Locale.ROOT),
            )
        }
        val cookie = delivery.downloadAuthCookies
            .filter { it.name.isNotBlank() }
            .joinToString("; ") { "${it.name}=${it.value}" }
        val headers = if (cookie.isNotBlank()) mapOf(HttpHeaders.Cookie to cookie) else emptyMap()
        DownloadMeta(
            appId = app.appId,
            packageName = app.packageName,
            displayName = app.displayName,
            versionName = details.versionName.ifBlank { app.versionName.takeIf { app.versionCode == versionCode }.orEmpty() },
            versionCode = versionCode,
            url = base.url,
            size = parts.sumOf(DownloadPart::size),
            parts = parts,
            installedBaseApkPath = app.installedBaseApkPath,
            icon = app.icon,
            changeLog = cleanHtml(details.changes).ifBlank { app.changeLog },
            requestHeaders = headers,
            source = AppSource.GOOGLE_PLAY,
        )
    }

    suspend fun checkUpdates(installed: List<InstalledPackage>): List<MarketAppInfo> {
        val locals = installed
            .filter { PackagePattern.matches(it.packageName) && it.versionCode > 0L }
            .associateBy { it.packageName }
        if (locals.isEmpty()) return emptyList()
        val remote = detailsInBatches(locals.keys.toList(), ItemFields.UPDATE)
        return remote.mapNotNull { app ->
            val local = locals[app.packageName] ?: return@mapNotNull null
            if (app.versionCode <= local.versionCode) return@mapNotNull null
            if (app.restriction != Restriction.AVAILABLE) return@mapNotNull null
            app.toAppInfo().withInstalled(local)
        }
    }

    private suspend fun <T> playRequest(block: suspend () -> T): T = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: PlayException) {
        throw error.toMarketException()
    }

    private fun PlayException.toMarketException(): MarketException = when (this) {
        is PlayException.NotFound,
        is PlayException.AppNotPurchased,
        is PlayException.AppRemoved,
        is PlayException.AppNotSupported -> MarketException(AppStrings.get(R.string.err_gp_not_found, message.orEmpty()))
        is PlayException.Unauthorized -> MarketException(AppStrings.get(R.string.err_gp_http, code))
        is PlayException.RateLimited -> MarketException(AppStrings.get(R.string.err_gp_http, code))
        is PlayException.ServerError -> MarketException(AppStrings.get(R.string.err_gp_http, code))
        is PlayException.NoFilesAvailable -> MarketException(AppStrings.get(R.string.err_gp_no_download_info))
        is PlayException.Unknown -> MarketException(AppStrings.get(R.string.err_gp_unparseable))
        else -> MarketException(AppStrings.get(R.string.err_gp_empty))
    }

    private fun App.toAppInfo(): MarketAppInfo = MarketAppInfo(
        appId = packageName.hashCode().toLong(),
        packageName = packageName,
        displayName = displayName.ifBlank { packageName },
        publisherName = developerName,
        versionName = versionName,
        versionCode = versionCode,
        icon = iconArtwork.url.takeIf(::isHttpsUrl).orEmpty(),
        apkSize = size.takeIf { it > 0L } ?: fileList.sumOf { it.size },
        ratingScore = rating.average.toDouble().coerceIn(0.0, 5.0),
        changeLog = cleanHtml(changes),
        openLink = "https://play.google.com/store/apps/details?id=$packageName",
        source = AppSource.GOOGLE_PLAY,
        category = categoryName,
        downloadCount = installs.takeIf { it > 0L } ?: downloadString.filter(Char::isDigit).toLongOrNull() ?: 0L,
    )

    private fun App.toDetail(): AppDetail {
        val info = toAppInfo()
        val descriptionText = cleanHtml(description)
        val shortText = cleanHtml(shortDescription)
        val trailer = trailerUrl.takeIf(::isHttpsUrl)
        return AppDetail(
            app = info,
            brief = shortText.ifBlank { descriptionText.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() },
            introduction = descriptionText,
            changeLog = info.changeLog,
            category = info.category,
            ageClassification = contentRating.title,
            downloadCount = installs,
            registrationNum = "",
            privacyUrl = privacyPolicyUrl,
            screenshots = screenshots.mapNotNull { artwork ->
                val url = artwork.url.takeIf(::isHttpsUrl) ?: return@mapNotNull null
                AppScreenshot(
                    url = url,
                    orientation = if (artwork.width > 0 && artwork.height > 0 && artwork.width > artwork.height) {
                        ScreenshotOrientation.LANDSCAPE
                    } else {
                        ScreenshotOrientation.PORTRAIT
                    },
                )
            },
            videos = if (trailer != null) {
                listOf(
                    AppVideo(
                        url = trailer,
                        coverUrl = videoArtwork.url.takeIf(::isHttpsUrl).orEmpty(),
                        orientation = if (videoArtwork.width > 0 && videoArtwork.height > 0 && videoArtwork.width > videoArtwork.height) {
                            ScreenshotOrientation.LANDSCAPE
                        } else {
                            ScreenshotOrientation.PORTRAIT
                        },
                    )
                )
            } else {
                emptyList()
            },
            commentCount = 0L,
            comments = emptyList(),
        )
    }

    private fun MarketAppInfo.withInstalled(installed: InstalledPackage): MarketAppInfo = copy(
        isSystemApp = installed.isSystemApp,
        installedVersionName = installed.versionName,
        installedVersionCode = installed.versionCode,
        installedOldApkHash = installed.oldApkHash,
        installedBaseApkPath = installed.baseApkPath,
        installedSplits = installed.splits,
    )

    private fun cleanHtml(raw: String): String =
        raw.replace("<br>", "\n").replace("<br/>", "\n").replace("</li>", "\n").replace("<li>", "• ")
            .let { HtmlTag.replace(it, "") }
            .decodeHtmlEntities()
            .trim()

    private fun isHttpsUrl(value: String): Boolean = value.startsWith("https://", ignoreCase = true)
}

private fun parseGooglePlayComments(raw: String): AppComments {
    val payload = raw.substringAfter(")]}'", raw)
        .lineSequence()
        .map { it.trim() }
        .firstOrNull { it.startsWith("[") && it.contains("\"wrb.fr\"") }
        ?: return AppComments(emptyList(), 0L)
    val outer = runCatching { CommentJson.parseToJsonElement(payload) as? JsonArray }.getOrNull()
        ?: return AppComments(emptyList(), 0L)
    val encoded = (outer.firstOrNull() as? JsonArray)?.text(2).orEmpty()
    if (encoded.isBlank()) return AppComments(emptyList(), 0L)
    val data = runCatching { CommentJson.parseToJsonElement(encoded) as? JsonArray }.getOrNull()
        ?: return AppComments(emptyList(), 0L)
    val reviews = data.getOrNull(0) as? JsonArray ?: return AppComments(emptyList(), 0L)
    val items = reviews.mapNotNull { element ->
        val item = element as? JsonArray ?: return@mapNotNull null
        val content = item.text(4).trim()
        if (content.isBlank()) return@mapNotNull null
        val user = item.getOrNull(1) as? JsonArray
        val userName = user?.text(0)?.trim().orEmpty()
            .ifBlank { AppStrings.get(R.string.comment_default_user_googleplay) }
        val avatar = ((user?.getOrNull(1) as? JsonArray)?.getOrNull(3) as? JsonArray)?.text(2).orEmpty()
        val seconds = (item.getOrNull(5) as? JsonArray)?.long(0) ?: 0L
        AppComment(
            userName = userName,
            content = content,
            score = item.long(2).toDouble().coerceIn(0.0, 5.0),
            avatar = avatar,
            date = formatEpochDate(seconds),
            likeCount = item.long(6),
            versionName = item.text(10).trim(),
        )
    }
    val nextCursor = ((data.getOrNull(1) as? JsonArray)?.getOrNull(1) as? JsonPrimitive)?.contentOrNull
        ?.takeIf { it.isNotBlank() }
    return AppComments(
        items = items,
        totalCount = 0L,
        nextCursor = nextCursor,
        hasMore = nextCursor != null && items.isNotEmpty(),
    )
}

private fun JsonArray.text(index: Int): String =
    (getOrNull(index) as? JsonPrimitive)?.contentOrNull.orEmpty()

private fun JsonArray.long(index: Int): Long =
    (getOrNull(index) as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: 0L
