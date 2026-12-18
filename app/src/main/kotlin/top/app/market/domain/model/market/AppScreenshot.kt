package top.app.market.domain.model.market

data class AppScreenshot(
    val url: String,
    val orientation: ScreenshotOrientation,
    val expandedUrl: String = url,
)

enum class ScreenshotOrientation {
    PORTRAIT,
    LANDSCAPE,
}
