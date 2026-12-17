package top.app.market.data.remote.fdroid

import top.app.market.R
import top.app.market.data.remote.decodeHtmlEntities
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.download.DownloadPart
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppScreenshot
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.domain.model.market.HistoricalVersionPage
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.ScreenshotOrientation
import top.app.market.domain.model.market.SearchPage
import top.app.market.domain.model.preference.FDroidMirror
import top.app.market.platform.AppStrings

private const val SearchPageSize = 20
private val Whitespace = Regex("""\s+""")
private val HtmlTag = Regex("<[^>]+>")

internal class FDroidApiConfig(
    val source: AppSource,
    val repoBase: (FDroidMirror) -> String,
    val openLink: (String) -> String,
    val cacheName: String,
    val notFoundRes: Int,
    val noVersionRes: Int,
    val historyNotFoundRes: Int,
    val indexDownloadRes: Int,
) {
    companion object {
        val FDroid = FDroidApiConfig(
            source = AppSource.FDROID,
            repoBase = { it.repoBaseUrl },
            openLink = { "https://f-droid.org/en/packages/$it/" },
            cacheName = "fdroid",
            notFoundRes = R.string.err_fdroid_not_found,
            noVersionRes = R.string.err_fdroid_no_version,
            historyNotFoundRes = R.string.err_fdroid_history_not_found,
            indexDownloadRes = R.string.err_fdroid_index_download,
        )

        val IzzyOnDroid = FDroidApiConfig(
            source = AppSource.IZZYONDROID,
            repoBase = { "https://apt.izzysoft.de/fdroid/repo" },
            openLink = { "https://apt.izzysoft.de/fdroid/index/apk/$it" },
            cacheName = "izzyondroid",
            notFoundRes = R.string.err_izzy_not_found,
            noVersionRes = R.string.err_izzy_no_version,
            historyNotFoundRes = R.string.err_izzy_history_not_found,
            indexDownloadRes = R.string.err_izzy_index_download,
        )
    }
}

