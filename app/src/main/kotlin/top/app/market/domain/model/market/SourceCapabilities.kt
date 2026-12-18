package top.app.market.domain.model.market

/** 各来源的能力声明：聚合层与 UI 据此决定回退，新增来源只需补声明，无需到处维护负向判断 */
data class SourceCapabilities(
    val supportsComments: Boolean,
    /** 打开应用时是否优先使用 openLink 深链；为 false 时先尝试已安装应用，深链仅作回退 */
    val prefersOpenLinkLaunch: Boolean,
    val reportsDeltaSize: Boolean,
    val supportsUpdates: Boolean,
    val supportsHistoricalVersions: Boolean = false,
    /** 是否能在下载时协商增量补丁；与更新列表是否提前报告大小独立 */
    val supportsDeltaUpdates: Boolean = reportsDeltaSize,
    /** 是否允许列表可见项在后台静默预取详情；高风控或易触发限流的来源应关闭 */
    val supportsBackgroundPrefetch: Boolean = true,
)
