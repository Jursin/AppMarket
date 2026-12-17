package top.app.market.domain.model.market

enum class AppSource(val token: String, val capabilities: SourceCapabilities) {
    XIAOMI(
        "xiaomi",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = true,
            reportsDeltaSize = true,
            supportsUpdates = true,
        ),
    ),
    OPPO(
        "oppo",
        SourceCapabilities(
            supportsComments = false,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = true,
            supportsUpdates = true,
        ),
    ),
    VIVO(
        "vivo",
        SourceCapabilities(
            supportsComments = false,
            prefersOpenLinkLaunch = true,
            reportsDeltaSize = true,
            supportsUpdates = true,
        ),
    ),
    HUAWEI(
        "huawei",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = true,
            supportsUpdates = true,
        ),
    ),
    HONOR(
        "honor",
        SourceCapabilities(
            supportsComments = false,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = true,
            supportsUpdates = true,
        ),
    ),
    SAMSUNG(
        "samsung",
        SourceCapabilities(
            supportsComments = false,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = true,
        ),
    ),
    TENCENT(
        "tencent",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = true,
            supportsBackgroundPrefetch = false,
        ),
    ),
    APPCHINA(
        "appchina",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = true,
            supportsHistoricalVersions = true,
            supportsBackgroundPrefetch = false,
        ),
    ),
    WANDOUJIA(
        "wandoujia",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = true,
            reportsDeltaSize = true,
            supportsUpdates = true,
            supportsHistoricalVersions = true,
        ),
    ),
    COOLAPK(
        "coolapk",
        SourceCapabilities(
            supportsComments = false,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = true,
            supportsBackgroundPrefetch = false,
        ),
    ),
    FDROID(
        "fdroid",
        SourceCapabilities(
            supportsComments = false,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = true,
            supportsHistoricalVersions = true,
        ),
    ),
    IZZYONDROID(
        "izzyondroid",
        SourceCapabilities(
            supportsComments = false,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = true,
            supportsHistoricalVersions = true,
        ),
    ),
    GOOGLE_PLAY(
        "googleplay",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = true,
        ),
    ),
    GAME4399(
        "4399",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = false,
            supportsBackgroundPrefetch = false,
        ),
    ),
    BOX7723(
        "7723",
        SourceCapabilities(
            supportsComments = false,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = false,
            supportsBackgroundPrefetch = false,
        ),
    ),
    KUAIBAO(
        "kuaibao",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsUpdates = false,
            supportsBackgroundPrefetch = false,
        ),
    ),
    TAPTAP(
        "taptap",
        SourceCapabilities(
            supportsComments = true,
            prefersOpenLinkLaunch = false,
            reportsDeltaSize = false,
            supportsDeltaUpdates = true,
            supportsUpdates = true,
        ),
    );

    companion object {
        val Default: Set<AppSource> = setOf(WANDOUJIA)

        /** 应用 / 游戏分区的内容来源默认值；其余来源无原生分区接口，会回退小米。 */
        val DefaultCategorySource: AppSource = XIAOMI

        /** 提供原生分区内容的来源，仅这些值有意义。 */
        val CategorySources: List<AppSource> = listOf(XIAOMI, OPPO, HUAWEI, COOLAPK, TAPTAP)

        /** 更新来源默认值；须为声明了 [SourceCapabilities.supportsUpdates] 的源。 */
        val DefaultUpdateSource: AppSource = XIAOMI

        fun parse(raw: String?): Set<AppSource> {
            if (raw.isNullOrBlank()) return Default
            // 旧版本允许多选；设置页改为单选后按枚举顺序保留第一个有效来源。
            val selected = entries.firstOrNull { source ->
                raw.split(',').any { it.trim() == source.token }
            }
            return selected?.let(::setOf) ?: Default
        }

        fun serialize(sources: Set<AppSource>): String =
            entries.filter { it in sources }.joinToString(",") { it.token }

        fun fromToken(raw: String?): AppSource? =
            entries.firstOrNull { it.token.equals(raw, ignoreCase = true) }
    }
}