internal class FDroidApi(
    private val index: FDroidIndexSource,
    private val config: FDroidApiConfig = FDroidApiConfig.FDroid,
) {
    suspend fun search(keyword: String, page: Int = 0, mirror: FDroidMirror = FDroidMirror.Default): SearchPage {
        val query = keyword.trim().lowercase()
        val tokens = query.split(Whitespace).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return SearchPage(emptyList(), hasMore = false)

        val matches = index.load(mirror).apps
            .filter { app -> tokens.all { app.searchKey.contains(it) } }
            .sortedWith(compareBy<FDroidIndexApp> { matchRank(it, query) }.thenByDescending { it.lastUpdated })

        val from = page * SearchPageSize
        val items = matches.drop(from).take(SearchPageSize).map { toMarketAppInfo(it, mirror) }
        return SearchPage(items = items, hasMore = matches.size > from + SearchPageSize)
    }

    suspend fun appDetail(packageName: String, mirror: FDroidMirror = FDroidMirror.Default): AppDetail {
        val pkg = packageName.trim()
        val app = index.load(mirror).find(pkg) ?: throw MarketException(AppStrings.get(config.notFoundRes, pkg))
        val summary = app.summary
        val whatsNew = app.whatsNew
        val description = cleanHtml(app.description)
        val shotsText = app.zh?.takeIf { it.screenshots.isNotEmpty() } ?: app.en
        val screenshots = shotsText?.screenshots.orEmpty().map { file ->
            AppScreenshot(
                url = "${config.repoBase(mirror)}/$pkg/${shotsText?.locale}/phoneScreenshots/$file",
                orientation = ScreenshotOrientation.PORTRAIT,
            )
        }

        return AppDetail(
            app = toMarketAppInfo(app, mirror).copy(changeLog = whatsNew.ifBlank { summary }),
            brief = summary,
            introduction = description.ifBlank { summary },
            changeLog = whatsNew,
            category = "Open Source",
            ageClassification = "",
            downloadCount = 0L,
            registrationNum = "",
            privacyUrl = "",
            screenshots = screenshots,
            comments = emptyList(),
        )
    }

    suspend fun downloadMeta(app: MarketAppInfo, mirror: FDroidMirror = FDroidMirror.Default): DownloadMeta {
        val entry = index.load(mirror).find(app.packageName)
            ?.takeIf { it.apkName.isNotBlank() }
            ?: throw MarketException(AppStrings.get(config.noVersionRes))

        return fdroidDownloadMeta(
            appId = app.appId,
            packageName = entry.packageName,
            displayName = app.displayName.ifBlank { entry.displayName },
            versionName = entry.versionName.ifBlank { app.versionName },
            versionCode = entry.versionCode.takeIf { it > 0 } ?: app.versionCode.takeIf { it > 0 } ?: 1L,
            icon = iconUrl(entry, mirror),
            downloadUrl = "${config.repoBase(mirror)}/${entry.apkName}",
            fallbackSize = entry.apkSize.takeIf { it > 0 } ?: app.apkSize,
            hash = entry.apkHash,
        )
    }

    suspend fun checkUpdates(
        installed: List<InstalledPackage>,
        mirror: FDroidMirror = FDroidMirror.Default,
    ): List<MarketAppInfo> {
        if (installed.isEmpty()) return emptyList()
        val index = index.load(mirror)
        return installed.mapNotNull { local ->
            val remote = index.find(local.packageName) ?: return@mapNotNull null
            if (remote.versionCode <= local.versionCode) return@mapNotNull null
            if (remote.signer.isBlank() || !remote.signer.equals(local.signerSha256, ignoreCase = true)) {
                return@mapNotNull null
            }
            toMarketAppInfo(remote, mirror)
        }
    }

    suspend fun historicalVersions(
        packageName: String,
        offset: Int = 0,
        mirror: FDroidMirror = FDroidMirror.Default,
    ): HistoricalVersionPage {
        val pkg = packageName.trim()
        val app = index.load(mirror).find(pkg)
            ?: throw MarketException(AppStrings.get(config.notFoundRes, pkg))
        val versions = app.versions.sortedByDescending { it.versionCode }
        if (versions.isEmpty()) return HistoricalVersionPage(emptyList(), null)
        val start = offset.coerceAtLeast(0)
        val window = versions.drop(start).take(SearchPageSize)
        val items = window.map { version ->
            HistoricalVersion(
                appId = app.packageName.hashCode().toLong(),
                packageName = app.packageName,
                displayName = app.displayName,
                icon = iconUrl(app, mirror),
                versionId = version.versionCode,
                versionName = version.versionName,
                versionCode = version.versionCode,
                minSdkVersion = version.minSdkVersion,
                downloadUrl = "${config.repoBase(mirror)}/${version.apkName}",
                size = version.apkSize,
                createdAt = version.added * 1000L,
                updatedAt = version.added * 1000L,
            )
        }
        val next = start + window.size
        return HistoricalVersionPage(items = items, nextOffset = next.takeIf { it < versions.size })
    }

    suspend fun historicalDownloadMeta(
        version: HistoricalVersion,
        mirror: FDroidMirror = FDroidMirror.Default,
    ): DownloadMeta {
        val app = index.load(mirror).find(version.packageName)
        val target = app?.versions?.firstOrNull { it.versionCode == version.versionCode }
        val url = version.downloadUrl.ifBlank {
            target?.apkName?.takeIf { it.isNotBlank() }?.let { "${config.repoBase(mirror)}/$it" }.orEmpty()
        }
        if (url.isBlank()) throw MarketException(AppStrings.get(config.historyNotFoundRes))
        return fdroidDownloadMeta(
            appId = version.appId,
            packageName = version.packageName,
            displayName = version.displayName.ifBlank { version.packageName },
            versionName = version.versionName,
            versionCode = version.versionCode,
            icon = version.icon,
            downloadUrl = url,
            fallbackSize = target?.apkSize?.takeIf { it > 0L } ?: version.size,
            hash = target?.apkHash.orEmpty(),
        )
    }

    private fun matchRank(app: FDroidIndexApp, query: String): Int {
        val names = listOfNotNull(app.zh?.name, app.en?.name).map { it.lowercase() }
        return when {
            names.any { it == query } -> 0
            names.any { it.startsWith(query) } -> 1
            names.any { it.contains(query) } -> 2
            app.packageName.lowercase().contains(query) -> 3
            else -> 4
        }
    }

    private fun toMarketAppInfo(app: FDroidIndexApp, mirror: FDroidMirror): MarketAppInfo =
        MarketAppInfo(
            appId = app.packageName.hashCode().toLong(),
            packageName = app.packageName,
            displayName = app.displayName,
            publisherName = "",
            versionName = app.versionName,
            versionCode = app.versionCode,
            icon = iconUrl(app, mirror),
            apkSize = app.apkSize,
            ratingScore = 0.0,
            changeLog = app.summary,
            openLink = config.openLink(app.packageName),
            source = config.source,
        )

    private fun iconUrl(app: FDroidIndexApp, mirror: FDroidMirror): String {
        if (app.icon.isNotBlank()) return "${config.repoBase(mirror)}/icons-640/${app.icon}"
        val text = listOfNotNull(app.zh, app.en).firstOrNull { it.icon.isNotBlank() } ?: return ""
        return "${config.repoBase(mirror)}/${app.packageName}/${text.locale}/${text.icon}"
    }

    private fun cleanHtml(raw: String): String =
        raw.replace("</li>", "\n").replace("<li>", "• ")
            .let { HtmlTag.replace(it, "") }
            .decodeHtmlEntities()
            .trim()
}

internal fun fdroidDownloadMeta(
    appId: Long,
    packageName: String,
    displayName: String,
    versionName: String,
    versionCode: Long,
    icon: String,
    downloadUrl: String,
    fallbackSize: Long,
    hash: String = "",
): DownloadMeta {
    return DownloadMeta(
        appId = appId,
        packageName = packageName,
        displayName = displayName,
        versionName = versionName,
        versionCode = versionCode,
        url = downloadUrl,
        size = fallbackSize,
        parts = listOf(
            DownloadPart(
                name = "",
                type = "base",
                url = downloadUrl,
                size = fallbackSize,
                hash = hash,
            )
        ),
        icon = icon,
    )
}
