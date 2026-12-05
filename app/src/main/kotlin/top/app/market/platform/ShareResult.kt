package top.app.market.platform

/** 平台只报结果，文案由 UI 侧走 Android 字符串资源决定。 */
enum class ShareResult {
    /** 已拉起系统分享面板。 */
    Shared,
    Failed,
    Unsupported,
}
